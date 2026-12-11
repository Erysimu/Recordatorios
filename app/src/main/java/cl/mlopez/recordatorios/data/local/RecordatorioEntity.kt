package cl.mlopez.recordatorios.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Operación local que todavía no confirma la fuente cloud. */
enum class OperacionPendiente { NINGUNA, CREAR, ACTUALIZAR, ELIMINAR }

/**
 * Esquema de Room. [uid] asocia cada fila con la cuenta dueña: las consultas siempre filtran
 * por la sesión activa, por lo que otra cuenta del mismo dispositivo no ve estos datos.
 */
@Entity(
    tableName = "recordatorios",
    indices = [Index("uid"), Index("operacionPendiente"), Index("estado"), Index("prioridad")],
)
data class RecordatorioEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val titulo: String,
    val descripcion: String?,
    val categoria: String,
    val prioridad: String,
    val estado: String,
    val fechaLimiteEpochDia: Long?,
    val creadoEn: Long,
    val actualizadoEn: Long,
    // Información de sincronización
    val operacionPendiente: String = OperacionPendiente.NINGUNA.name,
    val eliminado: Boolean = false,
    val intentos: Int = 0,
    val ultimoError: String? = null,
    val requiereIntervencion: Boolean = false,
)
