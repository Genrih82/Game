package com.learnlock.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing

/** Небольшой подъём целой лапки, три взмаха и плавный возврат. Без разрезания рисунка. */
internal fun pawWaveAngle(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val raise = FastOutSlowInEasing.transform((p / .22f).coerceIn(0f, 1f))
    val lower = FastOutSlowInEasing.transform(((p - .82f) / .18f).coerceIn(0f, 1f))
    val waving = ((p - .22f) / .6f).coerceIn(0f, 1f)
    return (-32f * raise + greetingWaveOscillation(waving) * .65f) * (1f - lower)
}
