package com.csvocab.app.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import java.util.Locale

/**
 * 离线英语发音引擎（基于系统原生 Android TextToSpeech）
 * 支持单击单词朗读、点击整句解说跟读，无需网络或第三方 Key。
 */
class WordTtsEngine(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile
    private var ready: Boolean = false
    private var pendingText: String? = null
    private var pendingRate: Float = 0.95f

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val langRes = engine.setLanguage(Locale.US)
                ready = langRes != TextToSpeech.LANG_MISSING_DATA &&
                    langRes != TextToSpeech.LANG_NOT_SUPPORTED
                if (ready) {
                    pendingText?.let { queued ->
                        pendingText = null
                        speak(queued, pendingRate)
                    }
                }
            }
        }
    }

    fun speak(text: String, speechRate: Float = 0.95f) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        if (!ready) {
            pendingText = cleaned
            pendingRate = speechRate
            return
        }
        tts?.apply {
            setSpeechRate(speechRate.coerceIn(0.6f, 1.4f))
            speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "cs_vocab_${cleaned.hashCode()}")
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

@Composable
fun rememberWordTts(): (String) -> Unit {
    if (LocalInspectionMode.current) return remember { { _ -> } }
    val context = LocalContext.current
    val engine = remember(context) { WordTtsEngine(context) }
    DisposableEffect(engine) {
        onDispose { engine.release() }
    }
    return remember(engine) { { text -> engine.speak(text) } }
}
