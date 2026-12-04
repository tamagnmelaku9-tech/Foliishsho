package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.FuelStation
import com.example.data.model.QueueEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface QueueDao {

  @Query("SELECT * FROM queue_entries ORDER BY queue_number ASC, created_at ASC")
  fun observeAllQueueEntries(): Flow<List<QueueEntry>>

  @Query("SELECT * FROM queue_entries WHERE id = :id LIMIT 1")
  fun observeEntryById(id: String): Flow<QueueEntry?>

  @Query("SELECT * FROM queue_entries WHERE id = :id LIMIT 1")
  suspend fun getEntryById(id: String): QueueEntry?

  @Query("SELECT MAX(queue_number) FROM queue_entries WHERE station_id = :stationId")
  suspend fun getMaxQueueNumberForStation(stationId: String): Int?

  @Query("SELECT COUNT(*) FROM queue_entries")
  suspend fun countAllEntries(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: QueueEntry)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<QueueEntry>)

  @Query("UPDATE queue_entries SET status = :status, updated_at = :updatedAt WHERE id = :id")
  suspend fun updateStatus(id: String, status: String, updatedAt: Long)

  @Query("DELETE FROM queue_entries WHERE id = :id")
  suspend fun deleteEntryById(id: String)

  @Query("SELECT * FROM fuel_stations ORDER BY active_queue_count ASC, name ASC")
  fun observeAllStations(): Flow<List<FuelStation>>

  @Query("SELECT * FROM fuel_stations WHERE id = :stationId LIMIT 1")
  suspend fun getStationById(stationId: String): FuelStation?

  @Query("SELECT COUNT(*) FROM fuel_stations")
  suspend fun countStations(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStations(stations: List<FuelStation>)

  @Transaction
  suspend fun replaceRemoteEntriesPreserveSimulated(remoteEntries: List<QueueEntry>) {
    insertAll(remoteEntries)
  }
}
