package com.learnlock.app.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.learnlock.app.data.ChildProfileEntity
import com.learnlock.app.data.LearnLockRepository
import com.learnlock.app.lock.LockController
import com.learnlock.app.ui.feedback.AnswerEncouragement
import com.learnlock.taskengine.Task
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import com.learnlock.app.data.WardrobeStore
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.kittenAccessories
import com.learnlock.app.data.slimePets

/** Состояние экрана задачи ([com.learnlock.app.ui.screens.LockTaskScreen]). */
data class LockUiState(
    val loading: Boolean = true,
    val profile: ChildProfileEntity = ChildProfileEntity(),
    val task: Task? = null,
    val feedback: String? = null,
    /** Результат именно ответа: null для подсказок, PIN и перехода к следующему заданию. */
    val answerCorrect: Boolean? = null,
    val hintVisible: Boolean = false,
    val hintUsed: Boolean = false,
    /** Сколько ступеней подсказки уже открыто (0 — ни одной). */
    val hintLevel: Int = 0,
    /** Текст текущей (последней открытой) ступени. */
    val currentHint: String? = null,
    /** Пауза после ошибки, сек. */
    val cooldownSeconds: Int = 0,
    val showParentPin: Boolean = false,
    val checkingAnswer: Boolean = false,
    val hasParentPin: Boolean = false,
    val unlocked: Boolean = false,
    val tasksSolved: Int = 0,
    val tasksRequired: Int = 1,
    /** Запуск с ярлыка: без лимита и без закрытия после серии. */
    val unlimited: Boolean = false,
    val sessionCorrect: Int = 0,
    val sessionWrong: Int = 0,
    val wardrobe: WardrobeState = WardrobeState(),
    val wardrobeReady: Boolean = false,
    val wardrobeBusy: Boolean = false,
    val wardrobeError: String? = null,
    val wardrobeOpen: Boolean = false,
    val seriesCompleted: Boolean = false
)

/**
 * ViewModel экрана блокировки: загрузка задачи, проверка ответа,
 * подсказка и parent unlock.
 */
class LockViewModel(
    private val application: Application,
    private val repository: LearnLockRepository
) : ViewModel() {
    var uiState by mutableStateOf(LockUiState())
        private set

    private val wardrobeStore = WardrobeStore(application)
    private var answerInFlight = false
    private val encouragement = AnswerEncouragement()
    private val answerSounds = com.learnlock.app.ui.sound.AnswerSounds(application)
    private val answerSpeech = com.learnlock.app.ui.sound.AnswerSpeech(application)
    private val answerVoiceSettings = com.learnlock.app.data.AnswerVoiceSettings(application)
    private var answerVoiceActive = false
    private var lastCelebratedId: String? = null

    init {
        // Настройки звука/вибрации применяются после возврата, не сбрасывая текущую задачу.
        viewModelScope.launch {
            repository.observeProfile().collectLatest { profile ->
                if (profile != null) {
                    uiState = uiState.copy(profile = profile)
                    if (!profile.soundsEnabled) { answerSpeech.stop(); answerSounds.stop() }
                }
            }
        }
        viewModelScope.launch {
            wardrobeStore.state.collectLatest {
                uiState = uiState.copy(wardrobe = it, wardrobeReady = true)
            }
        }
    }

    fun openWardrobe() {
        if (uiState.wardrobeReady && (uiState.unlimited || uiState.seriesCompleted)) {
            uiState = uiState.copy(wardrobeOpen = true, wardrobeError = null)
        }
    }

    fun closeWardrobe() {
        uiState = uiState.copy(wardrobeOpen = false)
    }

    fun renamePet(petId: String, name: String) {
        if (!uiState.wardrobeOpen || uiState.wardrobeBusy || !uiState.wardrobeReady) return
        uiState = uiState.copy(wardrobeBusy = true, wardrobeError = null)
        viewModelScope.launch {
            try {
                wardrobeStore.rename(petId, name)
                uiState = uiState.copy(wardrobe = wardrobeStore.state.first())
            } catch (_: java.io.IOException) {
                uiState = uiState.copy(wardrobeError = "Не удалось сохранить кличку. Попробуйте ещё раз.")
            } finally {
                uiState = uiState.copy(wardrobeBusy = false)
            }
        }
    }

    fun setPetColor(petId: String, colorId: String) {
        if (!uiState.wardrobeOpen || uiState.wardrobeBusy || !uiState.wardrobeReady) return
        uiState = uiState.copy(wardrobeBusy = true, wardrobeError = null)
        viewModelScope.launch {
            try {
                wardrobeStore.recolor(petId, colorId)
                uiState = uiState.copy(wardrobe = wardrobeStore.state.first())
            } catch (_: java.io.IOException) {
                uiState = uiState.copy(wardrobeError = "Не удалось сохранить цвет. Попробуйте ещё раз.")
            } finally {
                uiState = uiState.copy(wardrobeBusy = false)
            }
        }
    }

    fun selectPet(id: String) {
        if (!uiState.wardrobeOpen || uiState.wardrobeBusy || !uiState.wardrobeReady || slimePets.none { it.id == id }) return
        uiState = uiState.copy(wardrobeBusy = true, wardrobeError = null)
        viewModelScope.launch {
            try {
                wardrobeStore.acquirePet(id)
                uiState = uiState.copy(wardrobe = wardrobeStore.state.first())
            } catch (_: java.io.IOException) {
                uiState = uiState.copy(wardrobeError = "Не удалось сохранить. Попробуйте ещё раз.")
            } finally {
                uiState = uiState.copy(wardrobeBusy = false)
            }
        }
    }

    fun selectAccessory(id: String) {
        if (!uiState.wardrobeOpen || uiState.wardrobeBusy || !uiState.wardrobeReady) return
        val item = kittenAccessories.find { it.id == id } ?: return
        uiState = uiState.copy(wardrobeBusy = true, wardrobeError = null)
        viewModelScope.launch {
            try {
                if (uiState.wardrobe.equipped[item.slot] == id) wardrobeStore.remove(item.slot)
                else wardrobeStore.acquire(id)
                uiState = uiState.copy(wardrobe = wardrobeStore.state.first())
            } catch (_: java.io.IOException) {
                uiState = uiState.copy(wardrobeError = "Не удалось сохранить. Попробуйте ещё раз.")
            } finally {
                uiState = uiState.copy(wardrobeBusy = false)
            }
        }
    }


    fun setAnswerVoiceActive(active: Boolean) {
        answerVoiceActive = active
        if (!active) { answerSpeech.stop(); answerSounds.stop() }
    }

    fun celebrationShown(id: String) {
        if (!answerVoiceActive || uiState.wardrobe.pendingCelebrations.firstOrNull() != id || lastCelebratedId == id) return
        lastCelebratedId = id
        answerSpeech.stop()
        if (uiState.profile.soundsEnabled) answerSounds.playAchievement()
    }

    fun collectCelebration(id: String) {
        viewModelScope.launch {
            try {
                wardrobeStore.acknowledgeCelebration(id)
            } catch (_: java.io.IOException) {
                // Очередь остаётся на месте: эмблема снова станет доступна для повторного нажатия.
            }
        }
    }

    override fun onCleared() {
        answerSounds.release()
        answerSpeech.release()
        super.onCleared()
    }

    /**
     * Загружает задачу.
     * @param unlimited запуск с ярлыка: лимит заданий не действует и телефон сам не разблокируется
     */
    fun load(unlimited: Boolean = false) {
        viewModelScope.launch {
            val profile = repository.getProfileOrDefault()
            wardrobeStore.initializeDevelopment { repository.developmentBaseline() }
            val hasParentPin = repository.hasParentPin()
            val session = repository.observeSession().first()
            if (!unlimited && repository.isSessionActive()) {
                uiState = uiState.copy(loading = false, unlocked = true, profile = profile, hasParentPin = hasParentPin, unlimited = false)
                return@launch
            }
            val task = repository.nextTask()
            LockController.onSessionActive(blocking = !unlimited)
            uiState = uiState.copy(
                loading = false,
                unlocked = false,
                seriesCompleted = false,
                wardrobeOpen = false,
                unlimited = unlimited,
                profile = profile,
                hasParentPin = hasParentPin,
                tasksSolved = if (unlimited) 0 else session.tasksSolved,
                tasksRequired = profile.tasksToUnlock.coerceAtLeast(1),
                sessionCorrect = 0,
                sessionWrong = 0,
                task = task,
                feedback = null,
                answerCorrect = null
            )
        }
    }

    /**
     * Открывает следующую ступень подсказки (если разрешено в профиле).
     * Можно нажать несколько раз, пока есть непросмотренные ступени.
     */
    fun useHint() {
        if (uiState.checkingAnswer) return
        val task = uiState.task ?: return
        val steps = task.hintSteps()
        if (!uiState.profile.hintsEnabled) return
        if (uiState.hintLevel >= steps.size) {
            if (steps.isEmpty() && !uiState.hintUsed) {
                uiState = uiState.copy(
                    hintUsed = true,
                    hintVisible = true,
                    feedback = "Подумай ещё", answerCorrect = null
                )
            }
            return
        }
        val nextLevel = uiState.hintLevel + 1
        uiState = uiState.copy(
            hintUsed = true,
            hintVisible = true,
            hintLevel = nextLevel,
            currentHint = steps[nextLevel - 1],
            feedback = null,
            answerCorrect = null
        )
    }

    /**
     * Проверяет ответ. Пока первая проверка не записана, повторный вызов игнорируется.
     * При наборе tasksToUnlock сначала пишет следующий запуск, затем ставит alarm.
     */
    fun submitAnswer(raw: String) {
        val task = uiState.task ?: return
        if (answerInFlight || uiState.cooldownSeconds > 0 || uiState.unlocked || uiState.wardrobe.pendingCelebrations.isNotEmpty()) return
        answerInFlight = true
        // Идентификатор именно попытки: движок может выдать тот же пример повторно.
        val rewardId = java.util.UUID.randomUUID().toString()
        uiState = uiState.copy(checkingAnswer = true)
        viewModelScope.launch {
            try {
                val correctAnswer = task.matches(raw)
                // Текст выбирается один раз: подпись и голос совпадают, реакция питомца зависит от answerCorrect.
                val feedbackText = encouragement.next(correctAnswer)
                val voiceStyle = answerVoiceSettings.style.first()
                // Произносим ту же фразу, что показываем. Если голос недоступен, остаётся мелодия.
                if (repository.getProfileOrDefault().soundsEnabled && answerVoiceActive) {
                    if (!answerSpeech.speak(feedbackText, voiceStyle)) answerSounds.play(correctAnswer)
                } else {
                    answerSpeech.stop()
                }
                if (correctAnswer) {
                    if (uiState.unlimited) {
                        repository.recordPracticeAttempt(task, correct = true, usedHint = uiState.hintUsed, userAnswer = raw)
                        // Один вызов на успешную попытку; сам кошелёк выдаёт звезду только на пятом ответе.
                        wardrobeStore.reward(rewardId, task.category, uiState.hintUsed)
                        val earnedWardrobe = wardrobeStore.state.first()
                        val correct = uiState.sessionCorrect + 1
                        uiState = uiState.copy(
                            wardrobe = earnedWardrobe,
                            sessionCorrect = correct,
                            feedback = feedbackText,
                            answerCorrect = true
                        )
                        delay(1000)
                        if (uiState.unlocked) return@launch
                        uiState = uiState.copy(
                            sessionCorrect = correct,
                            task = repository.nextTask(),
                            hintVisible = false,
                            hintUsed = false,
                            hintLevel = 0,
                            currentHint = null,
                            feedback = null,
                            answerCorrect = null
                        )
                    } else {
                        val solved = repository.onCorrectAnswer(task, uiState.hintUsed, raw)
                        // Один вызов на успешную попытку; сам кошелёк выдаёт звезду только на пятом ответе.
                        wardrobeStore.reward(rewardId, task.category, uiState.hintUsed)
                        val earnedWardrobe = wardrobeStore.state.first()
                        val completed = solved >= uiState.tasksRequired
                        uiState = uiState.copy(
                            wardrobe = earnedWardrobe,
                            tasksSolved = solved,
                            feedback = feedbackText,
                            answerCorrect = true
                        )
                        delay(1000)
                        if (uiState.unlocked) return@launch
                        if (completed) {
                            repository.scheduleNextLaunch(uiState.profile, resetProgress = true)
                            LockController.scheduleNextLaunch(application)
                            uiState = uiState.copy(unlocked = true, seriesCompleted = true, tasksSolved = solved, feedback = "Все задания решены. Телефон разблокирован.", answerCorrect = null)
                        } else {
                            uiState = uiState.copy(
                                tasksSolved = solved,
                                task = repository.nextTask(),
                                hintVisible = false,
                                hintUsed = false,
                                hintLevel = 0,
                                currentHint = null,
                                feedback = null,
                                answerCorrect = null
                            )
                        }
                    }
                } else {
                    wardrobeStore.recordIncorrect()
                    if (uiState.unlimited) {
                        repository.recordPracticeAttempt(task, correct = false, usedHint = uiState.hintUsed, userAnswer = raw)
                        uiState = uiState.copy(sessionWrong = uiState.sessionWrong + 1, feedback = feedbackText, answerCorrect = false)
                    } else {
                        repository.onWrongAnswer(task, uiState.hintUsed, raw)
                        uiState = uiState.copy(feedback = feedbackText, answerCorrect = false)
                    }
                    uiState = uiState.copy(cooldownSeconds = 1)
                    delay(1000)
                    val refreshed = repository.nextTask()
                    uiState = uiState.copy(
                        task = refreshed,
                        // Сообщение об ошибке относится только к предыдущему заданию.
                        feedback = null,
                        answerCorrect = null,
                        hintVisible = false,
                        hintUsed = false,
                        hintLevel = 0,
                        currentHint = null,
                        cooldownSeconds = 0
                    )
                }
            } finally {
                answerInFlight = false
                uiState = uiState.copy(checkingAnswer = false)
            }
        }
    }

    /** Emergency unlock родительским PIN. Срок уже записан в [LearnLockRepository.unlockWithParentPin]. */
    fun parentUnlock(pin: String) {
        viewModelScope.launch {
            val hasPin = repository.hasParentPin()
            val ok = if (hasPin) {
                repository.unlockWithParentPin(pin)
            } else {
                // При отсутствии родительского PIN кнопка разблокировки остаётся доступной.
                // Следующий запуск всё равно планируется по обычному интервалу.
                repository.scheduleNextLaunch(uiState.profile, resetProgress = true)
                true
            }
            if (ok) LockController.scheduleNextLaunch(application)
            uiState = if (ok) {
                uiState.copy(
                    unlocked = true,
                    seriesCompleted = false,
                    feedback = "Разблокировано родителем",
                    answerCorrect = null,
                    showParentPin = false
                )
            } else {
                uiState.copy(feedback = "Неверный PIN", answerCorrect = null)
            }
        }
    }

    fun toggleParentPin(show: Boolean) {
        uiState = uiState.copy(showParentPin = show)
    }
}

/** Фабрика [LockViewModel] с инъекцией репозитория. */
class LockViewModelFactory(
    private val application: Application,
    private val repository: LearnLockRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LockViewModel::class.java)) {
            return LockViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel ${modelClass.name}")
    }
}
