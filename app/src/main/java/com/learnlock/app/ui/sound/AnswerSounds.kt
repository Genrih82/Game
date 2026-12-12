package com.learnlock.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.learnlock.app.R

/** Короткие мелодии ответов. Используют громкость мультимедиа и не меняют настройки телефона. */
class AnswerSounds(context: Context) {
    private val ready = mutableSetOf<Int>()
    private var pending: Int? = null
    private var released = false
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()

    init {
        pool.setOnLoadCompleteListener { _, soundId, status ->
            if (!released && status == 0) {
                ready.add(soundId)
                if (pending == soundId) {
                    pending = null
                    pool.play(soundId, 1f, 1f, 1, 0, 1f)
                }
            }
        }
    }

    private val correct = pool.load(context, R.raw.answer_correct, 1)
    private val incorrect = pool.load(context, R.raw.answer_incorrect, 1)
    private val fanfare = pool.load(context, R.raw.achievement_fanfare, 1)

    fun stop() {
        pending = null
        if (!released) pool.autoPause()
    }

    fun playAchievement() {
        if (released) return
        stop()
        playSound(fanfare)
    }

    fun play(success: Boolean) {
        if (released) return
        val sound = if (success) correct else incorrect
        playSound(sound)
    }

    private fun playSound(sound: Int) {
        if (sound in ready) pool.play(sound, 1f, 1f, 1, 0, 1f)
        else pending = sound
    }

    fun release() {
        released = true
        pending = null
        pool.release()
    }
}
