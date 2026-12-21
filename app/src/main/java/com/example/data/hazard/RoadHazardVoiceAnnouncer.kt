package com.example.data.hazard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class RoadHazardVoiceAnnouncer(
    context: Context,
    private val onDuckInternalAudio: (durationMs: Long) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager: AudioManager? by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val isReady = AtomicBoolean(false)
    private val isReleased = AtomicBoolean(false)

    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var activeFocusRequest: AudioFocusRequest? = null
    @Volatile
    private var pendingPhrase: String? = null

    private fun ensureInitialized() {
        if (tts != null || isReleased.get()) return
        try {
            tts = TextToSpeech(appContext) { status ->
                if (isReleased.get()) {
                    release()
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val arResult = engine.setLanguage(Locale.forLanguageTag("ar-SA"))
                    if (arResult == TextToSpeech.LANG_MISSING_DATA || arResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.forLanguageTag("ar"))
                    }
                    engine.setSpeechRate(1.04f)
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) = abandonTransientDuckFocus()
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = abandonTransientDuckFocus()
                        override fun onError(utteranceId: String?, errorCode: Int) = abandonTransientDuckFocus()
                    })
                    isReady.set(true)
                    val queued = pendingPhrase
                    pendingPhrase = null
                    if (!queued.isNullOrBlank()) {
                        speakInternal(queued)
                    }
                }
            }
        } catch (_: Exception) {
            isReady.set(false)
        }
    }

    fun announceHazard(
        alert: ActiveRoadHazardAlert,
        voiceEnabled: Boolean
    ) {
        if (isReleased.get()) return
        onDuckInternalAudio(if (voiceEnabled) 3_800L else 1_600L)
        playShortAlertChime(isCritical = alert.isCriticalUrgent)

        if (!voiceEnabled) return

        val phrase = buildArabicAnnouncement(alert)
        if (!isReady.get()) {
            pendingPhrase = phrase
            ensureInitialized()
            return
        }
        speakInternal(phrase)
    }

    private fun speakInternal(phrase: String) {
        val engine = tts ?: return
        if (isReleased.get() || !isReady.get()) return
        requestTransientDuckFocus()
        try {
            engine.speak(
                phrase,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "road_hazard_${System.currentTimeMillis()}"
            )
        } catch (_: Exception) {
            abandonTransientDuckFocus()
        }
    }

    private fun playShortAlertChime(isCritical: Boolean) {
        var tg: ToneGenerator? = null
        try {
            tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 88)
            val tone = if (isCritical) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
            tg.startTone(tone, if (isCritical) 320 else 220)
        } catch (_: Exception) {
        } finally {
            // Release after brief beep without blocking caller
            val ref = tg
            if (ref != null) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try {
                        ref.release()
                    } catch (_: Exception) {
                    }
                }, 480L)
            }
        }
    }

    private fun requestTransientDuckFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                activeFocusRequest = req
                am.requestAudioFocus(req)
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonTransientDuckFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        abandonTransientDuckFocus()
        val engine = tts
        tts = null
        isReady.set(false)
        try {
            engine?.stop()
            engine?.shutdown()
        } catch (_: Exception) {
        }
    }

    companion object {
        fun buildArabicAnnouncement(alert: ActiveRoadHazardAlert): String {
            val roundedDist = ((alert.distanceMeters + 25) / 50) * 50
            val distPhrase = if (roundedDist >= 50) "بعد $roundedDist متر" else "قريب جداً"
            val h = alert.hazard
            return if (h.type == RoadHazardType.RADAR && h.radarSpeedLimitKmh != null) {
                "انتبه، ساهر $distPhrase، السرعة المحددة ${h.radarSpeedLimitKmh}"
            } else {
                "${h.type.voicePhraseAr} $distPhrase"
            }
        }
    }
}
