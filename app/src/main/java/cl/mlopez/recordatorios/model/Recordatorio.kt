package cl.mlopez.recordatorios.model

import java.time.LocalDate

/**
 * Categorías permitidas. Se modelan con una sealed class para que el compilador
 * conozca todas las opciones posibles y los `when` sean exhaustivos.
 */
sealed class Categoria(val nombre: String) {
    data object Trabajo : Categoria("Trabajo")
    data object Personal : Categoria("Personal")
    data object Estudio : Categoria("Estudio")
    data object Salud : Categoria("Salud")

    companion object {
        /** Set: garantiza que no existan categorías repetidas. Se usa lazy para evitar
         *  problemas de orden de inicialización entre la sealed class y sus objetos. */
        val todas: Set<Categoria> by lazy { linkedSetOf(Trabajo, Personal, Estudio, Salud) }

        fun desdeNombre(nombre: String): Categoria? = todas.firstOrNull { it.nombre == nombre }
    }
}

enum class Prioridad(val etiqueta: String) {
    BAJA("Baja"),
    MEDIA("Media"),
    ALTA("Alta"),
}

enum class EstadoRecordatorio(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_PROGRESO("En progreso"),
    COMPLETADO("Completado"),
}

/** Situación del registro respecto del servicio remoto, visible para la persona usuaria. */
enum class EstadoSincronizacion(val etiqueta: String) {
    SINCRONIZADO("Sincronizado"),
    PENDIENTE("Pendiente de sincronizar"),
    REQUIERE_INTENTO("Requiere un nuevo intento"),
}

/**
 * Modelo de dominio usado por ViewModel y pantallas. No depende de Room ni de Retrofit.
 * El id es un UUID generado en el dispositivo: es estable y sirve como clave de idempotencia.
 */
data class Recordatorio(
    val id: String,
    val titulo: String,
    val descripcion: String? = null,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio = EstadoRecordatorio.PENDIENTE,
    val fechaLimite: LocalDate? = null,
    val creadoEn: Long = 0L,
    val actualizadoEn: Long = 0L,
    val sincronizacion: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    val mensajeSincronizacion: String? = null,
)

/** Datos que ingresa la persona usuaria antes de que el repositorio asigne un id. */
data class NuevoRecordatorio(
    val titulo: String,
    val descripcion: String?,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio = EstadoRecordatorio.PENDIENTE,
)
