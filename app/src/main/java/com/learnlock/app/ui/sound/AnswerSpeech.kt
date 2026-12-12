package com.learnlock.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.learnlock.app.data.AnswerVoiceStyle

enum class AnswerVoiceStatus { LOADING, READY, MISSING_RUSSIAN, UNAVAILABLE, PLAYBACK_ERROR }

/** Системная озвучка ответа: предпочитает установленный голос, сохраняет выбор движка телефона. */
class AnswerSpeech(context: Context) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var closed = false
    private var sequence = 0L
    private var initialized = false
    private var activeStyle = AnswerVoiceStyle.FEMALE
    private var systemStatus = AnswerVoiceStatus.LOADING
    private var maleVoice: MaleAnswerVoice? = null
    private val mutableStatus = MutableStateFlow(AnswerVoiceStatus.LOADING)
    val status = mutableStatus.asStateFlow()
    private val engine = TextToSpeech(context.applicationContext) { status ->
        // Даже при синхронной ошибке конструктора поле engine к этому моменту уже создано.
        main.post { configure(status) }
    }

    private fun publishSystemStatus(value: AnswerVoiceStatus) {
        systemStatus = value
        if (activeStyle == AnswerVoiceStyle.FEMALE) mutableStatus.value = value
    }

    fun selectStyle(style: AnswerVoiceStyle) {
        if (closed) return
        activeStyle = style
        mutableStatus.value = if (style == AnswerVoiceStyle.MALE) AnswerVoiceStatus.READY else systemStatus
    }

    private fun configure(status: Int) {
        if (closed) return
        initialized = status == TextToSpeech.SUCCESS
        if (!initialized) {
            publishSystemStatus(AnswerVoiceStatus.UNAVAILABLE)
            return
        }
        try {
            // setLanguage выбирает русский голос самого движка (в том числе Samsung).
            // Пустой/неполный getVoices не означает, что движок не умеет говорить по-русски.
            val russian = Locale("ru", "RU")
            if (engine.setLanguage(russian) < TextToSpeech.LANG_AVAILABLE) {
                ready = false
                publishSystemStatus(AnswerVoiceStatus.MISSING_RUSSIAN)
                return
            }
            val defaultVoice = runCatching { engine.voice }.getOrNull()
            val candidates = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
                .filter {
                    it.locale.language == "ru" && !it.isNetworkConnectionRequired &&
                        it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
                }
            // При равном качестве сохраняем штатный голос движка, вместо случайного
            // варианта из Set. Нативный тембр не повышаем: это может подчёркивать хрип.
            val voice = candidates.sortedWith(
                compareByDescending<android.speech.tts.Voice> { it.quality }
                    .thenByDescending { it.name == defaultVoice?.name }
                    .thenBy { it.latency }
                    .thenBy { it.name }
            ).firstOrNull()
            // Список голосов — лишь улучшение выбора. При отказе setVoice возвращаем
            // рабочий системный вариант вместо молчаливого отключения всей озвучки.
            if (voice != null && runCatching { engine.setVoice(voice) }.getOrDefault(TextToSpeech.ERROR) != TextToSpeech.SUCCESS) {
                if (engine.setLanguage(russian) < TextToSpeech.LANG_AVAILABLE) {
                    ready = false
                    publishSystemStatus(AnswerVoiceStatus.MISSING_RUSSIAN)
                    return
                }
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = Unit
                @Deprecated("Required by Android TTS")
                override fun onError(utteranceId: String?) {
                    main.post {
                        if (!closed && utteranceId == "answer-$sequence") {
                            publishSystemStatus(AnswerVoiceStatus.PLAYBACK_ERROR)
                        }
                    }
                }
            })
            engine.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            engine.setSpeechRate(1f)
            engine.setPitch(1f)
            ready = true
            publishSystemStatus(AnswerVoiceStatus.READY)
        } catch (_: RuntimeException) {
            ready = false
            publishSystemStatus(AnswerVoiceStatus.UNAVAILABLE)
        }
    }

    /** false позволяет оставить обычный звуковой сигнал, если русского голоса нет. */
    fun speak(text: String, style: AnswerVoiceStyle = AnswerVoiceStyle.FEMALE): Boolean {
        if (closed || text.isBlank()) return false
        selectStyle(style)
        if (style == AnswerVoiceStyle.MALE) {
            stop()
            return try {
                val voice = maleVoice ?: MaleAnswerVoice(appContext) {
                    if (!closed && activeStyle == AnswerVoiceStyle.MALE) mutableStatus.value = AnswerVoiceStatus.PLAYBACK_ERROR
                }.also { maleVoice = it }
                val accepted = voice.speak(text)
                mutableStatus.value = if (accepted) AnswerVoiceStatus.READY else AnswerVoiceStatus.PLAYBACK_ERROR
                accepted
            } catch (_: RuntimeException) {
                mutableStatus.value = AnswerVoiceStatus.PLAYBACK_ERROR
                false
            }
        }
        maleVoice?.stop()
        // Повторная проверка после установки русского пакета в системных настройках.
        if (!ready && initialized && !closed) configure(TextToSpeech.SUCCESS)
        if (!ready || closed || text.isBlank()) return false
        return try {
            // Исходный тембр без искусственного повышения тона. Мужской использует собственные записи.
            if (engine.setPitch(1f) != TextToSpeech.SUCCESS) {
                publishSystemStatus(AnswerVoiceStatus.PLAYBACK_ERROR)
                return false
            }
            // Следующая реакция заменяет предыдущую: ребёнок не слышит очередь старых ответов.
            val accepted = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "answer-${++sequence}") == TextToSpeech.SUCCESS
            publishSystemStatus(if (accepted) AnswerVoiceStatus.READY else AnswerVoiceStatus.PLAYBACK_ERROR)
            accepted
        } catch (_: RuntimeException) {
            publishSystemStatus(AnswerVoiceStatus.PLAYBACK_ERROR)
            false
        }
    }

    fun stop() {
        sequence++
        maleVoice?.stop()
        if (!closed) runCatching { engine.stop() }
    }

    fun release() {
        if (closed) return
        closed = true
        ready = false
        maleVoice?.release()
        maleVoice = null
        runCatching { engine.stop() }
        runCatching { engine.shutdown() }
    }
}
