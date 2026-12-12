package com.learnlock.app.ui

import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlLoadingIndicator
import android.app.Activity
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import com.learnlock.app.ui.components.LocalWallpaperId
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.learnlock.app.LearnLockApp
import com.learnlock.app.ui.screens.HelpScreen
import com.learnlock.app.ui.screens.FeedbackScreen
import com.learnlock.app.ui.screens.OnboardingScreen
import com.learnlock.app.ui.screens.ParentPinSetupScreen
import com.learnlock.app.ui.screens.ParentPinUnlockScreen
import com.learnlock.app.ui.screens.PermissionsScreen
import com.learnlock.app.ui.screens.SettingsScreen
import com.learnlock.app.ui.screens.StatsScreen
import com.learnlock.app.ui.theme.LearnLockTheme
import com.learnlock.app.ui.viewmodel.MainViewModel
import com.learnlock.app.ui.viewmodel.MainViewModelFactory

/**
 * Главная Activity приложения: навигация по домашнему экрану,
 * онбордингу, настройкам, правам и статистике.
 * Экран задачи живёт в отдельной [com.learnlock.app.lock.LockActivity].
 */
class MainActivity : ComponentActivity() {
    private val openRoute = androidx.compose.runtime.mutableStateOf<String?>(null)
    private val launchGeneration = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openRoute.value = intent.getStringExtra(EXTRA_OPEN)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.rgb(38, 50, 56)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            show(WindowInsetsCompat.Type.statusBars())
        }
        val app = application as LearnLockApp
        setContent {
            LearnLockTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    LearnLockNav(
                        app = app,
                        openRoute = openRoute.value,
                        launchGeneration = launchGeneration.intValue,
                        onOpenRouteConsumed = { openRoute.value = null }
                    )
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1004)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRoute.value = intent.getStringExtra(EXTRA_OPEN)
        launchGeneration.intValue += 1
    }

    companion object {
        const val EXTRA_OPEN = "open_route"
        const val OPEN_SETTINGS = "settings"
        const val OPEN_HELP = "help"
        const val OPEN_STATS = "stats"
    }
}

/** Граф навигации Compose для родительского/настроечного UI. */
@Composable
private fun LearnLockNav(
    app: LearnLockApp,
    openRoute: String?,
    launchGeneration: Int,
    onOpenRouteConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val hostActivity = LocalContext.current as? Activity
    val returnToTask: () -> Unit = {
        // MainActivity открывается поверх LockActivity; закрытие возвращает к текущему заданию.
        if (hostActivity != null) {
            hostActivity.finish()
        } else {
            navController.popBackStack()
        }
    }
    val vm: MainViewModel = viewModel(
        factory = MainViewModelFactory(app, app.container.repository)
    )

    LaunchedEffect(Unit) {
        vm.bootstrap()
    }

    LaunchedEffect(vm.uiState.bootstrapped, openRoute, launchGeneration) {
        if (!vm.uiState.bootstrapped) return@LaunchedEffect
        // Ни восстановленный профиль, ни внешний маршрут не обходят первый запуск.
        if (!vm.uiState.welcomeCompleted) {
            navController.navigate("onboarding") { launchSingleTop = true }
            if (openRoute != null) onOpenRouteConsumed()
            return@LaunchedEffect
        }
        // Маршруты из экрана задания временно подавляют автозапуск новой задачи.
        when (openRoute) {
            MainActivity.OPEN_SETTINGS -> {
                vm.suppressAutoTasks()
                if (vm.uiState.hasParentPin) navController.navigate("settings_pin") else navController.navigate("settings")
                onOpenRouteConsumed()
            }
            MainActivity.OPEN_HELP -> {
                vm.suppressAutoTasks()
                navController.navigate("help")
                onOpenRouteConsumed()
            }
            MainActivity.OPEN_STATS -> {
                vm.suppressAutoTasks()
                navController.navigate("stats")
                onOpenRouteConsumed()
            }
            else -> when {
                vm.uiState.profile.displayName == "Ребёнок" -> navController.navigate("settings") { launchSingleTop = true }
                else -> vm.openTasksIfReady()
            }
        }
    }

    CompositionLocalProvider(LocalWallpaperId provides vm.uiState.profile.wallpaperId) {
    NavHost(navController = navController, startDestination = "launch") {
        // Технический маршрут: приложение сразу переводит пользователя
        // в онбординг, настройки или экран заданий.
        composable("launch") {
            LlBackground(backgroundColor = vm.uiState.profile.backgroundColor) { LlLoadingIndicator() }
        }
        composable("onboarding") {
            BackHandler { hostActivity?.moveTaskToBack(true) }
            OnboardingScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                soundsEnabled = vm.uiState.profile.soundsEnabled,
                vibrationEnabled = vm.uiState.profile.vibrationEnabled,
                hasParentPin = vm.uiState.hasParentPin,
                onContinueToSettings = { pin ->
                    vm.completeWelcome(pin) { existingPin ->
                        navController.navigate(if (existingPin) "settings_pin" else "settings") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("pin_setup") {
            ParentPinSetupScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onSave = { pin ->
                    vm.setPin(pin)
                    navController.navigate("permissions_first") {
                        popUpTo("onboarding")
                    }
                },
                onBack = returnToTask
            )
        }
        composable("change_pin") {
            // Сброс и смена PIN всегда возвращают в настройки, а не в технический launch.
            val returnToSettings: () -> Unit = {
                if (!navController.popBackStack("settings", inclusive = false)) {
                    navController.navigate("settings") {
                        popUpTo("change_pin") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            BackHandler(onBack = returnToSettings)
            ParentPinSetupScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onSave = { pin ->
                    vm.setPin(pin)
                    returnToSettings()
                },
                onBack = returnToSettings,
                allowEmpty = true
            )
        }
        composable("permissions") {
            PermissionsScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onBack = { navController.popBackStack() }
            )
        }
        composable("permissions_first") {
            PermissionsScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onBack = { navController.popBackStack() },
                onContinue = { navController.navigate("settings") { popUpTo("permissions_first") { inclusive = true } } }
            )
        }
        composable("settings_pin") {
            // Обработчик внутри destination имеет приоритет над возвратом NavHost к пустому launch.
            BackHandler(onBack = returnToTask)
            var error by remember { mutableStateOf<String?>(null) }
            ParentPinUnlockScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                error = error,
                onVerify = { pin ->
                    vm.verifySettingsPin(pin) { valid ->
                if (valid.valid) {
                            error = null
                            navController.navigate("settings") { popUpTo("settings_pin") { inclusive = true } }
                        } else {
                    error = if (valid.lockedUntilMillis > System.currentTimeMillis()) {
                        "Слишком много ошибок. Повторите через 30 секунд."
                    } else "Неверный PIN"
                        }
                    }
                },
                onBack = returnToTask
            )
        }
        composable("settings") {
            // Обработчик внутри destination имеет приоритет над возвратом NavHost к пустому launch.
            BackHandler(onBack = returnToTask)
            SettingsScreen(
                profile = vm.uiState.profile,
                wardrobe = vm.uiState.wardrobe,
                wardrobeReady = vm.uiState.wardrobeReady,
                wallpaperBusy = vm.uiState.wallpaperBusy,
                wallpaperError = vm.uiState.wallpaperError,
                onPurchaseWallpaper = { id, onPurchased -> vm.purchaseWallpaper(id, onPurchased) },
                onChangePin = { navController.navigate("change_pin") },
                onOpenPermissions = { profile, plannedLaunch ->
                    vm.saveProfile(profile, plannedLaunch) {
                        navController.navigate("permissions")
                    }
                },
                onResetPin = {
                    vm.clearParentPin()
                    navController.navigate("change_pin") { launchSingleTop = true }
                },
                onSave = { profile, plannedLaunch ->
                    vm.saveProfile(profile, plannedLaunch) {
                        // Родитель открыл настройки поверх задания: возвращаем ту же Activity
                        // и её ViewModel со счётчиками, вместо нового свободного запуска.
                        if (hostActivity?.intent?.getStringExtra(MainActivity.EXTRA_OPEN) == MainActivity.OPEN_SETTINGS) {
                            returnToTask()
                        } else {
                            // После первоначальной настройки открытого задания ещё нет.
                            vm.previewLock()
                        }
                    }
                },
                onBack = returnToTask
            )
        }
        composable("stats") {
            // Обработчик внутри destination имеет приоритет над возвратом NavHost к пустому launch.
            BackHandler(onBack = returnToTask)
            StatsScreen(
                attempts = vm.uiState.attempts,
                learningTimestamps = vm.uiState.learningTimestamps,
                totals = vm.uiState.attemptTotals,
                wardrobe = vm.uiState.wardrobe,
                backgroundColor = vm.uiState.profile.backgroundColor,
                onBack = returnToTask
            )
        }
        composable("help") {
            // Обработчик внутри destination имеет приоритет над возвратом NavHost к пустому launch.
            BackHandler(onBack = returnToTask)
            HelpScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onBack = returnToTask,
                onOpenFeedback = { navController.navigate("feedback") }
            )
        }
        composable("feedback") {
            FeedbackScreen(
                backgroundColor = vm.uiState.profile.backgroundColor,
                onBack = { navController.popBackStack() }
            )
        }
    }
    }
}
