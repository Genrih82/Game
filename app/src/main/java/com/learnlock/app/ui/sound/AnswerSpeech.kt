package com.learnlock.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech

/** Системная озвучка ответа. Не загружает голоса и не ставит устаревшие фразы в очередь. */
class AnswerSpeech(context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var closed = false
    private var sequence = 0L
    private val engine = TextToSpeech(context.applicationContext) { status ->
        // Даже при синхронной ошибке конструктора поле engine к этому моменту уже создано.
        main.post { configure(status) }
    }

    private fun configure(status: Int) {
        if (closed || status != TextToSpeech.SUCCESS) return
        try {
            // Используем только уже установленный русский голос, не требующий сетевого синтеза.
            val voice = engine.voices.orEmpty()
                .filter {
                    it.locale.language == "ru" && !it.isNetworkConnectionRequired &&
                        it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
                }
                .maxByOrNull { it.quality } ?: return
            if (engine.setLanguage(voice.locale) < TextToSpeech.LANG_AVAILABLE) return
            if (engine.setVoice(voice) != TextToSpeech.SUCCESS) return
            engine.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            engine.setSpeechRate(1f)
            engine.setPitch(1.08f)
            ready = true
        } catch (_: RuntimeException) {
            ready = false
        }
    }

    /** false позволяет оставить обычный звуковой сигнал, если русского голоса нет. */
    fun speak(text: String): Boolean {
        if (!ready || closed || text.isBlank()) return false
        return try {
            // Следующая реакция заменяет предыдущую: ребёнок не слышит очередь старых ответов.
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "answer-${++sequence}") == TextToSpeech.SUCCESS
        } catch (_: RuntimeException) {
            false
        }
    }

    fun stop() {
        if (!closed) runCatching { engine.stop() }
    }

    fun release() {
        if (closed) return
        closed = true
        ready = false
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
    }
}
