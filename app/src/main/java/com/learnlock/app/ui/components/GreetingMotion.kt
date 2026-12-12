package com.learnlock.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.sin

internal object GreetingRig {
    // Эта точка лежит внутри непрозрачного меха, а не на внешнем краю тела.
    val shoulder = Offset(665f, 565f)
}

internal object GreetingTiming {
    const val durationMillis = 3200
    const val apex = .22f
    const val landed = .34f
    const val settled = .42f
    const val hello = .44f
}

internal data class GreetingPose(
    val entrance: Float, val offsetY: Float, val scaleX: Float, val scaleY: Float,
    val tilt: Float, val armDegrees: Float, val greetingVisible: Boolean
)

/** Общий ритм трёх взмахов у приветствия и всех питомцев. */
internal fun greetingWaveOscillation(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return 10f * sin(p * 6 * PI).toFloat() * sin(p * PI).toFloat()
}

/** Сначала прыжок и приземление, затем подъём лапки и приветствие. */
internal fun greetingPose(progress: Float): GreetingPose {
    val p = progress.coerceIn(0f, 1f)
    val entrance = (p / GreetingTiming.apex).coerceIn(0f, 1f)
    val flight = if (p < GreetingTiming.apex) {
        // У вершины прыжка скорость стремится к нулю.
        1f - (1f - entrance) * (1f - entrance) * (1f - entrance)
    } else 1f
    val fall = ((p - GreetingTiming.apex) / (GreetingTiming.landed - GreetingTiming.apex)).coerceIn(0f, 1f)
    val offset = if (p < GreetingTiming.apex) 1250f - 1315f * flight else -65f * (1f - fall * fall)
    val settle = ((p - GreetingTiming.landed) / (GreetingTiming.settled - GreetingTiming.landed)).coerceIn(0f, 1f)
    val squash = if (p >= GreetingTiming.landed && p < GreetingTiming.settled) sin(settle * PI).toFloat() else 0f
    val airScale = if (p < GreetingTiming.apex) .94f + .02f * flight else .96f + .04f * fall
    val raised = FastOutSlowInEasing.transform(((p - GreetingTiming.hello) / .13f).coerceIn(0f, 1f))
    val waveTime = ((p - .57f) / .43f).coerceIn(0f, 1f)
    return GreetingPose(entrance,offset,airScale + squash * .065f,airScale - squash * .08f,
        -7f * (1f - flight),152f - 92f * raised + greetingWaveOscillation(waveTime),p >= GreetingTiming.hello)
}
