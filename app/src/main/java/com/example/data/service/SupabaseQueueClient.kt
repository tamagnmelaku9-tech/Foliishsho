package com.example.data.service

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import java.net.URLEncoder
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject

enum class SyncConnectionState {
  MISSING_KEY,
  CONNECTING,
  CONNECTED,
  ERROR,
}

sealed interface RealtimeQueueEvent {
  data class Upsert(val entry: QueueEntry) : RealtimeQueueEvent
  data class Delete(val id: String) : RealtimeQueueEvent
  data object RefreshRequested : RealtimeQueueEvent
}

enum class TimestampWireFormat {
  ISO_8601,
  EPOCH_MILLIS,
}

class SupabaseQueueClient(
  private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
  private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .pingInterval(20, TimeUnit.SECONDS)
      .build(),
) {

  companion object {
    private const val TAG = "SupabaseQueueClient"
    const val TABLE_QUEUES = "queues"
    private const val COLUMNS =
      "id,station_id,queue_number,plate_number,vehicle_type,fuel_type,phone_number,status,created_at,updated_at"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }

  val activeSupabaseUrl: String
    get() = supabaseUrl

  @Volatile
  private var detectedTimestampFormat: TimestampWireFormat = TimestampWireFormat.ISO_8601

  val isConfigured: Boolean
    get() =
      supabaseUrl.isNotBlank() &&
        anonKey.isNotBlank() &&
        anonKey != "MY_SUPABASE_ANON_KEY" &&
        anonKey != "YOUR_SUPABASE_ANON_KEY"

  fun missingKeyMessage(): String =
    formatDetailedError(
      httpCode = null,
      errorMessage = "SUPABASE_ANON_KEY is not configured. Add SUPABASE_ANON_KEY in the AI Studio Secrets panel.",
      errorDetails = "anonKey is empty or placeholder",
      errorHint = "Set SUPABASE_ANON_KEY in Secrets panel and rebuild",
    )

  /**
   * Fetches all rows from `public.queues` ordered by queue_number ASC.
   */
  suspend fun fetchAllQueues(): Result<List<QueueEntry>> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        val msg = missingKeyMessage()
        Log.e(TAG, "fetchAllQueues failed:\n$msg")
        return@withContext Result.failure(SupabaseHttpException(0, msg))
      }
      try {
        val url =
          "${supabaseUrl.trimEnd('/')}/rest/v1/$TABLE_QUEUES" +
            "?order=queue_number.asc&select=$COLUMNS"
        val request = baseRequestBuilder(url).get().build()
        httpClient.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val formatted = extractSupabaseError(response.code, body)
            Log.e(TAG, "fetchAllQueues HTTP error:\n$formatted")
            throw SupabaseHttpException(response.code, formatted)
          }
          val array = JSONArray(body.ifBlank { "[]" })
          val entries =
            buildList(array.length()) {
              for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                detectTimestampFormatFromJson(obj)
                add(parseQueueEntry(obj))
              }
            }
          Result.success(entries)
        }
      } catch (e: SupabaseHttpException) {
        Result.failure(e)
      } catch (t: Throwable) {
        val isDnsFailure = t is UnknownHostException || t.cause is UnknownHostException
        val host = runCatching { java.net.URI(supabaseUrl).host }.getOrNull().orEmpty()
        val formatted =
          formatDetailedError(
            httpCode = null,
            errorMessage = "${t::class.java.simpleName}: ${t.message ?: "Request failed"}",
            errorDetails = t.cause?.message ?: "null",
            errorHint =
              if (isDnsFailure) {
                "DNS could not resolve '$host'. Check internet access and verify the exact Project URL in Supabase Dashboard -> Settings -> API (project ref length is ${host.substringBefore('.').length}; Supabase refs are normally 20 chars)."
              } else {
                "Verify SUPABASE_URL DNS/network connectivity"
              },
          )
        if (isDnsFailure) {
          Log.w(TAG, "fetchAllQueues DNS unresolved:\n$formatted")
        } else {
          Log.w(TAG, "fetchAllQueues exception:\n$formatted", t)
        }
        Result.failure(SupabaseHttpException(0, formatted, t))
      }
    }

  /**
   * Inserts a vehicle directly into Supabase `public.queues` (`supabase.from('queues').insert(...)`).
   */
  suspend fun insertQueueEntry(entry: QueueEntry): Result<QueueEntry> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        val msg = missingKeyMessage()
        Log.e(TAG, "insertQueueEntry failed:\n$msg")
        return@withContext Result.failure(SupabaseHttpException(0, msg))
      }
      executeWithTimestampFallback(operationName = "insertQueueEntry") { format ->
        val url = "${supabaseUrl.trimEnd('/')}/rest/v1/$TABLE_QUEUES"
        val payload = encodeQueueEntry(entry, format).toString()
        Log.d(TAG, "POST $url payload=$payload")
        val request =
          baseRequestBuilder(url)
            .addHeader("Prefer", "return=representation")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val formatted = extractSupabaseError(response.code, body)
            Log.e(TAG, "insertQueueEntry HTTP error:\n$formatted")
            throw SupabaseHttpException(response.code, formatted)
          }
          val arr = JSONArray(body.ifBlank { "[]" })
          if (arr.length() > 0) parseQueueEntry(arr.getJSONObject(0)) else entry
        }
      }
    }

  /**
   * Updates status and updated_at on Supabase `public.queues` immediately.
   */
  suspend fun updateEntryStatus(
    entryId: String,
    newStatus: QueueStatus,
    updatedAtMillis: Long,
  ): Result<QueueEntry> =
    withContext(Dispatchers.IO) {
      if (!isConfigured) {
        val msg = missingKeyMessage()
        Log.e(TAG, "updateEntryStatus failed:\n$msg")
        return@withContext Result.failure(SupabaseHttpException(0, msg))
      }
      executeWithTimestampFallback(operationName = "updateEntryStatus") { format ->
        val encodedId = URLEncoder.encode(entryId, "UTF-8")
        val url = "${supabaseUrl.trimEnd('/')}/rest/v1/$TABLE_QUEUES?id=eq.$encodedId"
        val patchObj =
          JSONObject().apply {
            put("status", newStatus.wireValue)
            putTimestamp("updated_at", updatedAtMillis, format)
          }
        val request =
          baseRequestBuilder(url)
            .addHeader("Prefer", "return=representation")
            .patch(patchObj.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(request).execute().use { response ->
          val body = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            val formatted = extractSupabaseError(response.code, body)
            Log.e(TAG, "updateEntryStatus HTTP error:\n$formatted")
            throw SupabaseHttpException(response.code, formatted)
          }
          val arr = JSONArray(body.ifBlank { "[]" })
          if (arr.length() > 0) {
            parseQueueEntry(arr.getJSONObject(0))
          } else {
            val formatted =
              formatDetailedError(
                httpCode = 404,
                errorMessage = "Supabase update returned no row for id=$entryId",
                errorDetails = body.ifBlank { "Empty representation array []" },
                errorHint = "Check row existence or RLS SELECT/UPDATE policies on public.queues",
              )
            Log.e(TAG, "updateEntryStatus empty representation:\n$formatted")
            throw SupabaseHttpException(404, formatted)
          }
        }
      }
    }

  /**
   * Subscribes to real-time postgres_changes on `public.queues`.
   */
  fun subscribeToAllQueues(
    onEvent: (RealtimeQueueEvent) -> Unit,
    onStatus: (SyncConnectionState, String?) -> Unit,
  ): AutoCloseable {
    if (!isConfigured) {
      onStatus(SyncConnectionState.MISSING_KEY, missingKeyMessage())
      return AutoCloseable {}
    }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val closed = AtomicBoolean(false)
    val refCounter = AtomicInteger(1)
    var activeSocket: WebSocket? = null
    var heartbeatJob: Job? = null

    fun buildWsUrl(): String {
      val base = supabaseUrl.trimEnd('/')
      val wsBase =
        when {
          base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
          base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
          else -> base
        }
      val encodedKey = URLEncoder.encode(anonKey, "UTF-8")
      return "$wsBase/realtime/v1/websocket?apikey=$encodedKey&vsn=1.0.0"
    }

    fun startHeartbeat(ws: WebSocket) {
      heartbeatJob?.cancel()
      heartbeatJob =
        scope.launch {
          while (isActive && !closed.get()) {
            delay(25_000L)
            val hb =
              JSONObject()
                .put("topic", "phoenix")
                .put("event", "heartbeat")
                .put("payload", JSONObject())
                .put("ref", refCounter.getAndIncrement().toString())
            ws.send(hb.toString())
          }
        }
    }

    fun connect(attempt: Int) {
      if (closed.get()) return
      onStatus(SyncConnectionState.CONNECTING, null)
      val request = Request.Builder().url(buildWsUrl()).build()
      activeSocket =
        httpClient.newWebSocket(
          request,
          object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
              if (closed.get()) {
                webSocket.close(1000, "closed")
                return
              }
              val joinMsg =
                JSONObject().apply {
                  put("topic", "realtime:public:$TABLE_QUEUES")
                  put("event", "phx_join")
                  put("ref", refCounter.getAndIncrement().toString())
                  put(
                    "payload",
                    JSONObject().apply {
                      put(
                        "config",
                        JSONObject().apply {
                          put("broadcast", JSONObject().put("self", false))
                          put("presence", JSONObject().put("key", ""))
                          put(
                            "postgres_changes",
                            JSONArray().put(
                              JSONObject().apply {
                                put("event", "*")
                                put("schema", "public")
                                put("table", TABLE_QUEUES)
                              }
                            ),
                          )
                        },
                      )
                    },
                  )
                }
              webSocket.send(joinMsg.toString())
              startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
              if (closed.get()) return
              handleRealtimeMessage(
                text = text,
                onEvent = onEvent,
                onStatus = onStatus,
              )
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
              heartbeatJob?.cancel()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
              heartbeatJob?.cancel()
              if (!closed.get()) {
                scheduleReconnect(attempt)
              }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
              heartbeatJob?.cancel()
              if (!closed.get()) {
                val isDnsFailure = t is UnknownHostException || t.cause is UnknownHostException
                val host = runCatching { java.net.URI(supabaseUrl).host }.getOrNull().orEmpty()
                val formatted =
                  formatDetailedError(
                    httpCode = response?.code,
                    errorMessage = "${t::class.java.simpleName}: ${t.message ?: response?.message ?: "Realtime connection failed"}",
                    errorDetails = t.cause?.message ?: "null",
                    errorHint =
                      if (isDnsFailure) {
                        "DNS could not resolve '$host'. Check internet access and verify Project URL in Supabase Dashboard -> Settings -> API."
                      } else {
                        "Tap Retry to reconnect Realtime WebSocket"
                      },
                  )
                onStatus(SyncConnectionState.ERROR, formatted)
                if (!isDnsFailure) {
                  scheduleReconnect(attempt)
                }
              }
            }

            private fun scheduleReconnect(currentAttempt: Int) {
              scope.launch {
                val backoffMs = (2_000L * (1 shl currentAttempt.coerceAtMost(4))).coerceAtMost(30_000L)
                delay(backoffMs)
                if (!closed.get()) {
                  connect(currentAttempt + 1)
                }
              }
            }
          },
        )
    }

    connect(0)

    return AutoCloseable {
      closed.set(true)
      heartbeatJob?.cancel()
      activeSocket?.close(1000, "closed")
      scope.cancel()
    }
  }

  internal fun handleRealtimeMessage(
    text: String,
    onEvent: (RealtimeQueueEvent) -> Unit,
    onStatus: (SyncConnectionState, String?) -> Unit,
  ) {
    runCatching {
      val root = JSONObject(text)
      val event = root.optString("event")
      val topic = root.optString("topic")
      val payload = root.optJSONObject("payload") ?: return

      when (event) {
        "phx_reply" -> {
          if (topic.startsWith("realtime:")) {
            val status = payload.optString("status")
            if (status == "ok") {
              onStatus(SyncConnectionState.CONNECTED, null)
            } else if (status == "error") {
              val msg = payload.optJSONObject("response")?.optString("reason") ?: "Realtime join failed"
              onStatus(SyncConnectionState.ERROR, msg)
            }
          }
        }
        "postgres_changes" -> {
          val data = payload.optJSONObject("data") ?: payload
          val changeType = data.optString("type").uppercase(Locale.US)
          when (changeType) {
            "INSERT", "UPDATE" -> {
              val record = data.optJSONObject("record")
              if (record != null && record.has("id")) {
                detectTimestampFormatFromJson(record)
                onEvent(RealtimeQueueEvent.Upsert(parseQueueEntry(record)))
              } else {
                onEvent(RealtimeQueueEvent.RefreshRequested)
              }
            }
            "DELETE" -> {
              val oldRecord = data.optJSONObject("old_record")
              val deletedId = oldRecord?.optString("id").orEmpty()
              if (deletedId.isNotBlank()) {
                onEvent(RealtimeQueueEvent.Delete(deletedId))
              } else {
                onEvent(RealtimeQueueEvent.RefreshRequested)
              }
            }
          }
        }
      }
    }
  }

  private suspend fun <T> executeWithTimestampFallback(
    operationName: String,
    block: suspend (TimestampWireFormat) -> T,
  ): Result<T> {
    val firstFormat = detectedTimestampFormat
    return try {
      Result.success(block(firstFormat))
    } catch (e: SupabaseHttpException) {
      val msg = e.message.lowercase(Locale.US)
      val shouldRetryAlternate =
        e.code == 400 &&
          (msg.contains("bigint") ||
            msg.contains("integer") ||
            msg.contains("timestamp") ||
            msg.contains("invalid input syntax"))
      if (shouldRetryAlternate) {
        val altFormat =
          if (firstFormat == TimestampWireFormat.ISO_8601) TimestampWireFormat.EPOCH_MILLIS
          else TimestampWireFormat.ISO_8601
        detectedTimestampFormat = altFormat
        try {
          Result.success(block(altFormat))
        } catch (retryEx: SupabaseHttpException) {
          Log.e(TAG, "$operationName retry failed:\n${retryEx.message}", retryEx)
          Result.failure(retryEx)
        } catch (retryEx: Throwable) {
          val formatted =
            formatDetailedError(
              httpCode = null,
              errorMessage = "${retryEx::class.java.simpleName}: ${retryEx.message ?: "Retry failed"}",
              errorDetails = retryEx.cause?.message ?: "null",
              errorHint = "Check Supabase connection and schema",
            )
          Log.e(TAG, "$operationName retry exception:\n$formatted", retryEx)
          Result.failure(SupabaseHttpException(0, formatted, retryEx))
        }
      } else {
        Result.failure(e)
      }
    } catch (t: Throwable) {
      val formatted =
        formatDetailedError(
          httpCode = null,
          errorMessage = "${t::class.java.simpleName}: ${t.message ?: "Request failed"}",
          errorDetails = t.cause?.message ?: "null",
          errorHint = "Check supabaseUrl, internet access, and Supabase project status",
        )
      Log.e(TAG, "$operationName exception:\n$formatted", t)
      Result.failure(SupabaseHttpException(0, formatted, t))
    }
  }

  private fun extractSupabaseError(code: Int, body: String): String {
    if (body.isBlank()) {
      return formatDetailedError(
        httpCode = code,
        errorMessage = "Empty HTTP $code error response from Supabase",
        errorDetails = "null",
        errorHint = "null",
      )
    }
    return try {
      val json = JSONObject(body)
      val errorMessage =
        json.optString("message").takeIf { it.isNotBlank() }
          ?: json.optString("error_description").takeIf { it.isNotBlank() }
          ?: json.optString("error").takeIf { it.isNotBlank() }
          ?: body
      val errorDetails = json.optString("details").ifBlank { "null" }
      val errorHint = json.optString("hint").ifBlank { "null" }
      formatDetailedError(
        httpCode = code,
        errorMessage = errorMessage,
        errorDetails = errorDetails,
        errorHint = errorHint,
      )
    } catch (_: Throwable) {
      formatDetailedError(
        httpCode = code,
        errorMessage = body,
        errorDetails = "Non-JSON response body",
        errorHint = "null",
      )
    }
  }

  private fun formatDetailedError(
    httpCode: Int?,
    errorMessage: String,
    errorDetails: String,
    errorHint: String,
  ): String =
    buildString {
      if (httpCode != null && httpCode > 0) {
        appendLine("HTTP $httpCode")
      }
      appendLine("supabaseUrl: $supabaseUrl")
      appendLine("error.message: $errorMessage")
      appendLine("error.details: $errorDetails")
      append("error.hint: $errorHint")
    }

  private fun baseRequestBuilder(url: String): Request.Builder =
    Request.Builder()
      .url(url)
      .addHeader("apikey", anonKey)
      .addHeader("Authorization", "Bearer $anonKey")
      .addHeader("Content-Type", "application/json")

  internal fun encodeQueueEntry(entry: QueueEntry, format: TimestampWireFormat): JSONObject =
    JSONObject().apply {
      put("id", entry.id)
      put("station_id", entry.station_id)
      put("queue_number", entry.queue_number)
      put("plate_number", entry.plate_number)
      put("vehicle_type", entry.vehicle_type)
      put("fuel_type", entry.fuel_type)
      if (entry.phone_number.isNullOrBlank()) {
        put("phone_number", JSONObject.NULL)
      } else {
        put("phone_number", entry.phone_number)
      }
      put("status", entry.status)
      putTimestamp("created_at", entry.created_at, format)
      putTimestamp("updated_at", entry.updated_at, format)
    }

  internal fun parseQueueEntry(obj: JSONObject): QueueEntry {
    val now = System.currentTimeMillis()
    return QueueEntry(
      id = obj.getString("id"),
      station_id = obj.getString("station_id"),
      queue_number = obj.optInt("queue_number", 0),
      plate_number = obj.optString("plate_number", ""),
      vehicle_type = obj.optString("vehicle_type", "Automobile"),
      fuel_type = obj.optString("fuel_type", "Benzene"),
      phone_number =
        if (obj.isNull("phone_number")) null
        else obj.optString("phone_number").takeIf { it.isNotBlank() },
      status = obj.optString("status", QueueStatus.WAITING.wireValue),
      created_at = parseTimestamp(obj, "created_at") ?: now,
      updated_at = parseTimestamp(obj, "updated_at") ?: now,
    )
  }

  private fun detectTimestampFormatFromJson(obj: JSONObject) {
    val raw = obj.opt("created_at") ?: obj.opt("updated_at") ?: return
    detectedTimestampFormat =
      if (raw is Number) TimestampWireFormat.EPOCH_MILLIS else TimestampWireFormat.ISO_8601
  }

  private fun JSONObject.putTimestamp(key: String, millis: Long, format: TimestampWireFormat) {
    when (format) {
      TimestampWireFormat.EPOCH_MILLIS -> put(key, millis)
      TimestampWireFormat.ISO_8601 -> put(key, formatIsoUtc(millis))
    }
  }

  private fun parseTimestamp(obj: JSONObject, key: String): Long? {
    if (!obj.has(key) || obj.isNull(key)) return null
    val raw = obj.opt(key) ?: return null
    if (raw is Number) {
      val v = raw.toLong()
      return if (v < 10_000_000_000L) v * 1000L else v
    }
    val str = raw.toString().trim()
    if (str.isEmpty()) return null
    str.toLongOrNull()?.let { v ->
      return if (v < 10_000_000_000L) v * 1000L else v
    }
    return parseIsoTimestamp(str)
  }

  private fun formatIsoUtc(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
  }

  private fun parseIsoTimestamp(raw: String): Long? {
    val normalized =
      raw.trim()
        .replace(" ", "T")
        .replace(Regex("\\.(\\d{3})\\d+"), ".$1")
        .let { s -> if (s.endsWith("Z")) s.dropLast(1) + "+00:00" else s }

    val patterns =
      listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
      )
    for (pattern in patterns) {
      try {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val parsed = sdf.parse(normalized)
        if (parsed != null) return parsed.time
      } catch (_: Throwable) {
      }
    }
    return null
  }

  private class SupabaseHttpException(
    val code: Int,
    override val message: String,
    cause: Throwable? = null,
  ) : RuntimeException(message, cause)
}
