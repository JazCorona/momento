package com.jazcorona.momento.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Una foto temporal. El archivo vive en filesDir/moments/<fileName>. */
@Entity(tableName = "moments")
data class Moment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val createdAt: Long,
    val expiresAt: Long,
)

/** Evento de diagnóstico local. Nunca sale del teléfono salvo que Jaz lo exporte. */
@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val type: String,
    val detail: String = "",
    val durationMs: Long? = null,
)

@Dao
interface MomentDao {
    /** Solo las vigentes: la expiración lógica no depende de que el borrado físico ya haya corrido. */
    @Query("SELECT * FROM moments WHERE expiresAt > :now ORDER BY createdAt DESC")
    fun observeActive(now: Long): Flow<List<Moment>>

    @Query("SELECT * FROM moments WHERE id = :id")
    suspend fun get(id: Long): Moment?

    @Query("SELECT * FROM moments WHERE expiresAt <= :now")
    suspend fun expired(now: Long): List<Moment>

    @Query("SELECT * FROM moments")
    suspend fun all(): List<Moment>

    @Query("SELECT fileName FROM moments")
    suspend fun allFileNames(): List<String>

    @Insert
    suspend fun insert(moment: Moment): Long

    @Query("UPDATE moments SET expiresAt = :expiresAt WHERE id = :id")
    suspend fun setExpiry(id: Long, expiresAt: Long)

    @Query("DELETE FROM moments WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface EventDao {
    @Insert
    suspend fun insert(event: Event)

    @Query("SELECT * FROM events ORDER BY at ASC")
    suspend fun all(): List<Event>
}

@Database(entities = [Moment::class, Event::class], version = 1, exportSchema = true)
abstract class MomentoDb : RoomDatabase() {
    abstract fun moments(): MomentDao
    abstract fun events(): EventDao
}
