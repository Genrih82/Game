package com.learnlock.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.learnlock.app.R
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/** Лапка — отдельная часть рисунка: поворачивается вокруг плеча, а не вместе с котом. */
@Composable
fun GreetingKitten(
    modifier: Modifier = Modifier, onFinished: () -> Unit = {}, onGreetingVisible: (Boolean) -> Unit = {}
) {
    val progress = remember { Animatable(0f) }
    val finished by rememberUpdatedState(onFinished)
    val greetingVisible by rememberUpdatedState(onGreetingVisible)
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            greetingVisible(false)
            progress.snapTo(0f)
            val landingMillis = (GreetingTiming.durationMillis * GreetingTiming.hello).toInt()
            progress.animateTo(GreetingTiming.hello, tween(landingMillis, easing = LinearEasing))
            greetingVisible(true)
            progress.animateTo(1f, tween(GreetingTiming.durationMillis - landingMillis, easing = LinearEasing))
            delay(250)
            finished()
            awaitCancellation()
        }
    }
    GreetingKittenContent(modifier) { progress.value }
}

/** Рисование можно показать на любом кадре, независимо от таймера и lifecycle. */
@Composable
internal fun GreetingKittenContent(modifier: Modifier = Modifier, progress: () -> Float) {
    val image = rememberPetArt(R.drawable.kitten_greeting_parts)
    Canvas(modifier.clipToBounds().semantics { contentDescription = "Котёнок выпрыгивает, приземляется и машет лапкой" }) {
        val pose = greetingPose(progress())
        val unit = minOf(size.width, size.height) / 1200f
        withTransform({
            translate((size.width - 1200 * unit) / 2,(size.height - 1200 * unit) / 2)
            scale(unit, unit, Offset.Zero)
        }) {
            val shadow = (1f - kotlin.math.abs(pose.offsetY) / 300f).coerceIn(0f,1f)
            drawOval(Color(0xFF122130).copy(alpha = .12f * shadow), Offset(310f,1065f),Size(490f,30f))
            withTransform({
                translate(0f,pose.offsetY)
                rotate(pose.tilt,Offset(500f,1050f))
                scale(pose.scaleX,pose.scaleY,Offset(500f,1050f))
            }) {
                // Координаты исходного атласа нормированы: декодирование в 1/2 не меняет привязки.
                fun part(x: Int, y: Int, w: Int, h: Int, dest: IntOffset, target: IntSize) {
                    drawImage(image,
                        srcOffset = IntOffset((x * image.width / 1774f).toInt(), (y * image.height / 887f).toInt()),
                        srcSize = IntSize((w * image.width / 1774f).toInt(), (h * image.height / 887f).toInt()),
                        dstOffset = dest, dstSize = target, filterQuality = FilterQuality.High)
                }
                // Плечевой сустав внутри туловища. Основание лапки заходит под мех,
                // поэтому при любом угле остаётся непрерывное перекрытие.
                withTransform({
                    translate(GreetingRig.shoulder.x, GreetingRig.shoulder.y)
                    rotate(pose.armDegrees, Offset.Zero)
                }) {
                    part(1224, 145, 250, 589, IntOffset(-64, -250), IntSize(128, 300))
                }
                // Туловище рисуется ПОСЛЕ лапки и закрывает её основание.
                part(128, 25, 588, 829, IntOffset(145, 50), IntSize(710, 1000))
            }
        }
    }
}
