package io.github.scribbletime.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    /** Newest day first; within a day, latest note first. */
    @Query("SELECT * FROM entries ORDER BY date DESC, time DESC, createdAt DESC")
    fun observeAll(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun get(id: Long): Entry?

    @Query("SELECT id FROM entries WHERE createdAt = :createdAt LIMIT 1")
    suspend fun idByCreatedAt(createdAt: Long): Long?

    @Query("SELECT * FROM entries WHERE date = :date ORDER BY time, createdAt")
    suspend fun forDate(date: String): List<Entry>

    @Query("SELECT * FROM entries ORDER BY date, time, createdAt")
    suspend fun all(): List<Entry>

    @Insert
    suspend fun insert(entry: Entry): Long

    @Upsert
    suspend fun upsert(entry: Entry)

    @Upsert
    suspend fun upsertAll(entries: List<Entry>)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM entries")
    suspend fun deleteAll()
}
