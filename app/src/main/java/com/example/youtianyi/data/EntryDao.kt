package com.example.youtianyi.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY date DESC")
    fun observeAll(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE date = :date")
    suspend fun find(date: String): Entry?

    @Upsert
    suspend fun save(entry: Entry)

    @Query("DELETE FROM entries")
    suspend fun clear()

    @Query("SELECT * FROM entries WHERE date BETWEEN :from AND :to ORDER BY date")
    suspend fun between(from: String, to: String): List<Entry>
}
