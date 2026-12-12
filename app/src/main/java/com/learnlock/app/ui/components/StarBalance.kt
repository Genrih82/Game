package com.learnlock.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.learnlock.app.data.CORRECT_ANSWERS_PER_STAR
import com.learnlock.app.data.WardrobeState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Баланс и заполнение следующей звезды снизу вверх, по 1/5 за верный ответ. */
@Composable
fun StarBalance(state: WardrobeState, modifier: Modifier = Modifier) {
    if (com.learnlock.app.BuildConfig.WARDROBE_FREE_TESTING) return
    val progress = state.correctTowardsStar.coerceIn(0, CORRECT_ANSWERS_PER_STAR - 1)
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = .15f)
    Row(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "Звёзд: ${state.stars}. К следующей звезде: $progress из $CORRECT_ANSWERS_PER_STAR верных ответов"
        },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text("${state.stars} ⭐", style = MaterialTheme.typography.labelLarge)
        Canvas(Modifier.size(25.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = minOf(size.width, size.height) * .46f
            val star = Path().apply {
                repeat(10) { i ->
                    val angle = -PI / 2 + i * PI / 5
                    val r = radius * if (i % 2 == 0) 1f else .45f
                    val x = center.x + cos(angle).toFloat() * r
                    val y = center.y + sin(angle).toFloat() * r
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(star, empty)
            // Закрашивание меняется только при новом верном ответе; отдельный покадровый таймер не нужен.
            clipRect(top = size.height * (1f - progress.toFloat() / CORRECT_ANSWERS_PER_STAR)) {
                drawPath(star, Color(0xFFFFC83D))
            }
            drawPath(star, Color(0xFFB88410), style = Stroke(1.4.dp.toPx()))
        }
        Text("$progress/$CORRECT_ANSWERS_PER_STAR", style = MaterialTheme.typography.labelMedium)
    }
}
