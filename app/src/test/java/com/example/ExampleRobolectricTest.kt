package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FoliishoDatabase
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType
import com.example.data.service.AuthErrorReason
import com.example.data.service.AuthResult
import com.example.data.service.QueueService
import com.example.data.service.RealtimeQueueEvent
import com.example.data.service.SupabaseQueueClient
import com.example.data.service.SyncConnectionState
import com.example.data.service.TimestampWireFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: FoliishoDatabase
  private lateinit var service: QueueService

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, FoliishoDatabase::class.java).allowMainThreadQueries().build()
    service =
      QueueService(
        context = context,
        queueDao = db.queueDao(),
        supabaseClient =
          SupabaseQueueClient(
            supabaseUrl = "https://iaswmbyfooowxxempeqciw.supabase.co",
            anonKey = "MY_SUPABASE_ANON_KEY",
          ),
      )
  }

  @After
  fun teardown() {
    service.stopRealtimeSync()
    db.close()
  }

  @Test
  fun `app name matches Foliisho Coordinator`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("Foliisho Coordinator", appName)
  }

  @Test
  fun `login validates station id and 4 or 6 digit pin`() = runBlocking {
    val emptyStation = service.loginWithStationPin("", "1234")
    assertEquals(AuthResult.Error(AuthErrorReason.EMPTY_STATION_ID), emptyStation)

    val badPinLength = service.loginWithStationPin("STN-BOLE-04", "123")
    assertEquals(AuthResult.Error(AuthErrorReason.INVALID_PIN_FORMAT), badPinLength)

    val wrongPresetPin = service.loginWithStationPin("STN-BOLE-04", "9999")
    assertEquals(AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS), wrongPresetPin)

    val valid4Digit = service.loginWithStationPin("STN-BOLE-04", "1234")
    assertTrue(valid4Digit is AuthResult.Success)

    val valid6Digit = service.loginWithStationPin("STN-PIASSA-01", "112233")
    assertTrue(valid6Digit is AuthResult.Success)
  }

  @Test
  fun `quickConnect does not seed fake offline data and insert fails loudly without anon key`() =
    runBlocking {
      val session = service.quickConnectDefaultStation()
      assertTrue(session.isAuthenticated)

      // No offline demo rows should be seeded
      val initialQueue = service.observeAllQueues().first()
      assertEquals(0, initialQueue.size)

      // Attempting to add walk-in vehicle without Supabase key must fail loudly and NOT insert locally
      val insertResult =
        service.addWalkInVehicle(
          stationId = session.stationId,
          plateNumber = "AA-2-99100",
          vehicleType = VehicleType.BAJAJ,
          fuelType = FuelType.BENZENE,
          phoneNumber = "0911001122",
        )
      assertTrue(insertResult.isFailure)
      val errMsg = insertResult.exceptionOrNull()?.message.orEmpty()
      assertTrue(errMsg.contains("supabaseUrl: https://iaswmbyfooowxxempeqciw.supabase.co"))
      assertTrue(errMsg.contains("error.message:"))
      assertTrue(errMsg.contains("error.details:"))
      assertTrue(errMsg.contains("error.hint:"))
      assertEquals(errMsg, service.lastSyncError.value)
      assertEquals(0, service.observeAllQueues().first().size)
    }

  @Test
  fun `supabase client encodes and parses ISO and epoch timestamps plus realtime events`() {
    val client =
      SupabaseQueueClient(
        supabaseUrl = "https://iaswmbyfooowxxempeqciw.supabase.co",
        anonKey = "test-key",
      )
    assertTrue(client.isConfigured)

    val sample =
      QueueEntry(
        id = "11111111-1111-1111-1111-111111111111",
        station_id = "STN-BOLE-04",
        queue_number = 12,
        plate_number = "AA-2-B99881",
        vehicle_type = "Automobile",
        fuel_type = "Benzene",
        phone_number = "0911223344",
        status = "waiting",
        created_at = 1764770000000L,
        updated_at = 1764770060000L,
      )

    val isoJson = client.encodeQueueEntry(sample, TimestampWireFormat.ISO_8601)
    assertTrue(isoJson.getString("created_at").endsWith("Z"))
    val parsedIso = client.parseQueueEntry(isoJson)
    assertEquals(sample.id, parsedIso.id)
    assertEquals(sample.queue_number, parsedIso.queue_number)
    assertEquals(sample.created_at, parsedIso.created_at)

    val epochJson = client.encodeQueueEntry(sample, TimestampWireFormat.EPOCH_MILLIS)
    assertEquals(1764770000000L, epochJson.getLong("created_at"))
    val parsedEpoch = client.parseQueueEntry(epochJson)
    assertEquals(sample.created_at, parsedEpoch.created_at)

    var lastStatus: SyncConnectionState? = null
    val events = mutableListOf<RealtimeQueueEvent>()

    val joinReply =
      JSONObject()
        .put("topic", "realtime:public:queues")
        .put("event", "phx_reply")
        .put("payload", JSONObject().put("status", "ok"))
        .toString()
    client.handleRealtimeMessage(joinReply, { events.add(it) }, { st, _ -> lastStatus = st })
    assertEquals(SyncConnectionState.CONNECTED, lastStatus)

    val updatePayload =
      JSONObject()
        .put("topic", "realtime:public:queues")
        .put("event", "postgres_changes")
        .put(
          "payload",
          JSONObject()
            .put(
              "data",
              JSONObject()
                .put("type", "UPDATE")
                .put("record", isoJson.put("status", "called")),
            ),
        )
        .toString()
    client.handleRealtimeMessage(updatePayload, { events.add(it) }, { _, _ -> })
    assertEquals(1, events.size)
    val upserted = (events.first() as RealtimeQueueEvent.Upsert).entry
    assertEquals("called", upserted.status)

    val deletePayload =
      JSONObject()
        .put("topic", "realtime:public:queues")
        .put("event", "postgres_changes")
        .put(
          "payload",
          JSONObject()
            .put(
              "data",
              JSONObject()
                .put("type", "DELETE")
                .put("old_record", JSONObject().put("id", sample.id)),
            ),
        )
        .toString()
    client.handleRealtimeMessage(deletePayload, { events.add(it) }, { _, _ -> })
    assertEquals(2, events.size)
    assertEquals(sample.id, (events[1] as RealtimeQueueEvent.Delete).id)
  }
}
