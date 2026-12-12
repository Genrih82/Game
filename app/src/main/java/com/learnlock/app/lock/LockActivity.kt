package com.learnlock.app.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.runtime.CompositionLocalProvider
import com.learnlock.app.ui.components.LocalWallpaperId
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnlock.app.LearnLockApp
import com.learnlock.app.ui.MainActivity
import com.learnlock.app.ui.screens.LockTaskScreen
import com.learnlock.app.ui.screens.WardrobeScreen
import com.learnlock.app.ui.theme.LearnLockTheme
import com.learnlock.app.ui.viewmodel.LockViewModel
import com.learnlock.app.ui.viewmodel.LockViewModelFactory

/**
 * Полноэкранная Activity с учебной задачей.
 * Системная блокировка телефона имеет приоритет над экраном задания.
 * В свободном режиме Back сворачивает задачу Android, сохраняя текущий пример.
 */
class LockActivity : ComponentActivity() {
    private var modeGeneration by mutableIntStateOf(0)
    private var unlimitedMode by mutableStateOf(false)

    override fun onStart() {
        super.onStart()
        LockController.onLockActivityStarted()
    }

    override fun onStop() {
        LockController.onLockActivityStopped()
        super.onStop()
    }

    override fun onDestroy() {
        LockController.onLockActivityClosed()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!com.learnlock.app.data.InstallationWelcomeStore(noBackupFilesDir).isCompleted()) {
            startActivity(android.content.Intent(this, com.learnlock.app.ui.MainActivity::class.java))
            finish()
            return
        }
        // IME-отступ получает только содержимое задачи: питомец остаётся у края окна под клавиатурой.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.statusBars())
        // LockActivity не использует showWhenLocked/dismissKeyguard:
        // системный экран блокировки телефона всегда имеет приоритет.

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val practice = intent.getBooleanExtra(EXTRA_UNLIMITED, false) ||
                        intent.getBooleanExtra(EXTRA_FORCE_PREVIEW, false)
                    // Под LockActivity остаётся техническая MainActivity без содержимого.
                    // Сворачиваем всю задачу, чтобы не показывать её пустой экран.
                    if (practice) moveTaskToBack(true)
                }
            }
        )

        unlimitedMode = intent.getBooleanExtra(EXTRA_UNLIMITED, false) ||
            intent.getBooleanExtra(EXTRA_FORCE_PREVIEW, false)
        val app = application as LearnLockApp
        setContent {
            LearnLockTheme {
                val vm: LockViewModel = viewModel(
                    factory = LockViewModelFactory(app, app.container.repository)
                )
                DisposableEffect(vm) {
                    val lifecycle = this@LockActivity.lifecycle
                    fun updateVoice() = vm.setAnswerVoiceActive(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
                    val observer = LifecycleEventObserver { _, _ -> updateVoice() }
                    lifecycle.addObserver(observer)
                    updateVoice()
                    onDispose {
                        lifecycle.removeObserver(observer)
                        vm.setAnswerVoiceActive(false)
                    }
                }
                val generation = modeGeneration
                val unlimited = unlimitedMode
                LaunchedEffect(generation, unlimited) { vm.load(unlimited = unlimited) }
                LaunchedEffect(vm.uiState.unlocked) {
                    if (vm.uiState.unlocked) {
                        LockController.dismissLaunchNotification(this@LockActivity)
                        LockController.onSessionCompleted()
                    }
                }
                BackHandler(enabled = vm.uiState.unlocked && !vm.uiState.wardrobeOpen) {
                    moveTaskToBack(true)
                    finish()
                }
                CompositionLocalProvider(LocalWallpaperId provides vm.uiState.profile.wallpaperId) {
                if (vm.uiState.wardrobeOpen) {
                    WardrobeScreen(
                        wardrobe = vm.uiState.wardrobe,
                        soundsEnabled = vm.uiState.profile.soundsEnabled,
                        vibrationEnabled = vm.uiState.profile.vibrationEnabled,
                        backgroundColor = vm.uiState.profile.backgroundColor,
                        ready = vm.uiState.wardrobeReady,
                        busy = vm.uiState.wardrobeBusy,
                        error = vm.uiState.wardrobeError,
                        onSelect = { vm.selectAccessory(it) },
                        onSelectPet = { vm.selectPet(it) },
                        onColorChange = { petId, colorId -> vm.setPetColor(petId, colorId) },
                        onNameChange = { petId, name -> vm.renamePet(petId, name) },
                        onBack = { vm.closeWardrobe() }
                    )
                } else {
                LockTaskScreen(
                    state = vm.uiState,
                    onAnswer = { vm.submitAnswer(it) },
                    onUseHint = { vm.useHint() },
                    onParentUnlock = { pin -> vm.parentUnlock(pin) },
                    onDismissIfUnlocked = {
                        if (vm.uiState.unlocked) {
                            LockController.dismissLaunchNotification(this@LockActivity)
                            finish()
                        }
                    },
                    onToggleParentPin = { vm.toggleParentPin(it) },
                    onOpenSettings = { openAppScreen(MainActivity.OPEN_SETTINGS) },
                    onOpenHelp = { openAppScreen(MainActivity.OPEN_HELP) },
                    onOpenStats = { openAppScreen(MainActivity.OPEN_STATS) },
                    onCelebrationShown = vm::celebrationShown,
                    onCollectCelebration = vm::collectCelebration,
                    onOpenWardrobe = { vm.openWardrobe() },
                    onFinish = { moveTaskToBack(true); finish() }
                )
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        unlimitedMode = intent.getBooleanExtra(EXTRA_UNLIMITED, false) ||
            intent.getBooleanExtra(EXTRA_FORCE_PREVIEW, false)
        modeGeneration += 1
    }

    private fun openAppScreen(route: String) {
        LockController.holdForParent()
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN, route)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
        )
    }

    companion object {
        /** Extra: показать задачу для проверки UI даже при активной сессии. */
        const val EXTRA_FORCE_PREVIEW = "force_preview"

        /** Extra: запуск с ярлыка, без лимита заданий. */
        const val EXTRA_UNLIMITED = "unlimited"
    }
}
