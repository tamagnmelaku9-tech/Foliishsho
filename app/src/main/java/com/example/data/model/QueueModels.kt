package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class QueueStatus(val wireValue: String) {
  WAITING("waiting"),
  CALLED("called"),
  FUELING("fueling"),
  COMPLETED("completed"),
  CANCELLED("cancelled");

  val isActive: Boolean
    get() = this == WAITING || this == CALLED || this == FUELING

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
 * Shared Queue Item Schema matching Foliisho Coordinator and Supabase `public.queues`.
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

  val createdAtIso: String
    get() = formatIsoUtc(created_at)

  val updatedAtIso: String
    get() = formatIsoUtc(updated_at)
}

/**
 * Shared Station Schema matching Foliisho Coordinator.
 */
@Entity(tableName = "fuel_stations")
data class FuelStation(
  @PrimaryKey val id: String,
  val name: String,
  val name_am: String,
  val area_or_landmark: String,
  val area_or_landmark_am: String,
  val benzene_available: Boolean,
  val diesel_available: Boolean,
  val active_queue_count: Int,
)

enum class AppLanguage(val code: String) {
  ENGLISH("en"),
  AMHARIC("am");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      if (code == AMHARIC.code) AMHARIC else ENGLISH
  }
}

fun formatIsoUtc(millis: Long): String {
  val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
  sdf.timeZone = TimeZone.getTimeZone("UTC")
  return sdf.format(Date(millis))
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
