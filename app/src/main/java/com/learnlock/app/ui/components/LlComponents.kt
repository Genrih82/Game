package com.learnlock.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.learnlock.app.ui.theme.LlColors

private val CardShape = RoundedCornerShape(24.dp)
private val ButtonShape = RoundedCornerShape(18.dp)

/** Общая анимация нажатия без изменения размеров разметки и области касания. */
@Composable
private fun buttonScale(source: MutableInteractionSource, enabled: Boolean): Float {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "buttonPress"
    )
    return scale
}


/**
 * Переиспользуемые Compose-компоненты tween-UI LearnLock (мята/коралл, Manrope).
 */

/** Общая тема и фон экрана по сохранённой настройке профиля. */
@Composable
fun LlBackground(
    modifier: Modifier = Modifier,
    energetic: Boolean = false,
    backgroundColor: Int = 0,
    wallpaperId: String = LocalWallpaperId.current,
    content: @Composable () -> Unit
) {
    // Значение 5 зарезервировано для тёмной темы; старые цвета остаются светлой темой.
    com.learnlock.app.ui.theme.LearnLockTheme(darkTheme = backgroundColor == 5) {
        Box(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        ) {
            WallpaperLayer(
                wallpaperId = wallpaperId,
                darkTheme = backgroundColor == 5,
                modifier = Modifier.matchParentSize()
            )
            // MaterialTheme сам не заменяет цвет текста, унаследованный от внешнего Surface.
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                content()
            }
        }
    }
}

/** Карточка-панель с полупрозрачным фоном. */
@Composable
fun LlPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(LlColors.SurfaceElevated.copy(alpha = 0.92f))
            .border(1.dp, LlColors.MistDeep.copy(alpha = 0.7f), CardShape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

/** Основная кнопка на всю ширину; [coral] — акцент «действие». */
@Composable
fun LlPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    coral: Boolean = false,
    elevated: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    val interaction = remember { MutableInteractionSource() }
    val pressScale = buttonScale(interaction, enabled)
    Button(
        interactionSource = interaction,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .scale(pressScale)
            .then(if (elevated) Modifier.shadow(7.dp, ButtonShape) else Modifier),
        shape = ButtonShape,
        // Рамка отделяет неактивную «Проверить» от карточки и в тёмной теме.
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (elevated) 7.dp else 0.dp,
            pressedElevation = if (elevated) 2.dp else 0.dp,
            focusedElevation = if (elevated) 7.dp else 0.dp,
            hoveredElevation = if (elevated) 9.dp else 0.dp,
            disabledElevation = 0.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            // Неактивная кнопка тоже следует теме, а не использует фиксированный светлый фон.
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(text, style = textStyle.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
            maxLines = 3, softWrap = true, textAlign = TextAlign.Center)
    }
}

/** Вторичная outlined-кнопка. Surface + BorderStroke — рамка без обрезки по углам. */
@Composable
fun LlGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = LlColors.TextPrimary,
    elevated: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressScale = buttonScale(interaction, enabled)
    // Во время проверки подсказка отключается: обе её краски должны оставаться в текущей теме.
    val fill = if (enabled) LlColors.SurfaceElevated else MaterialTheme.colorScheme.surfaceVariant
    val label = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        interactionSource = interaction,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .scale(pressScale),
        shape = ButtonShape,
        color = fill,
        contentColor = label,
        tonalElevation = 0.dp,
        shadowElevation = if (elevated && enabled) 7.dp else 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
                color = label,
                maxLines = 3,
                softWrap = true,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Плитка варианта ответа (CHOICE) на экране задачи. */
@Composable
fun LlChoiceTile(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressScale = buttonScale(interaction, enabled)
    val selectionScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        label = "answerSelection"
    )
    val scale = pressScale * selectionScale
    val baseStyle = when {
        label.length >= 14 -> MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp)
        label.length >= 11 -> MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp)
        else -> MaterialTheme.typography.titleLarge
    }.copy(
        // Платформенный перенос (ICU); плюс ужатие шрифта выше — чтобы не оставлять «е» на второй строке.
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph
    )
    Box(
        modifier = modifier
            .heightIn(min = 64.dp, max = 88.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) LlColors.MintDeep else LlColors.SurfaceElevated.copy(alpha = 0.9f)
            )
            .border(
                width = 1.5.dp,
                color = if (selected) LlColors.MintBright else LlColors.MistDeep,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interaction,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = baseStyle,
            color = if (selected) LlColors.TextOnAccent else LlColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            softWrap = true
        )
    }
}

/** Логотип/название LearnLock с опциональным подзаголовком. */
@Composable
fun LlBrandMark(
    light: Boolean = true,
    subtitle: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "LearnLock",
            style = MaterialTheme.typography.headlineLarge,
            color = if (light) LlColors.TextOnAccent else LlColors.MintDeep
        )
        subtitle?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (light) LlColors.MistDeep else LlColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
