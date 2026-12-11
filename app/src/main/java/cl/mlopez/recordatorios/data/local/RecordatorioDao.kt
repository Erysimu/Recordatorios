package cl.mlopez.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Todas las consultas reciben el uid de la sesión activa. */
@Dao
interface RecordatorioDao {

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND eliminado = 0 ORDER BY creadoEn DESC")
    fun observarTodos(uid: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND eliminado = 0 AND estado != :estadoExcluido ORDER BY creadoEn DESC")
    fun observarExcluyendoEstado(uid: String, estadoExcluido: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND eliminado = 0 AND prioridad = :prioridad ORDER BY creadoEn DESC")
    fun observarPorPrioridad(uid: String, prioridad: String): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND id = :id AND eliminado = 0")
    fun observarPorId(uid: String, id: String): Flow<RecordatorioEntity?>

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND id = :id")
    suspend fun obtenerPorId(uid: String, id: String): RecordatorioEntity?

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerPorIdCualquierUsuario(id: String): RecordatorioEntity?

    @Query("SELECT * FROM recordatorios WHERE uid = :uid AND operacionPendiente != 'NINGUNA' ORDER BY actualizadoEn ASC")
    suspend fun obtenerPendientes(uid: String): List<RecordatorioEntity>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE uid = :uid AND operacionPendiente != 'NINGUNA'")
    fun observarCantidadPendientes(uid: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE uid = :uid AND operacionPendiente != 'NINGUNA'")
    suspend fun contarPendientes(uid: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(recordatorio: RecordatorioEntity)

    @Update
    suspend fun actualizar(recordatorio: RecordatorioEntity)

    @Upsert
    suspend fun upsert(recordatorio: RecordatorioEntity)

    @Query("DELETE FROM recordatorios WHERE id = :id")
    suspend fun eliminarDefinitivo(id: String)

    /** Al cerrar sesión: borra la copia local ya sincronizada (sigue disponible en la nube). */
    @Query("DELETE FROM recordatorios WHERE uid = :uid AND operacionPendiente = 'NINGUNA'")
    suspend fun eliminarSincronizadosDe(uid: String)
}
