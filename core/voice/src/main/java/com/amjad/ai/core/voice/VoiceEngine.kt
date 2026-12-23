package com.amjad.ai.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.Manifest
import android.speech.tts.TextToSpeech
import com.amjad.ai.core.common.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialText: String = "",
    val finalText: String = "",
    val error: String? = null
)

sealed interface VoiceIntent {
    data class OpenApp(val packageName: String, val appLabel: String) : VoiceIntent
    data object AnalyzeScreen : VoiceIntent
    data object StopTask : VoiceIntent
    data class CreativeBrief(val raw: String) : VoiceIntent
    data class GeneralPrompt(val raw: String) : VoiceIntent
}

object VoiceCommandParser {
    fun parse(text: String): VoiceIntent {
        val lower = text.trim().lowercase()
        return when {
            lower.contains("stop") || lower.contains("توقف") || lower.contains("أوقف") -> VoiceIntent.StopTask
            lower.contains("alight motion") || lower.contains("ألايت موشن") || lower.contains("الايت موشن") -> {
                if (lower.contains("open") || lower.contains("افتح")) {
                    VoiceIntent.OpenApp("com.alightcreative.motion", "Alight Motion")
                } else {
                    VoiceIntent.CreativeBrief(text)
                }
            }
            lower.contains("analyze this screen") || lower.contains("analyze screen") ||
                lower.contains("حلل الشاشة") || lower.contains("تحليل الشاشة") -> VoiceIntent.AnalyzeScreen
            lower.contains("intro") || lower.contains("animation") || lower.contains("مقدمة") ||
                lower.contains("مونتاج") || lower.contains("انتقال") -> VoiceIntent.CreativeBrief(text)
            else -> VoiceIntent.GeneralPrompt(text)
        }
    }
}

@Singleton
class VoiceEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    fun initTts(language: AppLanguage) {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                setTtsLanguage(language)
            }
        }
    }

    fun setTtsLanguage(language: AppLanguage) {
        val locale = if (language == AppLanguage.ARABIC) Locale("ar", "IQ") else Locale.US
        tts?.language = locale
    }

    fun speak(text: String, language: AppLanguage) {
        if (text.isBlank()) return
        if (tts == null) initTts(language)
        if (!ttsReady) return
        setTtsLanguage(language)
        _state.value = _state.value.copy(isSpeaking = true)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "amjad_utterance")
    }

    fun stopSpeaking() {
        tts?.stop()
        _state.value = _state.value.copy(isSpeaking = false)
    }

    fun startListening(language: AppLanguage) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = _state.value.copy(
                isListening = false,
                error = "Microphone permission is required. Enable it in Android app permissions."
            )
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(error = "Speech recognition unavailable on this device.")
            return
        }
        stopListening()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(isListening = true, error = null)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }
                override fun onError(error: Int) {
                    _state.value = _state.value.copy(isListening = false, error = "Speech error code: $error")
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    _state.value = _state.value.copy(isListening = false, finalText = text, partialText = text)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    _state.value = _state.value.copy(partialText = text)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == AppLanguage.ARABIC) "ar-IQ" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
        _state.value = _state.value.copy(isListening = false)
    }

    fun releaseAll() {
        stopListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }
}
