package com.learnlock.app.ui.viewmodel

import com.learnlock.app.data.InstallationWelcomeStore
import com.learnlock.app.data.WardrobeStore
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.wallpaperOffers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.learnlock.app.data.ChildProfileEntity
import com.learnlock.app.data.LearnLockRepository
import com.learnlock.app.data.SessionState
import com.learnlock.app.data.TaskAttemptEntity
import com.learnlock.app.data.AttemptTotals
import com.learnlock.app.data.ParentPinVerification
import com.learnlock.app.lock.LockController
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Состояние главного потока: профиль, сессия, статистика, флаг PIN. */
data class MainUiState(
    val welcomeCompleted: Boolean = false,
    val profile: ChildProfileEntity = ChildProfileEntity(),
    val session: SessionState = SessionState(),
    val hasParentPin: Boolean = false,
    val attempts: List<TaskAttemptEntity> = emptyList(),
    val learningTimestamps: List<Long> = emptyList(),
    val attemptTotals: AttemptTotals = AttemptTotals(),
    val bootstrapped: Boolean = false,
    /** true после чтения строки профиля из Room, до этого сохранять профиль нельзя. */
    val profileLoaded: Boolean = false,
    val wardrobe: WardrobeState = WardrobeState(),
    val wardrobeReady: Boolean = false,
    val wallpaperBusy: Boolean = false,
    val wallpaperError: String? = null
)

/**
 * ViewModel главного Activity: онбординг, настройки, вкл/выкл мониторинга,
 * preview задачи и завершение сессии.
 */
class MainViewModel(
    application: Application,
    private val repository: LearnLockRepository
) : AndroidViewModel(application) {
    var uiState by mutableStateOf(MainUiState())
        private set

    private val wardrobeStore = WardrobeStore(application)
    private var tasksOpened = false
    private var welcomeSaving = false
    private val welcomeStore = InstallationWelcomeStore(application.noBackupFilesDir)

    /** Инициализация дефолтов и подписка на потоки профиля/сессии/статистики. */
    fun bootstrap() {
        viewModelScope.launch {
            repository.ensureDefaults()
            val profile = repository.getProfileOrDefault()
            // Один раз сохраняем право на уже выбранный фон при переходе с бесплатного тестового каталога.
            wardrobeStore.initializeWallpaperPurchases(profile.wallpaperId)
            wardrobeStore.initializeDevelopment { repository.developmentBaseline() }
            val welcomeCompleted = withContext(Dispatchers.IO) { welcomeStore.isCompleted() }
            uiState = uiState.copy(
                welcomeCompleted = welcomeCompleted,
                profile = profile,
                profileLoaded = true,
                hasParentPin = repository.hasParentPin(),
                bootstrapped = true
            )
            LockController.scheduleNextLaunch(getApplication())
            launch {
                wardrobeStore.state.collectLatest { wardrobe ->
                    uiState = uiState.copy(wardrobe = wardrobe, wardrobeReady = true)
                }
            }
            launch {
                repository.observeProfile().collectLatest { loaded ->
                    if (loaded != null) uiState = uiState.copy(profile = loaded, profileLoaded = true)
                }
            }
            launch {
                repository.observeSession().collectLatest { session ->
                    uiState = uiState.copy(session = session)
                }
            }
            launch {
                repository.observeStats(7).collectLatest { attempts ->
                    uiState = uiState.copy(attempts = attempts)
                }
            }
            launch {
                repository.observeLearningTimestamps().collectLatest { timestamps ->
                    uiState = uiState.copy(learningTimestamps = timestamps)
                }
            }
            launch {
                repository.observeAttemptTotals().collectLatest { totals ->
                    uiState = uiState.copy(attemptTotals = totals)
                }
            }
        }
    }

    /** PIN сохраняется до перехода в настройки; маркер не восстанавливается из backup. */
    fun completeWelcome(pin: String, onCompleted: (Boolean) -> Unit) {
        if (welcomeSaving) return
        welcomeSaving = true
        viewModelScope.launch {
            try {
                // Повторное приветствие после обновления/восстановления не сбрасывает старый PIN.
                val existingPin = repository.hasParentPin()
                if (!existingPin && pin.isNotBlank()) repository.setParentPin(pin)
                LockController.holdForParent()
                withContext(Dispatchers.IO) { welcomeStore.markCompleted() }
                uiState = uiState.copy(welcomeCompleted = true, hasParentPin = repository.hasParentPin())
                onCompleted(existingPin)
            } finally {
                welcomeSaving = false
            }
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            // Пустой PIN означает явное отключение родительской защиты.
            if (pin.isBlank()) {
                repository.clearParentPin()
                uiState = uiState.copy(hasParentPin = false)
            } else {
                repository.setParentPin(pin)
                uiState = uiState.copy(hasParentPin = true)
            }
        }
    }


    fun verifySettingsPin(pin: String, onResult: (ParentPinVerification) -> Unit) {
        viewModelScope.launch {
            onResult(repository.verifyParentPin(pin))
        }
    }

    fun clearParentPin() {
        viewModelScope.launch {
            repository.clearParentPin()
            uiState = uiState.copy(hasParentPin = false)
        }
    }

    /** Покупка фона за общий баланс; повторное нажатие не создаёт вторую транзакцию. */
    fun purchaseWallpaper(id: String, onPurchased: () -> Unit) {
        if (uiState.wallpaperBusy || !uiState.wardrobeReady || wallpaperOffers.none { it.id == id }) return
        uiState = uiState.copy(wallpaperBusy = true, wallpaperError = null)
        viewModelScope.launch {
            try {
                // Списание выполняет DataStore, а UI лишь сообщает выбранный идентификатор товара.
                val acquired = wardrobeStore.acquireWallpaper(id)
                uiState = uiState.copy(wardrobe = wardrobeStore.state.first())
                if (acquired) onPurchased()
                else uiState = uiState.copy(wallpaperError = "Недостаточно звёзд для покупки фона.")
            } catch (_: java.io.IOException) {
                uiState = uiState.copy(wallpaperError = "Не удалось сохранить покупку. Попробуйте ещё раз.")
            } finally {
                uiState = uiState.copy(wallpaperBusy = false)
            }
        }
    }

    /**
     * Сохраняет профиль и синхронизирует мониторинг с [ChildProfileEntity.lockEnabled].
     * При сохранении настроек записывает рассчитанный и показанный пользователю срок.
     * Выключение блокировки alarm снимает и новый срок не ставит.
     */
    fun saveProfile(profile: ChildProfileEntity, plannedLaunchAtMillis: Long? = null, onSaved: () -> Unit = {}) {
        if (!uiState.profileLoaded) return
        val before = uiState.profile
        viewModelScope.launch {
            // Право на фон проверяется по сохранённым покупкам, а не по состоянию кнопки.
            val wallet = wardrobeStore.state.first()
            val allowedId = profile.wallpaperId.takeIf { id ->
                wallpaperOffers.any { it.id == id } &&
                    (com.learnlock.app.BuildConfig.WARDROBE_FREE_TESTING || id in wallet.ownedWallpapers)
            } ?: "plain"
            val stored = repository.saveProfile(profile.copy(wallpaperId = allowedId))
            if (!stored.lockEnabled) {
                LockController.cancelScheduledLaunch(getApplication())
                LockController.stopMonitoring(getApplication())
                onSaved()
                return@launch
            }
            repository.scheduleNextLaunchAfterProfileEdit(before, stored, plannedLaunchAtMillis)
            LockController.startMonitoring(getApplication())
            LockController.scheduleNextLaunch(getApplication())
            onSaved()
        }
    }

    fun setLockEnabled(enabled: Boolean) {
        if (!uiState.profileLoaded) return
        saveProfile(uiState.profile.copy(lockEnabled = enabled))
    }

    /**
     * После настройки открывает окно заданий.
     * Если срок блокировки уже наступил — с лимитом из настроек, иначе свободный запуск с ярлыка.
     */
    fun suppressAutoTasks() {
        tasksOpened = true
    }

    fun openTasksIfReady() {
        if (tasksOpened || !uiState.bootstrapped || !uiState.welcomeCompleted) return
        tasksOpened = true
        viewModelScope.launch {
            val scheduled = repository.shouldPresentLock()
            LockController.presentLock(getApplication(), unlimited = !scheduled)
        }
    }

    /** Открывает свободный экран заданий без лимита. */
    fun previewLock() {
        if (!uiState.welcomeCompleted) return
        LockController.presentLock(getApplication(), unlimited = true)
    }

    fun endSession() {
        viewModelScope.launch { repository.endSessionNow() }
    }
}

class MainViewModelFactory(
    private val application: Application,
    private val repository: LearnLockRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
