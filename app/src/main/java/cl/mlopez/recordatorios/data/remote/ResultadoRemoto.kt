package cl.mlopez.recordatorios.data.remote

/** Interpretación única de las respuestas de la fuente cloud, usada solo en la capa de datos. */
sealed interface ResultadoRemoto<out T> {
    data class Exito<T>(val datos: T) : ResultadoRemoto<T>
    /** Las reglas de seguridad rechazaron la operación (dato ajeno o inválido). */
    data class Denegado(val detalle: String) : ResultadoRemoto<Nothing>
    data class ErrorServidor(val detalle: String) : ResultadoRemoto<Nothing>
    data object Timeout : ResultadoRemoto<Nothing>
    data object SinConexion : ResultadoRemoto<Nothing>
    data object SinSesion : ResultadoRemoto<Nothing>
}
