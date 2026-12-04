package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.QueueEntry
import com.example.data.model.StationConfig

@Database(
  entities = [QueueEntry::class, StationConfig::class],
  version = 1,
  exportSchema = false,
)
abstract class FoliishoDatabase : RoomDatabase() {
  abstract fun queueDao(): QueueDao

  companion object {
    @Volatile
    private var INSTANCE: FoliishoDatabase? = null

    fun getInstance(context: Context): FoliishoDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                FoliishoDatabase::class.java,
                "foliisho_coordinator.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
