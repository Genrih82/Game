package com.learnlock.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.answerVoiceDataStore by preferencesDataStore("answer_voice")

/** Женский системный голос и самостоятельная встроенная мужская озвучка. */
enum class AnswerVoiceStyle(val label: String) {
    FEMALE("Женский"), MALE("Мужской")
}

/** Настройка синтеза применяется сразу, независимо от сохранения профиля и PIN. */
class AnswerVoiceSettings(context: Context) {
    private val store = context.applicationContext.answerVoiceDataStore
    private val styleKey = stringPreferencesKey("style")
    val style = store.data.map { prefs ->
        AnswerVoiceStyle.entries.firstOrNull { it.name == prefs[styleKey] } ?: AnswerVoiceStyle.FEMALE
    }

    suspend fun setStyle(value: AnswerVoiceStyle) {
        store.edit { it[styleKey] = value.name }
    }
}
