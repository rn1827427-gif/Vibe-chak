package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VibeDao {
    @Query("SELECT * FROM vibe_entries ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<VibeEntry>>

    @Query("SELECT * FROM vibe_entries WHERE dateString = :dateString LIMIT 1")
    fun getEntryForDate(dateString: String): Flow<VibeEntry?>

    @Query("SELECT * FROM vibe_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: Int): VibeEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: VibeEntry): Long

    @Update
    suspend fun updateEntry(entry: VibeEntry)

    @Delete
    suspend fun deleteEntry(entry: VibeEntry)

    @Query("DELETE FROM vibe_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Int)

    @Query("SELECT COUNT(*) FROM vibe_entries")
    suspend fun getEntryCount(): Int
}
