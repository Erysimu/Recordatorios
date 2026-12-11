package cl.mlopez.recordatorios.ui.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mlopez.recordatorios.BuildConfig
import cl.mlopez.recordatorios.data.RecordatorioRepository
import cl.mlopez.recordatorios.data.auth.AuthRepository
import cl.mlopez.recordatorios.data.preferencias.PreferenciasRepository
import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.OrdenListado
import cl.mlopez.recordatorios.model.Preferencias
import cl.mlopez.recordatorios.model.Tema
import cl.mlopez.recordatorios.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val preferencias: PreferenciasRepository,
    private val auth: AuthRepository,
    private val repositorio: RecordatorioRepository,
) : ViewModel() {

    val preferenciasActuales: StateFlow<Preferencias> = preferencias.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    val usuario: StateFlow<Usuario?> = auth.estado
        .map { (it as? EstadoSesion.Activa)?.usuario }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uidCuentaAnterior: StateFlow<String?> = preferencias.uidCuentaAnterior
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val version: String = "${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE} · ${BuildConfig.AMBIENTE}"

    private val _pendientesAlCerrar = MutableStateFlow<Int?>(null)
    /** Si no es null, se muestra la advertencia de cambios sin sincronizar antes de cerrar sesión. */
    val pendientesAlCerrar: StateFlow<Int?> = _pendientesAlCerrar.asStateFlow()

    private val _resultadoSeguridad = MutableStateFlow<String?>(null)
    val resultadoSeguridad: StateFlow<String?> = _resultadoSeguridad.asStateFlow()

    private val _cerrando = MutableStateFlow(false)
    val cerrando: StateFlow<Boolean> = _cerrando.asStateFlow()

    fun cambiarTema(tema: Tema) = viewModelScope.launch { preferencias.cambiarTema(tema) }
    fun cambiarMostrarCompletados(valor: Boolean) = viewModelScope.launch { preferencias.cambiarMostrarCompletados(valor) }
    fun cambiarOrden(orden: OrdenListado) = viewModelScope.launch { preferencias.cambiarOrden(orden) }
    fun restablecer() = viewModelScope.launch { preferencias.restablecer() }

    fun solicitarCierreDeSesion() {
        viewModelScope.launch {
            val pendientes = repositorio.pendientesDeLaSesion()
            if (pendientes > 0) _pendientesAlCerrar.value = pendientes else cerrarSesion()
        }
    }

    fun cancelarCierre() {
        _pendientesAlCerrar.value = null
    }

    fun cerrarSesion() {
        _pendientesAlCerrar.value = null
        _cerrando.value = true
        viewModelScope.launch {
            val uid = auth.uidActual
            repositorio.prepararCierreDeSesion()
            if (uid != null) preferencias.recordarCuentaAnterior(uid)
            auth.cerrarSesion()
        }
    }

    fun probarAccesoAOtraCuenta() {
        val ajeno = uidCuentaAnterior.value ?: return
        _resultadoSeguridad.value = "Probando…"
        viewModelScope.launch { _resultadoSeguridad.value = repositorio.intentarLeerOtraCuenta(ajeno) }
    }
}
