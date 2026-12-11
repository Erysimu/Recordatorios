package cl.mlopez.recordatorios.model

/** Usuario autenticado, sin detalles del proveedor (Firebase no llega a la interfaz). */
data class Usuario(val uid: String, val email: String)

sealed interface EstadoSesion {
    /** Se está verificando si existe una sesión guardada. */
    data object Verificando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class Activa(val usuario: Usuario) : EstadoSesion
    /** La sesión guardada ya no es válida (cuenta eliminada, deshabilitada o token revocado). */
    data class Invalida(val motivo: String) : EstadoSesion
}

sealed interface ResultadoAuth {
    data class Exito(val usuario: Usuario) : ResultadoAuth
    data class Error(val mensaje: String) : ResultadoAuth
}
