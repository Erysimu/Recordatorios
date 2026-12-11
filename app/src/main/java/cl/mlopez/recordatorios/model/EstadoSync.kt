package cl.mlopez.recordatorios.model

/**
 * Estado global de la sincronización que se comunica a la interfaz.
 * No contiene detalles de Retrofit ni códigos HTTP crudos: el repositorio ya los interpretó.
 */
sealed interface EstadoSync {
    data object Inactivo : EstadoSync
    data object Sincronizando : EstadoSync
    data object SinConexion : EstadoSync
    data class Completado(val enviados: Int, val recibidos: Int, val hora: Long) : EstadoSync
    data class Fallido(val mensaje: String) : EstadoSync
}
