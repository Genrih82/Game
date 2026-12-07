package com.learnlock.app.ui.components

import kotlin.math.hypot
import kotlin.math.roundToInt

/** Перекрашивает мех, сохраняя прозрачность, глаза, розовую кожу и рисунок шерсти. */
internal class FurColoring(private val fit: PetArtFit, petId: String, color: Int) {
    private val red = ((color ushr 16) and 255) / 255f
    private val green = ((color ushr 8) and 255) / 255f
    private val blue = (color and 255) / 255f
    private val light = (.2126f * red + .7152f * green + .0722f * blue).coerceAtLeast(.1f)
    private val preserveWhite = when (petId) { "panda" -> 0f; "rabbit", "mouse" -> .25f; else -> 1f }

    private val eyeRadius = when (petId) {
        "cat" -> .050f to .052f
        "dog" -> .045f to .050f
        "mouse" -> .038f to .045f
        "capybara" -> .025f to .030f
        "rabbit" -> .035f to .041f
        "fox" -> .036f to .040f
        else -> .032f to .037f
    }
    private val nose = when (petId) {
        "capybara" -> floatArrayOf(.096f, .110f, .075f)
        "dog" -> floatArrayOf(.080f, .045f, .030f)
        "fox" -> floatArrayOf(.070f, .036f, .024f)
        "mouse" -> floatArrayOf(.071f, .028f, .022f)
        "rabbit" -> floatArrayOf(.066f, .025f, .019f)
        "panda" -> floatArrayOf(.073f, .035f, .023f)
        else -> floatArrayOf(.060f, .032f, .022f)
    }

    fun pixel(argb: Int, x: Float, y: Float): Int {
        if (argb ushr 24 == 0) return argb
        val r = ((argb ushr 16) and 255) / 255f
        val g = ((argb ushr 8) and 255) / 255f
        val b = (argb and 255) / 255f
        val luma = .2126f * r + .7152f * g + .0722f * b
        // Мягкие границы вокруг глаз не оставляют цветного ободка на белках.
        val eyeDistance = minOf(
            hypot((x - fit.leftEye.x) / eyeRadius.first, (y - fit.leftEye.y) / eyeRadius.second),
            hypot((x - fit.rightEye.x) / eyeRadius.first, (y - fit.rightEye.y) / eyeRadius.second)
        )
        val eyeY = (fit.leftEye.y + fit.rightEye.y) / 2
        val eyeX = (fit.leftEye.x + fit.rightEye.x) / 2
        val skin = r > g * 1.32f && b > g * .78f && r > b * 1.05f
        val noseDistance = hypot((x - eyeX) / nose[1], (y - eyeY - nose[0]) / nose[2])
        if (eyeDistance <= 1f || noseDistance <= 1f || skin) return argb
        val max = maxOf(r, g, b)
        val saturation = if (max > 0f) (max - minOf(r, g, b)) / max else 0f
        val white = ramp(.66f, .88f, luma) * (1f - ramp(.18f, .38f, saturation)) * preserveWhite
        val amount = ramp(1f, 1.12f, eyeDistance) * ramp(1f, 1.12f, noseDistance) * ramp(.12f, .28f, luma) * (1f - white)
        if (amount <= 0f) return argb
        // Яркость и полоски берутся из исходной шерсти, оттенок — из выбранного окраса.
        val shade = luma / light
        fun channel(original: Float, target: Float): Int =
            ((original + (target * shade.coerceAtMost(2f) - original) * amount).coerceIn(0f, 1f) * 255).roundToInt()
        return (argb and -0x1000000) or (channel(r, red) shl 16) or (channel(g, green) shl 8) or channel(b, blue)
    }

    private fun ramp(start: Float, end: Float, value: Float): Float {
        val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
