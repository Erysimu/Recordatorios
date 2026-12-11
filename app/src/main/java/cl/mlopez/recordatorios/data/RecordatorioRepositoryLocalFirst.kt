package cl.mlopez.recordatorios.data

import cl.mlopez.recordatorios.data.auth.AuthRepository
import cl.mlopez.recordatorios.data.local.OperacionPendiente
import cl.mlopez.recordatorios.data.local.RecordatorioDao
import cl.mlopez.recordatorios.data.local.RecordatorioEntity
import cl.mlopez.recordatorios.data.mapper.aDocumento
import cl.mlopez.recordatorios.data.mapper.aDominio
import cl.mlopez.recordatorios.data.mapper.aEntidadSincronizada
import cl.mlopez.recordatorios.data.preferencias.PreferenciasRepository
import cl.mlopez.recordatorios.data.remote.FirestoreDataSource
import cl.mlopez.recordatorios.data.remote.ResultadoRemoto
import cl.mlopez.recordatorios.model.EstadoRecordatorio
import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.EstadoSync
import cl.mlopez.recordatorios.model.NuevoRecordatorio
import cl.mlopez.recordatorios.model.OrdenListado
import cl.mlopez.recordatorios.model.Recordatorio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Repositorio local-first con Firebase:
 *  1. Toda operación se guarda primero en Room, asociada al uid de la sesión.
 *  2. Queda marcada con su operación pendiente hasta que Firestore la confirma.
 *  3. La sincronización envía los pendientes a users/{uid}/reminders/{id} y trae los cambios
 *     remotos de la misma cuenta. Si algo falla, los datos locales se conservan.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordatorioRepositoryLocalFirst(
    private val dao: RecordatorioDao,
    private val remoto: FirestoreDataSource,
    private val auth: AuthRepository,
    private val preferencias: PreferenciasRepository,
    private val conectividad: MonitorConectividad,
    private val alcanceApp: CoroutineScope,
    private val reloj: () -> Long = System::currentTimeMillis,
) : RecordatorioRepository {

    private val mutexSincronizacion = Mutex()
    private val solicitudDuranteSincronizacion = AtomicBoolean(false)

    private val _estado = MutableStateFlow<EstadoSync>(EstadoSync.Inactivo)
    override val estadoSincronizacion: StateFlow<EstadoSync> = _estado.asStateFlow()

    /** uid de la sesión activa como Flow: al cambiar de cuenta, todas las consultas cambian. */
    private val uidSesion: Flow<String?> = auth.estado
        .map { (it as? EstadoSesion.Activa)?.usuario?.uid }
        .distinctUntilChanged()

    override val cantidadPendientes: Flow<Int> = uidSesion.flatMapLatest { uid ->
        if (uid == null) flowOf(0) else dao.observarCantidadPendientes(uid)
    }

    override fun observarRecordatorios(): Flow<List<Recordatorio>> =
        combine(uidSesion, preferencias.preferencias) { uid, prefs -> uid to prefs }
            .flatMapLatest { (uid, prefs) ->
                if (uid == null) {
                    flowOf(emptyList<Recordatorio>())
                } else {
                    val origen = if (prefs.mostrarCompletados) {
                        dao.observarTodos(uid)
                    } else {
                        dao.observarExcluyendoEstado(uid, EstadoRecordatorio.COMPLETADO.name)
                    }
                    origen.map { filas -> filas.mapNotNull { it.aDominio() }.ordenar(prefs.orden) }
                }
            }

    override fun observarRecordatorio(id: String): Flow<Recordatorio?> =
        uidSesion.flatMapLatest { uid ->
            if (uid == null) flowOf<Recordatorio?>(null) else dao.observarPorId(uid, id).map { it?.aDominio() }
        }

    private fun uidRequerido(): String =
        checkNotNull(auth.uidActual) { "No hay una sesión activa" }

    override suspend fun crear(nuevo: NuevoRecordatorio): Recordatorio {
        val ahora = reloj()
        val entidad = RecordatorioEntity(
            id = UUID.randomUUID().toString(),
            uid = uidRequerido(),
            titulo = nuevo.titulo,
            descripcion = nuevo.descripcion,
            categoria = nuevo.categoria.nombre,
            prioridad = nuevo.prioridad.name,
            estado = nuevo.estado.name,
            fechaLimiteEpochDia = null,
            creadoEn = ahora,
            actualizadoEn = ahora,
            operacionPendiente = OperacionPendiente.CREAR.name,
        )
        dao.insertar(entidad)
        solicitarSincronizacion()
        return checkNotNull(entidad.aDominio())
    }

    override suspend fun actualizar(recordatorio: Recordatorio) {
        val actual = dao.obtenerPorId(uidRequerido(), recordatorio.id) ?: return
        val operacion = if (actual.operacionPendiente == OperacionPendiente.CREAR.name) {
            OperacionPendiente.CREAR
        } else {
            OperacionPendiente.ACTUALIZAR
        }
        dao.actualizar(
            actual.copy(
                titulo = recordatorio.titulo,
                descripcion = recordatorio.descripcion,
                categoria = recordatorio.categoria.nombre,
                prioridad = recordatorio.prioridad.name,
                estado = recordatorio.estado.name,
                actualizadoEn = reloj(),
                operacionPendiente = operacion.name,
                requiereIntervencion = false,
                ultimoError = null,
            ),
        )
        solicitarSincronizacion()
    }

    override suspend fun eliminar(id: String) {
        val actual = dao.obtenerPorId(uidRequerido(), id) ?: return
        if (actual.operacionPendiente == OperacionPendiente.CREAR.name) {
            dao.eliminarDefinitivo(id)
        } else {
            dao.actualizar(
                actual.copy(
                    eliminado = true,
                    operacionPendiente = OperacionPendiente.ELIMINAR.name,
                    actualizadoEn = reloj(),
                    requiereIntervencion = false,
                ),
            )
        }
        solicitarSincronizacion()
    }

    private fun solicitarSincronizacion() {
        alcanceApp.launch { sincronizar() }
    }

    override suspend fun sincronizar(manual: Boolean): EstadoSync {
        if (!mutexSincronizacion.tryLock()) {
            solicitudDuranteSincronizacion.set(true)
            return EstadoSync.Sincronizando
        }
        try {
            var resultado: EstadoSync
            do {
                solicitudDuranteSincronizacion.set(false)
                resultado = ejecutarSincronizacion(manual)
            } while (solicitudDuranteSincronizacion.get() && resultado is EstadoSync.Completado)
            return resultado
        } finally {
            mutexSincronizacion.unlock()
        }
    }

    private suspend fun ejecutarSincronizacion(manual: Boolean): EstadoSync {
        val uid = auth.uidActual ?: return EstadoSync.Inactivo.also { _estado.value = it }
        if (!conectividad.hayConexion()) {
            return EstadoSync.SinConexion.also { _estado.value = it }
        }
        _estado.value = EstadoSync.Sincronizando

        // 1) Enviar operaciones pendientes de esta cuenta.
        var enviados = 0
        for (fila in dao.obtenerPendientes(uid)) {
            if (fila.requiereIntervencion && !manual) continue
            val operacion = OperacionPendiente.valueOf(fila.operacionPendiente)
            val resultado: ResultadoRemoto<Unit> = when (operacion) {
                OperacionPendiente.CREAR, OperacionPendiente.ACTUALIZAR ->
                    remoto.guardar(uid, fila.id, fila.aDocumento())
                OperacionPendiente.ELIMINAR -> remoto.eliminar(uid, fila.id)
                OperacionPendiente.NINGUNA -> continue
            }
            when (resultado) {
                is ResultadoRemoto.Exito -> {
                    confirmar(uid, fila, operacion)
                    enviados++
                }
                is ResultadoRemoto.Denegado -> registrarFallo(uid, fila, resultado.detalle, requiereIntervencion = true)
                is ResultadoRemoto.ErrorServidor -> {
                    registrarFallo(uid, fila, "Error del servicio (${resultado.detalle}). Se reintentará.")
                    return fallo("El servicio cloud no está disponible. Los cambios quedan guardados en el dispositivo.")
                }
                ResultadoRemoto.Timeout -> {
                    registrarFallo(uid, fila, "Tiempo de espera agotado. Se reintentará.")
                    return fallo("Firebase tardó demasiado en responder. Se reintentará más tarde.")
                }
                ResultadoRemoto.SinConexion -> return EstadoSync.SinConexion.also { _estado.value = it }
                ResultadoRemoto.SinSesion -> return fallo("La sesión expiró. Vuelve a iniciar sesión.")
            }
        }

        // 2) Traer los recordatorios de esta cuenta (por ejemplo, creados en otro dispositivo).
        return when (val respuesta = remoto.listar(uid)) {
            is ResultadoRemoto.Exito -> {
                var recibidos = 0
                for (documento in respuesta.datos) {
                    val remota = documento.aEntidadSincronizada(uid) ?: continue
                    val local = dao.obtenerPorIdCualquierUsuario(remota.id)
                    if (local != null && local.uid != uid) continue // nunca mezclar cuentas
                    val debeAplicarse = local == null ||
                        (local.operacionPendiente == OperacionPendiente.NINGUNA.name &&
                            remota.actualizadoEn > local.actualizadoEn)
                    if (debeAplicarse) {
                        dao.upsert(remota)
                        recibidos++
                    }
                }
                EstadoSync.Completado(enviados, recibidos, reloj()).also { _estado.value = it }
            }
            is ResultadoRemoto.Denegado -> fallo(respuesta.detalle)
            is ResultadoRemoto.ErrorServidor -> fallo("El servicio cloud no está disponible (${respuesta.detalle}).")
            ResultadoRemoto.Timeout -> fallo("Firebase tardó demasiado en responder.")
            ResultadoRemoto.SinConexion -> EstadoSync.SinConexion.also { _estado.value = it }
            ResultadoRemoto.SinSesion -> fallo("La sesión expiró. Vuelve a iniciar sesión.")
        }
    }

    private suspend fun confirmar(uid: String, enviada: RecordatorioEntity, operacion: OperacionPendiente) {
        val actual = dao.obtenerPorId(uid, enviada.id) ?: return
        if (actual.actualizadoEn != enviada.actualizadoEn) return
        if (operacion == OperacionPendiente.ELIMINAR) {
            dao.eliminarDefinitivo(actual.id)
        } else {
            dao.actualizar(
                actual.copy(
                    operacionPendiente = OperacionPendiente.NINGUNA.name,
                    intentos = 0,
                    ultimoError = null,
                    requiereIntervencion = false,
                ),
            )
        }
    }

    private suspend fun registrarFallo(uid: String, fila: RecordatorioEntity, mensaje: String, requiereIntervencion: Boolean = false) {
        val actual = dao.obtenerPorId(uid, fila.id) ?: return
        dao.actualizar(
            actual.copy(
                intentos = actual.intentos + 1,
                ultimoError = mensaje,
                requiereIntervencion = requiereIntervencion,
            ),
        )
    }

    private fun fallo(mensaje: String): EstadoSync = EstadoSync.Fallido(mensaje).also { _estado.value = it }

    override suspend fun pendientesDeLaSesion(): Int = auth.uidActual?.let { dao.contarPendientes(it) } ?: 0

    override suspend fun prepararCierreDeSesion() {
        val uid = auth.uidActual ?: return
        sincronizar()
        // Lo sincronizado ya está en Firestore: se borra del dispositivo.
        // Lo pendiente se conserva asociado a esta cuenta (invisible para otras) hasta que vuelva.
        dao.eliminarSincronizadosDe(uid)
        _estado.value = EstadoSync.Inactivo
    }

    override suspend fun intentarLeerOtraCuenta(uidAjeno: String): String =
        when (val r = remoto.listar(uidAjeno)) {
            is ResultadoRemoto.Exito -> "⚠ Se leyeron ${r.datos.size} documentos ajenos: revisar las reglas."
            is ResultadoRemoto.Denegado -> "✔ Firestore rechazó la lectura: ${r.detalle} (PERMISSION_DENIED)"
            is ResultadoRemoto.ErrorServidor -> "Error del servicio: ${r.detalle}"
            ResultadoRemoto.Timeout -> "Tiempo de espera agotado."
            ResultadoRemoto.SinConexion -> "Sin conexión: no se pudo hacer la prueba."
            ResultadoRemoto.SinSesion -> "No hay sesión activa."
        }

    private fun List<Recordatorio>.ordenar(orden: OrdenListado): List<Recordatorio> = when (orden) {
        OrdenListado.RECIENTES -> sortedByDescending { it.creadoEn }
        OrdenListado.PRIORIDAD -> sortedWith(compareByDescending<Recordatorio> { it.prioridad.ordinal }.thenByDescending { it.creadoEn })
        OrdenListado.TITULO -> sortedBy { it.titulo.lowercase() }
    }
}
