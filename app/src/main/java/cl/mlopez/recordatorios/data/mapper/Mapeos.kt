package cl.mlopez.recordatorios.data.mapper

import cl.mlopez.recordatorios.data.local.OperacionPendiente
import cl.mlopez.recordatorios.data.local.RecordatorioEntity
import cl.mlopez.recordatorios.model.Categoria
import cl.mlopez.recordatorios.model.EstadoRecordatorio
import cl.mlopez.recordatorios.model.EstadoSincronizacion
import cl.mlopez.recordatorios.model.Prioridad
import cl.mlopez.recordatorios.model.Recordatorio
import java.time.LocalDate

/*
 * Mapeos explícitos entre:
 *  - Documento de Firestore (Map)  → modelo remoto (nombres en inglés)
 *  - RecordatorioEntity            → esquema de Room
 *  - Recordatorio                  → modelo de dominio usado por ViewModel y pantallas
 */

// ---------- Entity → Dominio ----------

fun RecordatorioEntity.aDominio(): Recordatorio? {
    val categoria = Categoria.desdeNombre(categoria) ?: return null
    val prioridad = Prioridad.entries.firstOrNull { it.name == prioridad } ?: return null
    val estado = EstadoRecordatorio.entries.firstOrNull { it.name == estado } ?: return null
    return Recordatorio(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        estado = estado,
        fechaLimite = fechaLimiteEpochDia?.let(LocalDate::ofEpochDay),
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
        sincronizacion = when {
            operacionPendiente == OperacionPendiente.NINGUNA.name -> EstadoSincronizacion.SINCRONIZADO
            requiereIntervencion -> EstadoSincronizacion.REQUIERE_INTENTO
            else -> EstadoSincronizacion.PENDIENTE
        },
        mensajeSincronizacion = ultimoError,
    )
}

// ---------- Entity → documento Firestore ----------

fun RecordatorioEntity.aDocumento(): Map<String, Any?> = mapOf(
    "id" to id,
    "ownerUid" to uid,
    "title" to titulo,
    "description" to descripcion,
    "category" to when (categoria) {
        Categoria.Trabajo.nombre -> "work"
        Categoria.Personal.nombre -> "personal"
        Categoria.Estudio.nombre -> "study"
        Categoria.Salud.nombre -> "health"
        else -> "personal"
    },
    "priority" to when (prioridad) {
        Prioridad.ALTA.name -> "high"
        Prioridad.MEDIA.name -> "medium"
        else -> "low"
    },
    "status" to when (estado) {
        EstadoRecordatorio.EN_PROGRESO.name -> "in_progress"
        EstadoRecordatorio.COMPLETADO.name -> "done"
        else -> "pending"
    },
    "dueDate" to fechaLimiteEpochDia?.let { LocalDate.ofEpochDay(it).toString() },
    "createdAt" to creadoEn,
    "updatedAt" to actualizadoEn,
)

// ---------- documento Firestore → Entity ----------

/** Devuelve null si el documento trae valores que la aplicación no reconoce. */
fun Map<String, Any?>.aEntidadSincronizada(uidSesion: String): RecordatorioEntity? {
    val id = this["id"] as? String ?: return null
    val titulo = this["title"] as? String ?: return null
    if (id.isBlank() || titulo.isBlank()) return null
    if (this["ownerUid"] != uidSesion) return null // nunca se aceptan datos de otra cuenta
    val categoria = when (this["category"]) {
        "work" -> Categoria.Trabajo
        "personal" -> Categoria.Personal
        "study" -> Categoria.Estudio
        "health" -> Categoria.Salud
        else -> return null
    }
    val prioridad = when (this["priority"]) {
        "high" -> Prioridad.ALTA
        "medium" -> Prioridad.MEDIA
        "low" -> Prioridad.BAJA
        else -> return null
    }
    val estado = when (this["status"]) {
        "pending" -> EstadoRecordatorio.PENDIENTE
        "in_progress" -> EstadoRecordatorio.EN_PROGRESO
        "done" -> EstadoRecordatorio.COMPLETADO
        else -> return null
    }
    return RecordatorioEntity(
        id = id,
        uid = uidSesion,
        titulo = titulo,
        descripcion = this["description"] as? String,
        categoria = categoria.nombre,
        prioridad = prioridad.name,
        estado = estado.name,
        fechaLimiteEpochDia = (this["dueDate"] as? String)?.let { runCatching { LocalDate.parse(it).toEpochDay() }.getOrNull() },
        creadoEn = (this["createdAt"] as? Number)?.toLong() ?: 0L,
        actualizadoEn = (this["updatedAt"] as? Number)?.toLong() ?: 0L,
        operacionPendiente = OperacionPendiente.NINGUNA.name,
    )
}
