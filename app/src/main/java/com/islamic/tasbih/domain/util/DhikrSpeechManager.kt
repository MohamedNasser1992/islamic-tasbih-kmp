package com.islamic.tasbih.domain.util

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class DhikrSpeechError {
    ENGINE_UNAVAILABLE,
    ARABIC_VOICE_UNAVAILABLE
}

/**
 * Pure helper functions for dhikr text-to-speech locale detection & text preparation.
 * Kept separate from Android TextToSpeech for clean JVM unit testing.
 */
object DhikrSpeechHelper {

    fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun containsArabicScript(text: String): Boolean {
        for (ch in text) {
            val code = ch.code
            if (code in 0x0600..0x06FF ||
                code in 0x0750..0x077F ||
                code in 0x08A0..0x08FF ||
                code in 0xFB50..0xFDFF ||
                code in 0xFE70..0xFEFF
            ) {
                return true
            }
        }
        return false
    }

    fun resolveSpeechLocale(text: String, fallback: Locale = Locale("ar")): Locale {
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isEmpty()) return fallback
        if (containsArabicScript(cleaned)) return Locale("ar")
        if (cleaned.any { it in 'A'..'Z' || it in 'a'..'z' }) return Locale.ENGLISH
        return fallback
    }
}

/**
 * Accessible Text-to-Speech controller for reading Adhkar aloud on tap.
 *
 * - Uses Android's built-in TextToSpeech (zero paid dependencies, works offline when voices are installed).
 * - Automatically chooses Arabic voice for Arabic Adhkar and English for English custom entries.
 * - Uses USAGE_ASSISTANCE_ACCESSIBILITY + CONTENT_TYPE_SPEECH for clear playback with TalkBack.
 */
@Singleton
class DhikrSpeechManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val lock = Any()
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isInitializing = false
    private var pendingRequest: Pair<Long, String>? = null

    private val _speakingDhikrId = MutableStateFlow<Long?>(null)
    val speakingDhikrId: StateFlow<Long?> = _speakingDhikrId.asStateFlow()

    private val _errorEvents = MutableSharedFlow<DhikrSpeechError>(extraBufferCapacity = 4)
    val errorEvents: SharedFlow<DhikrSpeechError> = _errorEvents.asSharedFlow()

    fun toggleSpeak(dhikrId: Long, text: String) {
        if (_speakingDhikrId.value == dhikrId) {
            stop()
        } else {
            speak(dhikrId, text)
        }
    }

    fun speak(dhikrId: Long, text: String) {
        val cleaned = DhikrSpeechHelper.sanitizeForSpeech(text)
        if (cleaned.isEmpty()) return

        synchronized(lock) {
            if (isInitialized && tts != null) {
                speakInternal(tts!!, dhikrId, cleaned)
                return
            }
            pendingRequest = dhikrId to cleaned
            if (!isInitializing) {
                isInitializing = true
                initEngineLocked()
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            pendingRequest = null
            runCatching { tts?.stop() }
            _speakingDhikrId.value = null
        }
    }

    private fun initEngineLocked() {
        runCatching {
            val engine = TextToSpeech(context.applicationContext) { status ->
                synchronized(lock) {
                    isInitializing = false
                    if (status == TextToSpeech.SUCCESS) {
                        isInitialized = true
                        tts?.let { configureEngine(it) }
                        val pending = pendingRequest
                        pendingRequest = null
                        if (pending != null && tts != null) {
                            speakInternal(tts!!, pending.first, pending.second)
                        }
                    } else {
                        isInitialized = false
                        pendingRequest = null
                        _speakingDhikrId.value = null
                        _errorEvents.tryEmit(DhikrSpeechError.ENGINE_UNAVAILABLE)
                    }
                }
            }
            tts = engine
        }.onFailure {
            isInitializing = false
            isInitialized = false
            pendingRequest = null
            _speakingDhikrId.value = null
            _errorEvents.tryEmit(DhikrSpeechError.ENGINE_UNAVAILABLE)
        }
    }

    private fun configureEngine(engine: TextToSpeech) {
        runCatching {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            engine.setSpeechRate(0.92f)
            engine.setPitch(1.0f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val id = utteranceId?.toLongOrNull()
                    if (id != null) {
                        _speakingDhikrId.value = id
                    }
                }

                override fun onDone(utteranceId: String?) {
                    val id = utteranceId?.toLongOrNull()
                    if (id == null || _speakingDhikrId.value == id) {
                        _speakingDhikrId.value = null
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    val id = utteranceId?.toLongOrNull()
                    if (id == null || _speakingDhikrId.value == id) {
                        _speakingDhikrId.value = null
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    val id = utteranceId?.toLongOrNull()
                    if (id == null || _speakingDhikrId.value == id) {
                        _speakingDhikrId.value = null
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    val id = utteranceId?.toLongOrNull()
                    if (!interrupted && (id == null || _speakingDhikrId.value == id)) {
                        _speakingDhikrId.value = null
                    }
                }
            })
        }
    }

    private fun speakInternal(engine: TextToSpeech, dhikrId: Long, text: String) {
        val targetLocale = DhikrSpeechHelper.resolveSpeechLocale(text)
        val langSupported = applyBestLocale(engine, targetLocale)
        if (!langSupported && targetLocale.language == "ar") {
            _errorEvents.tryEmit(DhikrSpeechError.ARABIC_VOICE_UNAVAILABLE)
        }
        _speakingDhikrId.value = dhikrId
        val utteranceId = dhikrId.toString()
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (result == TextToSpeech.ERROR) {
            _speakingDhikrId.value = null
            _errorEvents.tryEmit(DhikrSpeechError.ENGINE_UNAVAILABLE)
        }
    }

    private fun applyBestLocale(engine: TextToSpeech, target: Locale): Boolean {
        val candidates = if (target.language == "ar") {
            listOf(Locale("ar"), Locale("ar", "SA"), Locale("ar", "EG"))
        } else {
            listOf(target, Locale.US, Locale.ENGLISH)
        }
        for (candidate in candidates) {
            val status = runCatching { engine.setLanguage(candidate) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (status != TextToSpeech.LANG_MISSING_DATA &&
                status != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return true
            }
        }
        return false
    }
}
