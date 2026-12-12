package com.learnlock.app.ui.sound

import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.data.AnswerVoiceSettings
import com.learnlock.app.data.AnswerVoiceStyle
import com.learnlock.app.ui.feedback.AnswerPhrases
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Проверка использует тот же синтезатор, что и ответы; после выхода голос освобождается. */
@Composable
fun VoiceSettingsControls(enabled: Boolean) {
    if (!enabled) return
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val voiceSettings = remember(context) { AnswerVoiceSettings(context) }
    val style by voiceSettings.style.collectAsState(initial = AnswerVoiceStyle.FEMALE)
    val scope = rememberCoroutineScope()
    var savingStyle by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf(false) }
    var speech by remember { mutableStateOf<AnswerSpeech?>(null) }
    var openError by remember { mutableStateOf(false) }
    val loading = remember { MutableStateFlow(AnswerVoiceStatus.LOADING) }
    val status by (speech?.status ?: loading).collectAsState()
    LaunchedEffect(speech, style) { speech?.selectStyle(style) }
    DisposableEffect(context, owner) {
        fun update() {
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                if (speech == null) speech = AnswerSpeech(context)
            } else {
                speech?.release()
                speech = null
            }
        }
        val observer = LifecycleEventObserver { _, _ -> update() }
        owner.lifecycle.addObserver(observer)
        update()
        onDispose {
            owner.lifecycle.removeObserver(observer)
            speech?.release()
            speech = null
        }
    }
    Text("Голос озвучки", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnswerVoiceStyle.entries.forEach { option ->
            val chosen = option == style
            val modifier = Modifier.weight(1f).semantics { selected = chosen }
            val choose: () -> Unit = {
                speech?.stop()
                savingStyle = true
                scope.launch {
                    try {
                        voiceSettings.setStyle(option)
                        saveError = false
                    } catch (_: java.io.IOException) {
                        saveError = true
                    } finally {
                        savingStyle = false
                    }
                }
            }
            if (chosen) LlPrimaryButton(option.label, choose, modifier, enabled = !savingStyle)
            else LlGhostButton(option.label, choose, modifier, enabled = !savingStyle)
        }
    }
    Text("Мужской голос встроен в приложение и работает без интернета. Женский использует синтезатор телефона. Выбор сохраняется сразу.",
        style = MaterialTheme.typography.bodySmall)
    if (saveError) Text("Не удалось сохранить голос. Попробуй ещё раз.", color = MaterialTheme.colorScheme.error)
    LlGhostButton("Проверить голос", {
        speech?.speak(AnswerPhrases.preview, style)
    }, enabled = !savingStyle && speech != null && (style == AnswerVoiceStyle.MALE || status != AnswerVoiceStatus.LOADING))
    val problem = status == AnswerVoiceStatus.PLAYBACK_ERROR || (style == AnswerVoiceStyle.FEMALE &&
        (status == AnswerVoiceStatus.MISSING_RUSSIAN || status == AnswerVoiceStatus.UNAVAILABLE))
    Text(
        if (style == AnswerVoiceStyle.MALE) {
            if (status == AnswerVoiceStatus.PLAYBACK_ERROR) "Не удалось воспроизвести встроенную озвучку. Попробуй ещё раз."
            else "Мужская озвучка использует громкость мультимедиа. Русский голос в настройках телефона для неё не нужен."
        } else when (status) {
            AnswerVoiceStatus.LOADING -> "Подключаем голос телефона…"
            AnswerVoiceStatus.READY -> "Голос использует громкость мультимедиа. Если тишина, проверь русский язык в синтезе речи телефона."
            AnswerVoiceStatus.MISSING_RUSSIAN -> "Русский голос недоступен. Установи русский язык в синтезе речи телефона."
            AnswerVoiceStatus.UNAVAILABLE -> "Синтезатор речи недоступен. Включи его и выбери русский язык в настройках телефона."
            AnswerVoiceStatus.PLAYBACK_ERROR -> "Не удалось произнести фразу. Проверь русский голос и его данные в настройках телефона."
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (problem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    )
    if (style == AnswerVoiceStyle.FEMALE) LlGhostButton("Настроить голос телефона", {
        // У разных производителей экран TTS имеет разный обработчик: есть безопасные запасные варианты.
        val intents = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent(Settings.ACTION_SETTINGS)
        )
        openError = intents.none { intent -> runCatching { context.startActivity(intent) }.isSuccess }
    })
    if (openError && style == AnswerVoiceStyle.FEMALE) Text("Открой настройки телефона и найди «Синтез речи».", color = MaterialTheme.colorScheme.error)
}
