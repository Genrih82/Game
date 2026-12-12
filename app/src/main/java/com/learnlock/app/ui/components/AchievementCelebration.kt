package com.learnlock.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.learnlock.app.data.AchievementNotice
import com.learnlock.app.data.AchievementDestination
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Экран награды получает данные и события от владельца очереди; полёт принадлежит композиции. */
@Composable
fun AchievementCelebration(
    notice: AchievementNotice,
    destinationCenter: () -> Offset?,
    onShown: (String) -> Unit,
    onCollected: (String) -> Unit
) {
    val entrance = remember(notice.id) { Animatable(0f) }
    val flight = remember(notice.id) { Animatable(0f) }
    var flying by remember(notice.id) { mutableStateOf(false) }
    var flightJob by remember { mutableStateOf<Job?>(null) }
    var badgeCenter by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()
    val currentShown by rememberUpdatedState(onShown)
    val currentCollected by rememberUpdatedState(onCollected)
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val active = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val gold = Color(0xFFFFC83D)
    BackHandler { /* Продолжение — нажатием на эмблему; системная блокировка телефона работает обычно. */ }
    LaunchedEffect(notice.id, active) {
        if (!active) {
            flightJob?.cancel()
            flying = false
            flight.snapTo(0f)
            return@LaunchedEffect
        }
        keyboard?.hide()
        focus.clearFocus()
        currentShown(notice.id)
        entrance.animateTo(1f, spring(dampingRatio = .65f, stiffness = 170f))
    }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .semantics { paneTitle = "Получено достижение" }
            .drawBehind {
                val fade = 1f - flight.value
                drawRect(Color.Black.copy(alpha = .66f * fade))
                repeat(24) { i ->
                    val angle = i * PI.toFloat() / 12f
                    val radius = minOf(size.width, size.height) * (.28f + .12f * entrance.value)
                    val center = Offset(size.width / 2 + cos(angle) * radius,
                        size.height / 2 + sin(angle) * radius)
                    drawCircle(gold.copy(alpha = .8f * fade * entrance.value.coerceIn(0f, 1f)),
                        if (i % 2 == 0) 4.dp.toPx() else 2.dp.toPx(), center)
                }
            }
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        val compact = maxHeight < 480.dp
        Column(Modifier.fillMaxWidth().padding(if (compact) 12.dp else 28.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)) {
            Column(Modifier.graphicsLayer { alpha = (1f - flight.value) * entrance.value.coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Достижение получено!", color = gold, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(notice.title, color = Color.White, style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            }
            // Обёртка не трансформируется: измерение центра не зависит от каждого кадра полёта.
            Box(Modifier.size(if (compact) 96.dp else 144.dp).onGloballyPositioned { badgeCenter = it.boundsInRoot().center }) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val p = flight.value
                        val direction = if (notice.destination == AchievementDestination.PET_DEVELOPMENT) 1f else -1f
                        val target = destinationCenter() ?: (badgeCenter + Offset(0f, direction * 160.dp.toPx()))
                        val offset = achievementFlightTranslation(badgeCenter, target, p, 60.dp.toPx())
                        translationX = offset.x
                        translationY = offset.y
                        scaleX = entrance.value * (1f - .86f * p)
                        scaleY = scaleX
                        rotationZ = sin(p * PI.toFloat()) * 12f
                        alpha = if (p > .9f) ((1f - p) * 10f).coerceIn(0f, 1f) else 1f
                    }.shadow(18.dp, CircleShape).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .border(5.dp, gold, CircleShape)
                        .clickable(enabled = active && !flying, role = Role.Button,
                            onClickLabel = "Получить награду: ${notice.title}") {
                            if (flying) return@clickable
                            flying = true
                            flightJob = scope.launch {
                                flight.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
                                currentCollected(notice.id)
                                // Если запись подтверждения не удалась, значок снова доступен для нажатия.
                                // При успешном сохранении вся композиция этой награды уже будет удалена.
                                delay(600)
                                flight.snapTo(0f)
                                flying = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text(notice.badge, fontSize = if (compact) 48.sp else 68.sp) }
            }
            Column(Modifier.graphicsLayer { alpha = (1f - flight.value) * entrance.value.coerceIn(0f, 1f) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(notice.description, color = Color.White, style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text("Для продолжения нажми на значок", color = gold, style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        }
    }
}
