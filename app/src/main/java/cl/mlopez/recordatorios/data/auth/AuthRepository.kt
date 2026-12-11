package cl.mlopez.recordatorios.data.auth

import cl.mlopez.recordatorios.model.EstadoSesion
import cl.mlopez.recordatorios.model.ResultadoAuth
import kotlinx.coroutines.flow.StateFlow

/** Autenticación. La interfaz solo conoce este contrato, no Firebase. */
interface AuthRepository {
    val estado: StateFlow<EstadoSesion>
    val uidActual: String?
    suspend fun registrar(email: String, contrasena: String): ResultadoAuth
    suspend fun iniciarSesion(email: String, contrasena: String): ResultadoAuth
    /** Comprueba con el servidor que la sesión guardada siga siendo válida. */
    suspend fun verificarSesion()
    fun cerrarSesion()
}
