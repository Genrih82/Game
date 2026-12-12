package com.learnlock.app.ui.screens

import com.learnlock.app.text.ChildTextFilter

import com.learnlock.app.ui.sound.rememberPetVibration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.ChildProfileEntity
import com.learnlock.app.ui.components.availableWallpaperId
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.screens.allRequiredPermissionsGranted
import com.learnlock.app.ui.theme.LlColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.concurrent.TimeUnit

/**
 * Редактирование профиля ребёнка: имя, фон, предметы и выключатель блокировки.
 * Чипы на узком экране переносятся через [FlowRow].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: ChildProfileEntity,
    wardrobe: WardrobeState,
    wardrobeReady: Boolean,
    wallpaperBusy: Boolean,
    wallpaperError: String?,
    onPurchaseWallpaper: (String, () -> Unit) -> Unit,
    onSave: (ChildProfileEntity, Long?) -> Unit,
    onChangePin: () -> Unit = {},
    onResetPin: () -> Unit = {},
    onOpenPermissions: (ChildProfileEntity, Long?) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    var draft by remember(profile) {
        mutableStateOf(profile.copy(
            displayName = profile.displayName.takeUnless { it == "Ребёнок" } ?: "",
            wallpaperId = availableWallpaperId(profile.wallpaperId)
        ))
    }
    var wallpaperPickerOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val previewVibration = rememberPetVibration()
    // Предварительный срок создаётся при открытии настроек и обновляется действиями пользователя.
    var plannedLaunchAtMillis by remember {
        mutableLongStateOf(System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(profile.launchIntervalMinutes.coerceAtLeast(5).toLong()))
    }
    val nameValid = draft.displayName.trim().length >= 2
    var nameFocused by remember { mutableStateOf(false) }
    var nameErrorShown by remember { mutableStateOf(false) }
    var resetDialogVisible by remember { mutableStateOf(false) }
    var permissionDialogVisible by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var permissionsGranted by remember { mutableStateOf(allRequiredPermissionsGranted(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsGranted = allRequiredPermissionsGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }


    val backgroundChoices = listOf("Светлая" to Color(0xFFEAF2F6), "Тёмная" to Color(0xFF121A24))

    // Черновик и прокрутка остаются у SettingsScreen при открытии отдельного окна.
    if (wallpaperPickerOpen) {
        WallpapersScreen(
            backgroundColor = draft.backgroundColor,
            selectedId = draft.wallpaperId,
            wardrobe = wardrobe,
            ready = wardrobeReady,
            busy = wallpaperBusy,
            error = wallpaperError,
            onBuy = { id ->
                onPurchaseWallpaper(id) {
                    draft = draft.copy(wallpaperId = id)
                    wallpaperPickerOpen = false
                }
            },
            onSelect = {
                draft = draft.copy(wallpaperId = it)
                wallpaperPickerOpen = false
            },
            onBack = { wallpaperPickerOpen = false }
        )
        return
    }

    key(draft.backgroundColor) {
        LlBackground(backgroundColor = draft.backgroundColor, wallpaperId = draft.wallpaperId) {
    val backgroundChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = LlColors.MintDeep,
        selectedLabelColor = LlColors.TextOnAccent,
        labelColor = LlColors.TextPrimary
    )
            Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Настройки",
                style = MaterialTheme.typography.displayMedium,
                color = LlColors.MintDeep,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            // Отдельные панели используют тот же компонент, что и карточки статистики.
            LlPanel {
                Text("Имя и возраст", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = draft.displayName,
                    onValueChange = { value ->
                        // В имени разрешены только буквы и пробелы.
                        val lettersAndSpaces = ChildTextFilter.clean(value.filter { it.isLetter() || it == ' ' })
                        val capitalized = lettersAndSpaces.replaceFirstChar { first ->
                            if (first.isLowerCase()) first.titlecase() else first.toString()
                        }
                        draft = draft.copy(displayName = capitalized.take(24))
                    },
                    label = { Text("Имя ребёнка") },
                    placeholder = if (!nameFocused) {
                        { Text("Ребёнок", color = LlColors.TextSecondary) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged {
                            nameFocused = it.isFocused
                            if (!it.isFocused && !nameValid) {
                                nameErrorShown = true
                            }
                        },
                    singleLine = true,
                    isError = nameErrorShown && !nameValid,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LlColors.TextPrimary,
                        unfocusedTextColor = LlColors.TextPrimary,
                        cursorColor = LlColors.TextPrimary,
                        focusedLabelColor = LlColors.TextPrimary,
                        unfocusedLabelColor = LlColors.TextPrimary,
                        focusedBorderColor = LlColors.TextPrimary,
                        unfocusedBorderColor = LlColors.TextPrimary,
                        errorTextColor = LlColors.TextPrimary,
                        errorBorderColor = LlColors.Coral
                    )
                )
                if (nameErrorShown && !nameValid) {
                    Text(
                        "Необходимо ввести имя ребёнка (минимум 2 символа)",
                        color = LlColors.Coral,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text("Возраст: ${draft.ageYears} лет", style = MaterialTheme.typography.titleMedium)
                Slider(value = draft.ageYears.toFloat(), onValueChange = { draft = draft.copy(ageYears = it.toInt().coerceIn(5, 18)) }, valueRange = 5f..18f, steps = 12, colors = settingsSliderColors())

            }

            LlPanel {
                Text("Тема оформления", style = MaterialTheme.typography.titleLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    backgroundChoices.forEachIndexed { index, (label, color) ->
                        FilterChip(
                            selected = (draft.backgroundColor == 5) == (index == 1),
                            onClick = { draft = draft.copy(backgroundColor = if (index == 1) 5 else 0) },
                            label = { Text(label, maxLines = 1) },
                            leadingIcon = { androidx.compose.foundation.layout.Box(Modifier.size(14.dp).background(color, RoundedCornerShape(50))) },
                            colors = backgroundChipColors
                        )
                    }
                }

                LlPrimaryButton(
                    text = "Выбрать фон",
                    onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        wallpaperPickerOpen = true
                    }
                )
            }

            LlPanel {
                Text("Упражнения", style = MaterialTheme.typography.titleLarge)
                CategoryToggle("Математика", draft.mathEnabled) { enabled ->
                    draft = draft.copy(
                        mathEnabled = keepCategory(
                            enabled,
                            draft.readingEnabled,
                            draft.logicEnabled,
                            draft.englishEnabled
                        )
                    )
                }
                CategoryToggle("Русский", draft.readingEnabled) { enabled ->
                    draft = draft.copy(
                        readingEnabled = keepCategory(
                            enabled,
                            draft.mathEnabled,
                            draft.logicEnabled,
                            draft.englishEnabled
                        )
                    )
                }
                CategoryToggle("Логика", draft.logicEnabled) { enabled ->
                    draft = draft.copy(
                        logicEnabled = keepCategory(
                            enabled,
                            draft.mathEnabled,
                            draft.readingEnabled,
                            draft.englishEnabled
                        )
                    )
                }
                CategoryToggle("Английский", draft.englishEnabled) { enabled ->
                    draft = draft.copy(
                        englishEnabled = keepCategory(
                            enabled,
                            draft.mathEnabled,
                            draft.readingEnabled,
                            draft.logicEnabled
                        )
                    )
                }
                CategoryToggle("Подсказки", draft.hintsEnabled) {
                    draft = draft.copy(hintsEnabled = it)
                }

            }

            LlPanel {
                Text("Звуки и вибрация", style = MaterialTheme.typography.titleLarge)
                CategoryToggle("Звуки и голос", draft.soundsEnabled) {
                    draft = draft.copy(soundsEnabled = it)
                }
                com.learnlock.app.ui.sound.VoiceSettingsControls(draft.soundsEnabled)
                CategoryToggle("Вибрация", draft.vibrationEnabled) {
                    draft = draft.copy(vibrationEnabled = it)
                    if (it) previewVibration()
                }

            }

            LlPanel {
                Text("Блокировка экрана", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (draft.lockEnabled) "Включена" else "Выключена",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = draft.lockEnabled,
                        onCheckedChange = {
                            draft = draft.copy(lockEnabled = it)
                            if (it) plannedLaunchAtMillis = System.currentTimeMillis() +
                                TimeUnit.MINUTES.toMillis(draft.launchIntervalMinutes.toLong())
                        },
                        colors = settingsSwitchColors()
                    )
                }
                if (draft.lockEnabled) {
                    Text("Количество заданий: ${draft.tasksToUnlock}", style = MaterialTheme.typography.titleMedium)
                    Slider(value = draft.tasksToUnlock.toFloat(), onValueChange = { draft = draft.copy(tasksToUnlock = it.toInt().coerceIn(1, 20)) }, valueRange = 1f..20f, steps = 18, colors = settingsSliderColors())
                    Text("Время запуска: каждые ${draft.launchIntervalMinutes} мин", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = draft.launchIntervalMinutes.toFloat(),
                        onValueChange = {
                            val snapped = (it / 5f).roundToInt() * 5
                            val minutes = snapped.coerceIn(5, 60)
                            if (minutes != draft.launchIntervalMinutes) {
                                draft = draft.copy(launchIntervalMinutes = minutes)
                                plannedLaunchAtMillis = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes.toLong())
                            }
                        },
                        valueRange = 5f..60f,
                        steps = 10,
                        colors = settingsSliderColors()
                    )
                    LlGhostButton(
                        "Права Android",
                        onClick = {
                            if (nameValid) {
                                onOpenPermissions(draft.copy(displayName = draft.displayName.trim()), if (draft.lockEnabled) plannedLaunchAtMillis else null)
                            } else {
                                nameErrorShown = true
                                scope.launch { scrollState.animateScrollTo(0) }
                            }
                        }
                    )
                    if (plannedLaunchAtMillis > 0L) {
                        Text(
                            "Следующий запуск: ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(plannedLaunchAtMillis))}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            // Кнопка остаётся доступной: при пустом имени показываем ошибку и возвращаемся к полю.
            LlPrimaryButton(
                "Сохранить",
                onClick = {
                    if (nameValid) {
                        val saved = draft.copy(displayName = draft.displayName.trim())
                        if (saved.lockEnabled && !permissionsGranted) {
                            permissionDialogVisible = true
                        } else {
                            onSave(saved, if (saved.lockEnabled) plannedLaunchAtMillis else null)
                        }
                    } else {
                        nameErrorShown = true
                        scope.launch { scrollState.animateScrollTo(0) }
                    }
                },
                coral = true,
                elevated = true
            )
            LlGhostButton("Изменить PIN", onClick = onChangePin)
            LlGhostButton("Сбросить PIN", onClick = { resetDialogVisible = true }, contentColor = LlColors.TextSecondary)
            LlGhostButton("Назад", onClick = onBack, contentColor = LlColors.TextSecondary, elevated = true)
            // Запас прокрутки позволяет полностью показать последнюю кнопку и её тень.
            Spacer(Modifier.height(32.dp))
            if (resetDialogVisible) {
                AlertDialog(
                    onDismissRequest = { resetDialogVisible = false },
                    title = { Text("Сбросить PIN родителя?") },
                    text = { Text("После сброса потребуется создать новый PIN.") },
                    confirmButton = {
                        TextButton(onClick = { resetDialogVisible = false; onResetPin() }) { Text("Сбросить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { resetDialogVisible = false }) { Text("Отмена") }
                    }
                )
            }
            if (permissionDialogVisible) {
                AlertDialog(
                    onDismissRequest = { permissionDialogVisible = false },
                    title = { Text("Нужны разрешения Android") },
                    text = { Text("Для автоматического запуска заданий необходимо включить все разрешения Android.") },
                    confirmButton = {
                        TextButton(onClick = {
                            permissionDialogVisible = false
                            onOpenPermissions(draft.copy(displayName = draft.displayName.trim()), if (draft.lockEnabled) plannedLaunchAtMillis else null)
                        }) { Text("Продолжить") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            permissionDialogVisible = false
                            onSave(draft.copy(displayName = draft.displayName.trim(), lockEnabled = false), null)
                        }) { Text("Отмена") }
                    }
                )
            }
        }
    }
}
}

private fun keepCategory(enabled: Boolean, vararg others: Boolean): Boolean {
    if (!enabled && others.none { it }) return true
    return enabled
}

@Composable
private fun IntStepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            onClick = { onChange((value - 1).coerceIn(range)) },
            enabled = value > range.first,
            modifier = Modifier.widthIn(min = 72.dp)
        ) {
            Text("−", style = MaterialTheme.typography.headlineMedium, color = LlColors.MintDeep)
        }
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = LlColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        TextButton(
            onClick = { onChange((value + 1).coerceIn(range)) },
            enabled = value < range.last,
            modifier = Modifier.widthIn(min = 72.dp)
        ) {
            Text("+", style = MaterialTheme.typography.headlineMedium, color = LlColors.MintDeep)
        }
    }
}

/** Строка «лейбл + Switch» для включения категории задач / подсказок. */
@Composable
private fun CategoryToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            softWrap = true,
            overflow = TextOverflow.Clip
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = settingsSwitchColors()
        )
    }
}

/** Цвета всех состояний ползунка берутся из выбранной темы. */
@Composable
private fun settingsSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    // Точки не должны совпадать с дорожкой по цвету в тёмной теме.
    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
    activeTickColor = MaterialTheme.colorScheme.onPrimary,
    inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
    disabledThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledActiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledInactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    disabledActiveTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
    disabledInactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
)

/** Выключенный переключатель также должен быть различим на тёмном фоне. */
@Composable
private fun settingsSwitchColors() = SwitchDefaults.colors(
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
    disabledCheckedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
    disabledCheckedThumbColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.38f),
    disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
    disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledUncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
)
