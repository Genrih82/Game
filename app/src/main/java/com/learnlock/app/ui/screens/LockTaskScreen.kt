package com.learnlock.app.ui.screens

import com.learnlock.app.ui.components.LlLoadingIndicator
import com.learnlock.app.text.ChildTextFilter

import android.content.res.Configuration

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import kotlin.random.Random
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import com.learnlock.app.ui.sound.rememberPetInteraction
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlBrandMark
import com.learnlock.app.ui.components.LlChoiceTile
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.data.PET_DEVELOPMENT_ENABLED
import com.learnlock.app.data.PetTrick
import com.learnlock.app.data.learnedPetTricks
import com.learnlock.app.data.petStage
import com.learnlock.app.data.achievementNotice
import com.learnlock.app.data.AchievementDestination
import com.learnlock.app.ui.components.AchievementCelebration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import com.learnlock.app.ui.components.StarBalance
import com.learnlock.app.ui.components.PlayfulAnimalPet
import com.learnlock.app.ui.components.LlPinField
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.theme.LlColors
import com.learnlock.app.ui.viewmodel.LockUiState
import com.learnlock.taskengine.AnswerInputType
import kotlinx.coroutines.delay

/**
 * UI экрана учебной задачи поверх приложений.
 * Поддерживает NUMBER/TEXT/CHOICE, подсказку и ввод родительского PIN.
 */
@Composable
fun LockTaskScreen(
    state: LockUiState,
    onAnswer: (String) -> Unit,
    onUseHint: () -> Unit,
    onParentUnlock: (String) -> Unit,
    onDismissIfUnlocked: () -> Unit,
    onToggleParentPin: (Boolean) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onCelebrationShown: (String) -> Unit = {},
    onCollectCelebration: (String) -> Unit = {},
    onOpenWardrobe: () -> Unit = {},
    onFinish: () -> Unit = {}
) {
    var statisticsCenter by remember { mutableStateOf<Offset?>(null) }
    var petCenter by remember { mutableStateOf<Offset?>(null) }
    val notice = state.wardrobe.pendingCelebrations.firstOrNull()?.let(::achievementNotice)
    val taskScroll = rememberScrollState()
    LaunchedEffect(notice?.id, state.checkingAnswer) {
        if (notice != null && !state.checkingAnswer) taskScroll.scrollTo(0)
    }
    LaunchedEffect(state.unlocked, state.seriesCompleted) {
        if (state.unlocked && !state.seriesCompleted) {
            delay(1100)
            onDismissIfUnlocked()
        }
    }

    val petTricks = if (PET_DEVELOPMENT_ENABLED) {
        learnedPetTricks(state.wardrobe.petExperience[state.wardrobe.selectedPet] ?: 0)
    } else emptyList()
    val petVoiceUnlocked = PetTrick.VOICE in petTricks
    val onPetTap = rememberPetInteraction(
        soundsEnabled = state.profile.soundsEnabled && petVoiceUnlocked,
        vibrationEnabled = state.profile.vibrationEnabled && petVoiceUnlocked
    )
    var parentPin by remember { mutableStateOf("") }
    // Новый переход выбирается только при смене вопроса, а не при вводе ответа.
    val animationStyle = remember(state.task?.id) { Random.nextInt(4) }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // В альбомной ориентации уменьшаем отступы, чтобы задание и поле ответа не скрывались клавиатурой.
    val screenPadding = if (landscape) 10.dp else 20.dp
    val contentSpacing = if (landscape) 8.dp else 16.dp
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    // Общий ответ нужен и карточке, и закреплённым над IME кнопкам.
    var answer by remember(state.task?.id) { mutableStateOf("") }
    val textInput = state.task?.inputType == AnswerInputType.NUMBER || state.task?.inputType == AnswerInputType.TEXT
    val keyboardActionsVisible = keyboardVisible && !state.unlocked && !state.showParentPin && textInput
    val canCheck = !state.checkingAnswer && answer.isNotBlank() && state.cooldownSeconds == 0
    val petNickname = state.wardrobe.petNames[state.wardrobe.selectedPet]
    val petHeight = (if (landscape) 120.dp else 150.dp) + (if (petNickname != null) 22.dp else 0.dp) + (if (PET_DEVELOPMENT_ENABLED) 20.dp else 0.dp)
    val petLevel = petStage(state.wardrobe.petExperience[state.wardrobe.selectedPet] ?: 0)
    val showPet = !state.unlocked || state.seriesCompleted
    val wardrobeAvailable = state.wardrobeReady && (state.unlimited || state.seriesCompleted)

    LlBackground(backgroundColor = state.profile.backgroundColor) {
        if (state.loading) {
            LlLoadingIndicator()
            return@LlBackground
        }

        Box(Modifier.fillMaxSize().displayCutoutPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
                // Клавиатура перекрывает питомца, а не поднимает его над ответом.
                .padding(bottom = when {
                    keyboardActionsVisible -> 78.dp
                    keyboardVisible -> 0.dp
                    showPet -> petHeight
                    else -> 0.dp
                })
                .padding(screenPadding)
                .verticalScroll(taskScroll),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Настройки", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(
                    // Статистика доступна прямо из задания и оформлена так же, как системные кнопки.
                    onClick = onOpenStats,
                    modifier = Modifier
                        .onGloballyPositioned { statisticsCenter = it.boundsInRoot().center }
                        .size(26.dp)
                        .shadow(6.dp, CircleShape),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = LlColors.SurfaceElevated,
                        contentColor = LlColors.MintDeep
                    )
                ) {
                    Icon(
                        Icons.Outlined.BarChart,
                        contentDescription = "Статистика",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onOpenHelp) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = "Справка", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
            LlBrandMark(
                light = false
            )
            Text(
                if (state.unlimited) {
                    val total = state.sessionCorrect + state.sessionWrong
                    "Всего: $total · верных: ${state.sessionCorrect} · неверных: ${state.sessionWrong}"
                } else {
                    "Решено: ${state.tasksSolved} из ${state.tasksRequired}"
                },
                color = MaterialTheme.colorScheme.onBackground,
                style = if (landscape) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )

            AnimatedContent(
                // Сохраняем саму задачу в переходе: уходящая карточка не должна исчезать раньше анимации.
                targetState = state.task to state.unlocked,
                contentKey = { (task, unlocked) -> task?.id to unlocked },
                transitionSpec = {
                    val entrance = when (animationStyle) {
                        0 -> slideInHorizontally(tween(550, easing = FastOutSlowInEasing)) { it / 5 }
                        1 -> slideInHorizontally(tween(550, easing = FastOutSlowInEasing)) { -it / 5 }
                        2 -> slideInVertically(tween(550, easing = FastOutSlowInEasing)) { it / 6 }
                        else -> scaleIn(tween(550, easing = FastOutSlowInEasing), initialScale = 0.90f)
                    }
                    val departure = when (animationStyle) {
                        0 -> slideOutHorizontally(tween(330)) { -it / 5 }
                        1 -> slideOutHorizontally(tween(330)) { it / 5 }
                        2 -> slideOutVertically(tween(330)) { -it / 6 }
                        else -> scaleOut(tween(220), targetScale = 0.96f)
                    }
                    (entrance + fadeIn(tween(400, delayMillis = 100))) togetherWith
                        (departure + fadeOut(tween(270)))
                },
                label = "task"
            ) { (task, unlocked) ->
                if (unlocked) {
                    LlPanel {
                        Text(
                            "Круто!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = LlColors.MintDeep
                        )
                        Text(
                            state.feedback ?: "Доступ открыт",
                            style = MaterialTheme.typography.bodyLarge,
                            color = LlColors.TextSecondary
                        )
                        if (state.seriesCompleted) {
                            StarBalance(state.wardrobe)
                            LlPrimaryButton("Питомцы и гардероб", onClick = onOpenWardrobe, enabled = state.wardrobeReady)
                            LlGhostButton("Готово", onClick = onFinish)
                        }

                    }
                } else {
                    if (task != null) {
                        // Пока старая карточка уходит, ответить на неё повторно уже нельзя.
                        val currentTask = task.id == state.task?.id
                        LlPanel {
                            Text(
                                task.category.displayNameRu(),
                                style = MaterialTheme.typography.labelMedium,
                                color = LlColors.MintDeep
                            )
                            Text(
                                task.prompt,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (landscape) 14.sp else 17.sp,
                                    lineHeight = if (landscape) 18.sp else 24.sp
                                ),
                                color = LlColors.TextPrimary,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            when (task.inputType) {
                                AnswerInputType.NUMBER, AnswerInputType.TEXT -> {
                                    OutlinedTextField(
                                        value = answer,
                                        onValueChange = { answer = ChildTextFilter.clean(it) },
                                        label = { Text("Твой ответ") },
                                        keyboardOptions = KeyboardOptions(
                                            imeAction = ImeAction.Done,
                                            keyboardType = if (task.inputType == AnswerInputType.NUMBER) {
                                                KeyboardType.Number
                                            } else {
                                                KeyboardType.Text
                                            }
                                        ),
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (currentTask && canCheck) onAnswer(answer)
                                        }),
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = currentTask && !state.checkingAnswer && state.cooldownSeconds == 0,
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = LlColors.Surface,
                                            unfocusedContainerColor = LlColors.Surface,
                                            focusedTextColor = LlColors.TextPrimary,
                                            unfocusedTextColor = LlColors.TextPrimary,
                                            focusedLabelColor = LlColors.MintDeep,
                                            unfocusedLabelColor = LlColors.TextSecondary,
                                            focusedBorderColor = LlColors.MintDeep,
                                            unfocusedBorderColor = LlColors.TextSecondary,
                                            cursorColor = LlColors.MintDeep
                                        )
                                    )
                                    if (!keyboardActionsVisible) {
                                        LlPrimaryButton(
                                            text = "Проверить",
                                            onClick = { onAnswer(answer) },
                                            enabled = currentTask && !state.checkingAnswer && answer.isNotBlank() && state.cooldownSeconds == 0,
                                            coral = true
                                        )
                                    }
                                }

                                AnswerInputType.CHOICE -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        task.choices.chunked(2).forEachIndexed { rowIndex, row ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                row.forEachIndexed { choiceIndex, choice ->
                                                    LlChoiceTile(
                                                        label = choice.label,
                                                        selected = answer == choice.label,
                                                        enabled = currentTask && !state.checkingAnswer && state.cooldownSeconds == 0,
                                                        onClick = {
                                                            answer = choice.label
                                                            onAnswer(choice.label)
                                                        },
                                                        modifier = Modifier.weight(1f).animateEnterExit(
                                                            enter = fadeIn(tween(350, delayMillis = 120 + (rowIndex * 2 + choiceIndex) * 70)) +
                                                                slideInHorizontally(tween(420, delayMillis = 120 + (rowIndex * 2 + choiceIndex) * 70)) { it / 10 },
                                                            exit = fadeOut(tween(180))
                                                        )
                                                    )
                                                }
                                                if (row.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.profile.hintsEnabled && !keyboardActionsVisible) {
                                val steps = task.hintSteps()
                                val canRevealMore = state.hintLevel < steps.size ||
                                    (steps.isEmpty() && !state.hintUsed)
                                LlGhostButton(
                                    text = when {
                                        state.hintLevel == 0 -> "Подсказка"
                                        state.hintLevel < steps.size -> "Ещё подсказка"
                                        else -> "Подсказка"
                                    },
                                    onClick = onUseHint,
                                    enabled = currentTask && !state.checkingAnswer && canRevealMore,
                                    elevated = false
                                )
                            }
                            if (state.hintVisible && state.currentHint != null) {
                                Text(
                                    state.currentHint!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LlColors.MintDeep
                                )
                            }
                        }
                    }
                }
            }

            state.feedback?.takeIf { !state.unlocked }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (state.answerCorrect == true) LlColors.MintDeep else LlColors.CoralSoft,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(8.dp))
            if (!state.unlimited && !state.unlocked) {
                Text(
                    "Чтобы разблокировать телефон, решите верно ${state.tasksRequired} заданий.",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
            if (state.profile.lockEnabled && !state.unlimited) {
                Text(
                    "Родительский PIN всегда может отменить задание по расписанию.",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
            if (state.profile.lockEnabled) {
                // PIN нужен только в режиме блокировки телефона.
                // Если PIN не задан, эта же кнопка разблокирует задание без ввода кода.
                LlGhostButton(
                    text = when {
                        !state.hasParentPin -> "Разблокировать"
                        state.showParentPin -> "Скрыть PIN родителя"
                        else -> "Родительский PIN"
                    },
                    onClick = {
                        if (state.hasParentPin) onToggleParentPin(!state.showParentPin)
                        else onParentUnlock("")
                    }
                )
                if (state.hasParentPin && state.showParentPin) {
                    LlPanel {
                        LlPinField(
                            value = parentPin,
                            onValueChange = { parentPin = it },
                            label = "PIN родителя"
                        )
                        LlPrimaryButton(
                            text = "Разблокировать",
                            onClick = { onParentUnlock(parentPin) },
                            enabled = parentPin.length >= 4
                        )
                    }
                }
            }
        }
        if (showPet) {
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(petHeight)
                    .then(if (keyboardVisible) Modifier.clearAndSetSemantics {} else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayfulAnimalPet(
                    Modifier.fillMaxWidth().weight(1f)
                        .onGloballyPositioned { petCenter = it.boundsInRoot().center }
                        .clickable(enabled = !keyboardVisible && petVoiceUnlocked, role = Role.Button, onClickLabel = "Погладить питомца") {
                            onPetTap(state.wardrobe.selectedPet)
                        },
                    accessories = state.wardrobe.equipped.values.toSet(),
                    petId = state.wardrobe.selectedPet,
                    colorId = state.wardrobe.petColors[state.wardrobe.selectedPet] ?: "original",
                    celebrating = state.answerCorrect == true,
                    wrongAnswer = state.answerCorrect == false,
                    learnedTricks = petTricks,
                    soundsEnabled = state.profile.soundsEnabled
                )
                if (petNickname != null) {
                    Text(
                        petNickname, style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                if (PET_DEVELOPMENT_ENABLED) Text(
                    "Уровень ${petLevel.level} · ${petLevel.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(enabled = wardrobeAvailable && !keyboardVisible, role = Role.Button,
                            onClickLabel = "Открыть питомцев и гардероб", onClick = onOpenWardrobe)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarBalance(state.wardrobe)
                    Text(
                        (if (state.unlimited || state.seriesCompleted) "· Гардероб" else "· Гардероб после серии")
                            .let { if (com.learnlock.app.BuildConfig.WARDROBE_FREE_TESTING) it.removePrefix("· ") else it },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
        if (keyboardActionsVisible) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = screenPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LlPrimaryButton(
                    "Проверить", onClick = { onAnswer(answer) },
                    enabled = canCheck, modifier = Modifier.weight(1f), coral = true
                )
                if (state.profile.hintsEnabled) {
                    val steps = state.task?.hintSteps().orEmpty()
                    val canRevealMore = state.hintLevel < steps.size || (steps.isEmpty() && !state.hintUsed)
                    LlGhostButton(
                        text = if (state.hintLevel > 0 && state.hintLevel < steps.size) "Ещё подсказка" else "Подсказка",
                        onClick = onUseHint,
                        enabled = !state.checkingAnswer && canRevealMore,
                        modifier = Modifier.weight(1f), elevated = false
                    )
                }
            }
        }
        if (notice != null && !state.checkingAnswer) {
            androidx.compose.runtime.key(notice.id) {
                AchievementCelebration(notice, {
                    when (notice.destination) {
                        AchievementDestination.STATISTICS -> statisticsCenter
                        AchievementDestination.PET_DEVELOPMENT -> petCenter
                    }
                }, onCelebrationShown, onCollectCelebration)
            }
        }
        }
    }
}
