package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

class AudioAnnouncer(context: Context) {

  private var ttsReady = false
  private val tts: TextToSpeech? =
    try {
      TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          ttsReady = true
        }
      }
    } catch (_: Throwable) {
      null
    }

  private val toneGenerator: ToneGenerator? =
    try {
      ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
    } catch (_: Throwable) {
      null
    }

  fun announceVehicleCalled(queueNumber: Int, plateNumber: String, enabled: Boolean) {
    if (!enabled) return
    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
    } catch (_: Throwable) {
      // Audio device unavailable in headless environments
    }

    if (ttsReady && tts != null) {
      try {
        tts.language = Locale.US
        val spacedPlate = plateNumber.replace("-", " ").toCharArray().joinToString(" ")
        val phrase = "Queue number $queueNumber, plate $spacedPlate, please proceed to pump."
        tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "call_$queueNumber")
      } catch (_: Throwable) {
        // Ignore TTS failure gracefully
      }
    }
  }

  fun shutdown() {
    try {
      tts?.stop()
      tts?.shutdown()
    } catch (_: Throwable) {
    }
    try {
      toneGenerator?.release()
    } catch (_: Throwable) {
    }
  }
}
