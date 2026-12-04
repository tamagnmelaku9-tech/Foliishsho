package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FoliishoDatabase
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType
import com.example.data.service.DriverQueueService
import com.example.data.service.RealtimeQueueEvent
import com.example.data.service.SupabaseQueueClient
import com.example.data.service.SyncConnectionState
import com.example.data.service.TimestampWireFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: FoliishoDatabase
  private lateinit var service: DriverQueueService

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, FoliishoDatabase::class.java).allowMainThreadQueries().build()
    service =
      DriverQueueService(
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
  fun `app name matches Foliisho Driver`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("Foliisho Driver", appName)
  }

  @Test
  fun `initialize seeds stations and computes live active queue counts`() = runBlocking {
    service.initialize()
    val stations = service.stationsWithLiveCountsFlow.first()
    assertEquals(5, stations.size)

    val bole = stations.first { it.id == "STN-BOLE-04" }
    assertTrue(bole.benzene_available)
    assertTrue(bole.diesel_available)
    assertEquals(4, bole.active_queue_count)

    val cmc = stations.first { it.id == "STN-CMC-03" }
    assertEquals(0, cmc.active_queue_count)
  }

  @Test
  fun `joinQueue creates shared QueueEntry and computeCarsAhead filters by same fuel type`() =
    runBlocking {
      service.initialize()

      val ticket =
        service.joinQueue(
          stationId = "STN-BOLE-04",
          plateNumber = "aa-2-b88120",
          vehicleType = VehicleType.AUTOMOBILE,
          fuelType = FuelType.BENZENE,
          phoneNumber = "0911223344",
        )

      assertEquals("STN-BOLE-04", ticket.station_id)
      assertEquals(14, ticket.queue_number)
      assertEquals("AA-2-B88120", ticket.plate_number)
      assertEquals("Automobile", ticket.vehicle_type)
      assertEquals("Benzene", ticket.fuel_type)
      assertEquals("0911223344", ticket.phone_number)
      assertEquals("waiting", ticket.status)
      assertTrue(ticket.createdAtIso.endsWith("Z"))
      assertTrue(ticket.updatedAtIso.endsWith("Z"))

      val prefs = service.preferencesFlow.first()
      assertEquals(ticket.id, prefs.activeTicketId)

      val allEntries = service.allQueuesFlow.first()
      // Bole has 3 Benzene entries ahead (#10 fueling, #11 called, #13 waiting); #12 is Diesel so ignored
      val carsAhead = service.computeCarsAhead(ticket, allEntries)
      assertEquals(3, carsAhead)
    }

  @Test
  fun `simulator advances queue ahead, calls turn, and leaveQueue cancels ticket`() = runBlocking {
    service.initialize()

    val ticket =
      service.joinQueue(
        stationId = "STN-GERJI-05",
        plateNumber = "AA-3-C44510",
        vehicleType = VehicleType.BAJAJ,
        fuelType = FuelType.BENZENE,
        phoneNumber = null,
      )

    // Gerji has 1 Benzene waiting (#3) and 1 Diesel waiting (#4)
    val initialAhead = service.computeCarsAhead(ticket, service.allQueuesFlow.first())
    assertEquals(1, initialAhead)

    // Advance #3 from WAITING -> CALLED -> FUELING -> COMPLETED (3 steps completes #3)
    assertTrue(service.simulateAdvanceQueueAhead(ticket))
    assertTrue(service.simulateAdvanceQueueAhead(ticket))
    assertTrue(service.simulateAdvanceQueueAhead(ticket))

    val afterAhead = service.computeCarsAhead(ticket, service.allQueuesFlow.first())
    assertEquals(0, afterAhead)

    // Coordinator calls driver's turn
    service.simulateCoordinatorStatus(ticket.id, QueueStatus.CALLED)
    val calledTicket = service.allQueuesFlow.first().firstOrNull { it.id == ticket.id }
    assertNotNull(calledTicket)
    assertEquals("called", calledTicket?.status)

    // Driver leaves queue
    service.leaveQueue(ticket.id)
    val cancelledTicket = service.allQueuesFlow.first().firstOrNull { it.id == ticket.id }
    assertEquals("cancelled", cancelledTicket?.status)
    assertEquals(0, service.computeCarsAhead(cancelledTicket!!, service.allQueuesFlow.first()))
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
