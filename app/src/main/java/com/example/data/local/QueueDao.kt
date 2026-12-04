package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.QueueEntry
import com.example.data.model.StationConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {

  @Query("SELECT * FROM queue_entries ORDER BY queue_number ASC, created_at ASC")
  fun observeAllQueueEntries(): Flow<List<QueueEntry>>

  @Query(
    """
    SELECT * FROM queue_entries
    WHERE station_id = :stationId AND created_at >= :dayStartMillis
    ORDER BY queue_number ASC
    """
  )
  fun observeStationQueue(stationId: String, dayStartMillis: Long): Flow<List<QueueEntry>>

  @Query(
    """
    SELECT MAX(queue_number) FROM queue_entries
    WHERE station_id = :stationId AND created_at >= :dayStartMillis
    """
  )
  suspend fun getMaxQueueNumberForDay(stationId: String, dayStartMillis: Long): Int?

  @Query("SELECT * FROM queue_entries WHERE id = :id LIMIT 1")
  suspend fun getEntryById(id: String): QueueEntry?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: QueueEntry)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<QueueEntry>)

  @Query("DELETE FROM queue_entries")
  suspend fun deleteAllEntries()

  @Transaction
  suspend fun replaceAllEntries(entries: List<QueueEntry>) {
    deleteAllEntries()
    if (entries.isNotEmpty()) {
      insertAll(entries)
    }
  }

  @Query("DELETE FROM queue_entries WHERE id = :id")
  suspend fun deleteEntryById(id: String)

  @Query("SELECT * FROM station_configs WHERE station_id = :stationId LIMIT 1")
  fun observeStationConfig(stationId: String): Flow<StationConfig?>

  @Query("SELECT * FROM station_configs WHERE station_id = :stationId LIMIT 1")
  suspend fun getStationConfig(stationId: String): StationConfig?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStationConfig(config: StationConfig)
}
