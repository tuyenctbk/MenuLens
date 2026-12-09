package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "MenuSpeechController"

data class SpeechUiState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingId: String? = null,
    val isVolumeLow: Boolean = false,
    val statusNotice: String? = null
)

class MenuSpeechController(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var tts: TextToSpeech? = null
    @Volatile
    private var activeUtteranceId: String? = null

    private val _state = MutableStateFlow(SpeechUiState())
    val state: StateFlow<SpeechUiState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            _state.update { it.copy(isSpeaking = true) }
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _state.update { it.copy(isSpeaking = false, speakingId = null) }
                        }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _state.update { it.copy(isSpeaking = false, speakingId = null) }
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _state.update { it.copy(isSpeaking = false, speakingId = null) }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == null || utteranceId == activeUtteranceId) {
                            activeUtteranceId = null
                            _state.update { it.copy(isSpeaking = false, speakingId = null) }
                        }
                    }
                })
                _state.update { it.copy(isReady = true) }
            } else {
                Log.w(TAG, "TextToSpeech engine unavailable (status=$status)")
                _state.update {
                    it.copy(
                        isReady = false,
                        statusNotice = "Device voice synthesis unavailable — use the visual Waiter Card."
                    )
                }
            }
        }
    }

    fun checkMediaVolumeLow(): Boolean {
        val manager = audioManager ?: return false
        val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val isLow = current == 0 || (current.toFloat() / max.toFloat()) < 0.2f
        _state.update { it.copy(isVolumeLow = isLow) }
        return isLow
    }

    fun speak(text: String, languageCode: String, itemId: String) {
        val engine = tts
        val volumeLow = checkMediaVolumeLow()
        if (engine == null || !_state.value.isReady) {
            _state.update {
                it.copy(
                    isVolumeLow = volumeLow,
                    statusNotice = "Speech engine initializing — hold Waiter Card toward your server."
                )
            }
            return
        }

        val targetLocale = Locale.forLanguageTag(languageCode)
        val langResult = engine.setLanguage(targetLocale)
        val notice = if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
            "Local voice pack for $languageCode isn't installed on this device; speaking with default voice. Show the Waiter Card for exact script."
        } else {
            null
        }

        engine.setSpeechRate(0.92f)
        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId = utteranceId
        _state.update {
            it.copy(
                isSpeaking = true,
                speakingId = itemId,
                isVolumeLow = volumeLow,
                statusNotice = notice
            )
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        activeUtteranceId = null
        tts?.stop()
        _state.update { it.copy(isSpeaking = false, speakingId = null) }
    }

    fun shutdown() {
        activeUtteranceId = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
