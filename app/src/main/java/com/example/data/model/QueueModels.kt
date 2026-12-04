package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

enum class QueueStatus(val wireValue: String) {
  WAITING("waiting"),
  CALLED("called"),
  FUELING("fueling"),
  COMPLETED("completed"),
  CANCELLED("cancelled");

  companion object {
    fun fromWire(value: String): QueueStatus =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: WAITING
  }
}

enum class VehicleType(val wireValue: String) {
  BAJAJ("Bajaj"),
  AUTOMOBILE("Automobile"),
  MINIBUS("Minibus"),
  TRUCK("Truck"),
  MOTORBIKE("Motorbike");

  companion object {
    fun fromWire(value: String): VehicleType =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: AUTOMOBILE
  }
}

enum class FuelType(val wireValue: String) {
  BENZENE("Benzene"),
  DIESEL("Diesel");

  companion object {
    fun fromWire(value: String): FuelType =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: BENZENE
  }
}

/**
 * Strict Queue Schema designed for 1:1 sync with the future Foliisho Driver Android App
 * and Supabase/Firebase backend tables.
 */
@Entity(tableName = "queue_entries")
data class QueueEntry(
  @PrimaryKey val id: String,
  val station_id: String,
  val queue_number: Int,
  val plate_number: String,
  val vehicle_type: String,
  val fuel_type: String,
  val phone_number: String? = null,
  val status: String,
  val created_at: Long,
  val updated_at: Long,
) {
  val statusEnum: QueueStatus
    get() = QueueStatus.fromWire(status)

  val vehicleTypeEnum: VehicleType
    get() = VehicleType.fromWire(vehicle_type)

  val fuelTypeEnum: FuelType
    get() = FuelType.fromWire(fuel_type)
}

@Entity(tableName = "station_configs")
data class StationConfig(
  @PrimaryKey val station_id: String,
  val station_name: String,
  val station_name_am: String,
  val is_fuel_available: Boolean = true,
  val benzene_available: Boolean = true,
  val diesel_available: Boolean = true,
  val updated_at: Long = System.currentTimeMillis(),
)

data class CoordinatorSession(
  val stationId: String = "",
  val stationName: String = "",
  val stationNameAm: String = "",
  val isDemoMode: Boolean = false,
  val isAuthenticated: Boolean = false,
)

enum class AppLanguage(val code: String) {
  ENGLISH("en"),
  AMHARIC("am");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      if (code == AMHARIC.code) AMHARIC else ENGLISH
  }
}

fun startOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
  val cal = Calendar.getInstance()
  cal.timeInMillis = nowMillis
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}
