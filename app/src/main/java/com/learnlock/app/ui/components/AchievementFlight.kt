package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sign

/** Дуга следует направлению цели: награда питомца с первого кадра летит вниз. */
internal fun achievementFlightTranslation(start: Offset, target: Offset, progress: Float, arcLimit: Float): Offset {
    val p = progress.coerceIn(0f, 1f)
    val delta = target - start
    val arc = sign(delta.y) * minOf(abs(delta.y) * .2f, arcLimit.coerceAtLeast(0f))
    return Offset(delta.x * p, delta.y * p + sin(p * PI.toFloat()) * arc)
}
