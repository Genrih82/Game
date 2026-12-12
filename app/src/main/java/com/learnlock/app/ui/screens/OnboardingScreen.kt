package com.learnlock.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import com.learnlock.app.ui.sound.rememberPetInteraction
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlPinField
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.components.GreetingKitten
import com.learnlock.app.ui.components.AnimalPet
import com.learnlock.app.ui.theme.LlColors

/** Короткий онбординг: объяснение продукта → PIN → права Android. */
@Composable
fun OnboardingScreen(
    backgroundColor: Int = 0,
    soundsEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
    hasParentPin: Boolean = false,
    onContinueToSettings: (String) -> Unit
) {
    val onPetTap = rememberPetInteraction(soundsEnabled, vibrationEnabled)
    var pin by rememberSaveable { mutableStateOf("") }
    // Повторный поворот экрана не запускает заставку заново и не стирает введённый PIN.
    var introComplete by rememberSaveable { mutableStateOf(false) }
    // На первом запуске PIN необязателен, но введённый PIN должен быть валидным.
    val pinValid = pin.isBlank() || pin.length in 4..12
    LlBackground(backgroundColor = backgroundColor) {
        AnimatedContent(
            targetState = introComplete,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 12 }) togetherWith
                    (fadeOut(tween(350)) + scaleOut(tween(350), targetScale = 0.92f))
            },
            label = "greetingToWelcome"
        ) { complete ->
            if (!complete) {
                KittenGreeting(onPetTap = { onPetTap("cat") }, onFinished = { introComplete = true })
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(20.dp)
                ) {
                    val compact = maxHeight < 460.dp
                    val kittenHeight = (maxHeight * 0.22f).coerceAtMost(150.dp)
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
                    ) {
                        Text(
                            "Добро пожаловать",
                            modifier = Modifier.fillMaxWidth(),
                            style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displayMedium,
                            color = LlColors.MintDeep,
                            textAlign = TextAlign.Center
                        )
                        // Котёнок закреплён над текстом; его высота учитывает поворот и клавиатуру.
                        AnimalPet(Modifier.fillMaxWidth().height(kittenHeight)
                            .clickable(role = Role.Button, onClickLabel = "Погладить котёнка") { onPetTap("cat") })
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            LlPanel {
                                Text(
                                    "Данное приложение предназначено для детей от 5 до 18 лет. Ежедневные занятия помогают тренировать счёт, грамотность и логическое мышление.\n\n" +
                                        "Если ребёнок проводит много времени за телефоном, включите режим блокировки и настройте интервал автоматического запуска заданий. Чтобы вернуться к другим приложениям, ребёнку нужно правильно выполнить заданное вами количество упражнений. Телефонная книга и СМС остаются доступны.\n\n" +
                                        "Подбирайте упражнения и сложность с учётом возраста ребёнка, а статистика поможет следить за результатами по каждому предмету. Забавные питомцы, награды и слова поддержки делают занятия интереснее.\n\n" +
                                        "Начните с коротких занятий и поддерживайте ребёнка на пути к новым знаниям. Можно заниматься и по собственному желанию — без включения блокировки.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                                    modifier = Modifier.fillMaxWidth(),
                                    softWrap = true
                                )
                                Spacer(Modifier.height(12.dp))
                                if (hasParentPin) {
                                    Text(
                                        "Родительский PIN уже установлен. Введите его на следующем экране.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                } else {
                                    LlPinField(
                                        value = pin,
                                        onValueChange = { pin = it },
                                        label = "PIN родителя (необязательно)",
                                        labelStyle = MaterialTheme.typography.labelSmall
                                    )
                                    if (!pinValid) {
                                        Text(
                                            "PIN должен содержать от 4 до 12 цифр или быть пустым.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LlColors.Coral
                                        )
                                    }
                                }
                            }
                        }
                        LlPrimaryButton("Далее", onClick = { onContinueToSettings(pin) }, enabled = pinValid)
                    }
                }
            }
        }
    }
}


/** Короткое приветствие котёнка перед первым знакомством с приложением. */
@Composable
private fun KittenGreeting(onPetTap: () -> Unit, onFinished: () -> Unit) {
    var greetingVisible by remember { mutableStateOf(false) }
    val textAlpha = animateFloatAsState(
        targetValue = if (greetingVisible) 1f else 0f,
        animationSpec = if (greetingVisible) tween(220) else snap(),
        label = "greetingText"
    )
    BoxWithConstraints(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val kittenHeight = (maxHeight * 0.48f).coerceAtMost(240.dp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GreetingKitten(
                Modifier.fillMaxWidth().height(kittenHeight)
                    .clickable(role = Role.Button, onClickLabel = "Погладить котёнка", onClick = onPetTap),
                onFinished = onFinished,
                onGreetingVisible = { greetingVisible = it }
            )
            // Место для текста зарезервировано: появление слов не сдвигает котёнка.
            Column(
                Modifier.graphicsLayer { alpha = textAlpha.value }
                    .then(if (greetingVisible) Modifier else Modifier.clearAndSetSemantics {}),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Привет!",
                    style = MaterialTheme.typography.displayMedium,
                    color = LlColors.MintDeep,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Давай учиться вместе!",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
