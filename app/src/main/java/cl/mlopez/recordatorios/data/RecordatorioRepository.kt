package cl.mlopez.recordatorios.data

import cl.mlopez.recordatorios.model.EstadoSync
import cl.mlopez.recordatorios.model.NuevoRecordatorio
import cl.mlopez.recordatorios.model.Recordatorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato que usan los ViewModel. Solo expone modelos de dominio y estados propios:
 * ni entidades de Room ni detalles de Firebase salen de la capa de datos.
 * Todas las operaciones actúan sobre la cuenta con sesión activa.
 */
interface RecordatorioRepository {
    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarRecordatorio(id: String): Flow<Recordatorio?>
    val cantidadPendientes: Flow<Int>
    val estadoSincronizacion: StateFlow<EstadoSync>

    suspend fun crear(nuevo: NuevoRecordatorio): Recordatorio
    suspend fun actualizar(recordatorio: Recordatorio)
    suspend fun eliminar(id: String)
    suspend fun sincronizar(manual: Boolean = false): EstadoSync

    /** Cantidad de cambios de la cuenta actual que aún no llegan a la nube. */
    suspend fun pendientesDeLaSesion(): Int
    /** Al cerrar sesión: intenta sincronizar y borra la copia local ya respaldada en la nube. */
    suspend fun prepararCierreDeSesion()
    /** Prueba de seguridad: intenta leer los recordatorios de otra cuenta. */
    suspend fun intentarLeerOtraCuenta(uidAjeno: String): String
}
