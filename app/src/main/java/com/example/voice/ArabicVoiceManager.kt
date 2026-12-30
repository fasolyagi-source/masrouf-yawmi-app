package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VoiceState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialText: String = "",
    val finalText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null
)

class ArabicVoiceManager(
    context: Context,
    private val onResultRecognized: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        VoiceState(isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.update { it.copy(isListening = true, errorMessage = null) }
        }

        override fun onBeginningOfSpeech() {
            _state.update { it.copy(isListening = true, errorMessage = null) }
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.update { it.copy(rmsDb = normalized) }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.update { it.copy(isListening = false, rmsDb = 0f) }
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت، حاول مرة أخرى"
                SpeechRecognizer.ERROR_NO_MATCH -> "لم نتمكن من فهم الكلام، اضغط للتحدث مجدداً"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انتهى وقت الاستماع، اضغط للتحدث"
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "التعرف الصوتي يحتاج اتصالاً بالشبكة أو حزمة اللغة العربية المحلية"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى منح إذن المايكروفون"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "الخدمة مشغولة حالياً، حاول بعد لحظة"
                SpeechRecognizer.ERROR_CLIENT -> null
                else -> "حدث خطأ أثناء التعرف الصوتي"
            }
            _state.update {
                it.copy(
                    isListening = false,
                    rmsDb = 0f,
                    errorMessage = message
                )
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            _state.update {
                it.copy(
                    isListening = false,
                    rmsDb = 0f,
                    partialText = best,
                    finalText = best,
                    errorMessage = null
                )
            }
            if (best.isNotEmpty()) {
                onResultRecognized(best)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _state.update { it.copy(partialText = partial) }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun startListening() {
        val available = SpeechRecognizer.isRecognitionAvailable(appContext)
        if (!available) {
            _state.update {
                it.copy(
                    isAvailable = false,
                    isListening = false,
                    errorMessage = null
                )
            }
            return
        }

        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(listener)
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        _state.update {
            it.copy(
                isAvailable = true,
                isListening = true,
                partialText = "",
                finalText = "",
                errorMessage = null,
                rmsDb = 0f
            )
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isListening = false,
                    isAvailable = false,
                    errorMessage = "تعذر تشغيل المايكروفون على هذا الجهاز"
                )
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _state.update { it.copy(isListening = false, rmsDb = 0f) }
    }

    fun reset() {
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
        _state.update {
            VoiceState(isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
        }
    }

    fun destroy() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }
}
