package com.learnlock.app.data

import com.learnlock.taskengine.TaskCategory

/** Развитие и новые движения открываются по мере дружбы с выбранным питомцем. */
internal const val PET_DEVELOPMENT_ENABLED = true

/** Опыт питомца независим от кошелька: покупки и ошибки не понижают уровень. */
data class PetStage(val level: Int, val requiredXp: Int, val title: String)
val petStages = listOf(
    PetStage(1, 0, "Знакомимся"), PetStage(2, 1, "Друзья"),
    PetStage(3, 2, "Напарники"), PetStage(4, 3, "Команда"),
    PetStage(5, 4, "Лучшие друзья")
)
fun petStage(xp: Int): PetStage = petStages.last { xp.coerceAtLeast(0) >= it.requiredXp }
fun nextPetStage(xp: Int): PetStage? = petStages.firstOrNull { xp.coerceAtLeast(0) < it.requiredXp }

enum class PetTrick(val title: String, val requiredLevel: Int) {
    BLINK("Поморгать", 2), VOICE("Голос", 3), DANCE("Танец", 4), HEAD_SHAKE("Помахать головой", 5)
}
fun learnedPetTricks(xp: Int): List<PetTrick> =
    if (xp <= 0) emptyList() else PetTrick.entries.filter { it.requiredLevel <= petStage(xp).level }

/** История даёт общие достижения; прошлый опыт нельзя приписать питомцу, который тогда не записывался. */
data class DevelopmentBaseline(
    val totalCorrect: Int = 0,
    val withoutHints: Int = 0,
    val correctBySubject: Map<TaskCategory, Int> = emptyMap(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
) {
    companion object {
        fun fromAttempts(attempts: List<TaskAttemptEntity>): DevelopmentBaseline {
            val answers = attempts.filterNot { it.usedParentUnlock }
                .sortedWith(compareBy<TaskAttemptEntity> { it.timestampMillis }.thenBy { it.id })
            var streak = 0
            var best = 0
            for (answer in answers) {
                streak = if (answer.correct) streak + 1 else 0
                best = maxOf(best, streak)
            }
            val correct = answers.filter { it.correct }
            return DevelopmentBaseline(
                totalCorrect = correct.size,
                withoutHints = correct.count { !it.usedHint },
                correctBySubject = TaskCategory.entries.associateWith { category -> correct.count { it.category == category.name } },
                currentStreak = streak,
                bestStreak = best
            )
        }
    }
}

internal fun Int.incrementSafely(): Int = (toLong().coerceAtLeast(0) + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
