package com.learnlock.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper

/** Встроенные фразы самостоятельного мужского голоса, без изменения женского синтеза. */
internal class MaleAnswerVoice(private val context: Context, private val onError: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val sounds = mutableMapOf<Int, Int>()
    private val ready = mutableSetOf<Int>()
    private var pending: Int? = null
    private var stream = 0
    private var released = false
    private val pool = SoundPool.Builder().setMaxStreams(1)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).build()

    init {
        pool.setOnLoadCompleteListener { _, id, result ->
            main.post {
                if (!released) {
                    if (result == 0) ready += id else sounds.entries.removeAll { it.value == id }
                    if (pending == id) {
                        pending = null
                        if (result == 0) play(id) else onError()
                    }
                }
            }
        }
    }

    fun speak(text: String): Boolean {
        if (released) return false
        val resource = MaleVoiceAssets.phrases[text] ?: return false
        stop()
        val sound = sounds.getOrPut(resource) { pool.load(context, resource, 1) }
        if (sound == 0) return false
        return if (sound in ready) play(sound) else { pending = sound; true }
    }

    private fun play(sound: Int): Boolean {
        // Немного ниже и размереннее; одинаково в заданиях и при проверке голоса.
        stream = pool.play(sound, 1f, 1f, 1, 0, 0.92f)
        if (stream == 0) onError()
        return stream != 0
    }

    fun stop() {
        pending = null
        if (!released && stream != 0) pool.stop(stream)
        stream = 0
    }

    fun release() {
        if (released) return
        stop()
        released = true
        pool.release()
    }
}
