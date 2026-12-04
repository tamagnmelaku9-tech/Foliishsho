package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class AudioAnnouncer(context: Context) {

  private val appContext = context.applicationContext
  private var ttsReady = false
  private val tts: TextToSpeech? =
    try {
      TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          ttsReady = true
        }
      }
    } catch (_: Throwable) {
      null
    }

  private val toneGenerator: ToneGenerator? =
    try {
      ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
    } catch (_: Throwable) {
      null
    }

  fun alertDriverTurnArrived(queueNumber: Int, plateNumber: String, soundEnabled: Boolean) {
    vibrateTurnAlert()
    if (!soundEnabled) return

    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
    } catch (_: Throwable) {
      // Audio device unavailable in headless environments
    }

    if (ttsReady && tts != null) {
      try {
        tts.language = Locale.US
        val spacedPlate = plateNumber.replace("-", " ").toCharArray().joinToString(" ")
        val phrase =
          "Your turn has arrived! Queue number $queueNumber, plate $spacedPlate, please proceed to the fuel pump."
        tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "driver_called_$queueNumber")
      } catch (_: Throwable) {
        // Ignore TTS failure gracefully
      }
    }
  }

  @Suppress("DEPRECATION")
  private fun vibrateTurnAlert() {
    try {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val manager =
            appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          manager?.defaultVibrator
        } else {
          appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

      if (vibrator?.hasVibrator() == true) {
        val pattern = longArrayOf(0L, 350L, 140L, 350L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
          vibrator.vibrate(pattern, -1)
        }
      }
    } catch (_: Throwable) {
      // Vibrator unavailable on emulator/headless environment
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
