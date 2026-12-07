package com.learnlock.app.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.learnlock.app.R

/** Отклик только на касание; настройки звука и вибрации независимы. */
@Composable
fun rememberPetInteraction(soundsEnabled: Boolean, vibrationEnabled: Boolean): (String) -> Unit {
    val context = LocalContext.current.applicationContext
    val vibrate = rememberPetVibration()
    val sounds = remember(context) { PetSounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    LaunchedEffect(soundsEnabled) { if (!soundsEnabled) sounds.stop() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, sounds) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) sounds.stop()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return { petId ->
        if (soundsEnabled) sounds.play(petId)
        if (vibrationEnabled) vibrate()
    }
}

/** Короткие голоса питомцев: записи животных и сохранённый голос кошки. Быстрые повторные касания не накладывают звуки. */
private class PetSounds(context: Context) {
    private val ready = mutableSetOf<Int>()
    private var pending: Int? = null
    private var released = false
    private var stream = 0
    private var lastPlayedAt = -1000L
    private val pool = SoundPool.Builder().setMaxStreams(1)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()

    init {
        pool.setOnLoadCompleteListener { _, sound, status ->
            if (!released && status == 0) {
                ready.add(sound)
                if (pending == sound) { pending = null; start(sound) }
            }
        }
    }
    private val voices = mapOf(
        "cat" to R.raw.pet_cat, "dog" to R.raw.pet_dog, "mouse" to R.raw.pet_mouse,
        "capybara" to R.raw.pet_capybara, "rabbit" to R.raw.pet_rabbit,
        "fox" to R.raw.pet_fox, "panda" to R.raw.pet_panda
    ).mapValues { (_, resource) -> pool.load(context, resource, 1) }

    fun play(petId: String) {
        if (released) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlayedAt < 250) return
        val sound = voices[petId] ?: return
        lastPlayedAt = now
        if (sound in ready) start(sound) else pending = sound
    }

    private fun start(sound: Int) {
        if (stream != 0) pool.stop(stream)
        stream = pool.play(sound, 1f, 1f, 1, 0, 1f)
    }

    fun stop() {
        pending = null
        if (!released && stream != 0) pool.stop(stream)
        stream = 0
    }

    fun release() {
        released = true
        pending = null
        pool.release()
    }
}
