package com.learnlock.app.data

import com.learnlock.taskengine.TaskCategory

enum class AchievementMetric { CORRECT, SUBJECT, WITHOUT_HINTS, STREAK, ACTIVE_DAYS, ACTIVE_DAY_STREAK, PET_LEVEL, PETS, CLOTHES, WALLPAPERS }
data class Achievement(
    val id: String, val title: String, val description: String, val badge: String,
    val metric: AchievementMetric, val target: Int, val subject: TaskCategory? = null
)
val achievements = listOf(
    Achievement("fifty", "Уверенный шаг", "50 верных ответов", "🚀", AchievementMetric.CORRECT, 50),
    Achievement("hundred", "Сто открытий", "100 верных ответов", "🏆", AchievementMetric.CORRECT, 100),
    Achievement("five_hundred", "Большой путь", "500 верных ответов", "🌟", AchievementMetric.CORRECT, 500),
    Achievement("math_50", "Мастер счёта", "50 верных ответов по математике", "🔢", AchievementMetric.SUBJECT, 50, TaskCategory.MATH),
    Achievement("math_100", "Знаток математики", "100 верных ответов по математике", "🧮", AchievementMetric.SUBJECT, 100, TaskCategory.MATH),
    Achievement("math_500", "Гений математики", "500 верных ответов по математике", "🏅", AchievementMetric.SUBJECT, 500, TaskCategory.MATH),
    Achievement("reading_50", "Знаток слов", "50 верных ответов по русскому и чтению", "📚", AchievementMetric.SUBJECT, 50, TaskCategory.READING),
    Achievement("reading_100", "Мастер чтения", "100 верных ответов по русскому и чтению", "📖", AchievementMetric.SUBJECT, 100, TaskCategory.READING),
    Achievement("reading_500", "Властелин слов", "500 верных ответов по русскому и чтению", "🏅", AchievementMetric.SUBJECT, 500, TaskCategory.READING),
    Achievement("logic_50", "Детектив", "50 верных ответов по логике", "🔍", AchievementMetric.SUBJECT, 50, TaskCategory.LOGIC),
    Achievement("logic_100", "Мастер логики", "100 верных ответов по логике", "🧠", AchievementMetric.SUBJECT, 100, TaskCategory.LOGIC),
    Achievement("logic_500", "Гений логики", "500 верных ответов по логике", "🏅", AchievementMetric.SUBJECT, 500, TaskCategory.LOGIC),
    Achievement("english_50", "Hello, world!", "50 верных ответов по английскому", "🌍", AchievementMetric.SUBJECT, 50, TaskCategory.ENGLISH),
    Achievement("english_100", "English pro", "100 верных ответов по английскому", "🗺️", AchievementMetric.SUBJECT, 100, TaskCategory.ENGLISH),
    Achievement("english_500", "English master", "500 верных ответов по английскому", "🏅", AchievementMetric.SUBJECT, 500, TaskCategory.ENGLISH),
    Achievement("independent", "Я могу сам", "10 верных ответов без подсказки", "💡", AchievementMetric.WITHOUT_HINTS, 10),
    Achievement("streak_five", "Отличная серия", "5 верных ответов подряд", "🔥", AchievementMetric.STREAK, 5),
    Achievement("streak_ten", "В ударе", "10 верных ответов подряд", "⚡", AchievementMetric.STREAK, 10),
    Achievement("streak_fifty", "Не остановить!", "50 верных ответов подряд", "🔥", AchievementMetric.STREAK, 50),
    Achievement("streak_hundred", "Невероятная серия", "100 верных ответов подряд", "⚡", AchievementMetric.STREAK, 100),
    Achievement("streak_two_fifty", "Легендарная серия", "250 верных ответов подряд", "💫", AchievementMetric.STREAK, 250),
    Achievement("first_study_day", "День стараний", "Выполнить больше 10 заданий за день", "✅", AchievementMetric.ACTIVE_DAYS, 1),
    Achievement("study_week", "Неделя стараний", "Выполнять больше 10 заданий 7 дней подряд", "🔥", AchievementMetric.ACTIVE_DAY_STREAK, 7),
    Achievement("study_month", "Месяц занятий", "Выполнять больше 10 заданий 30 дней подряд", "🗓️", AchievementMetric.ACTIVE_DAY_STREAK, 30),
    Achievement("study_half_year", "Полгода в деле", "Выполнять больше 10 заданий 183 дня подряд", "📅", AchievementMetric.ACTIVE_DAY_STREAK, 183),
    Achievement("study_year", "Год открытий", "Выполнять больше 10 заданий 365 дней подряд", "🏅", AchievementMetric.ACTIVE_DAY_STREAK, 365),
    Achievement("pet_three", "Верные друзья", "Развить любого питомца до 3 уровня", "🐾", AchievementMetric.PET_LEVEL, 3),
    Achievement("pet_five", "Лучшие друзья", "Развить любого питомца до 5 уровня", "💖", AchievementMetric.PET_LEVEL, 5),
    Achievement("pets_three", "Дружная компания", "Собрать 3 питомцев", "🐶", AchievementMetric.PETS, 3),
    Achievement("outfits_five", "Модная коллекция", "Купить 5 вещей", "👕", AchievementMetric.CLOTHES, 5),
    Achievement("wallpapers_three", "Мой мир", "Собрать 3 картинки фона", "🎨", AchievementMetric.WALLPAPERS, 3)
)

fun achievementValue(
    state: WardrobeState,
    achievement: Achievement,
    activeDays: Int = 0,
    longestStudyStreak: Int = 0
): Int = when (achievement.metric) {
    AchievementMetric.CORRECT -> state.totalCorrect
    AchievementMetric.SUBJECT -> achievement.subject?.let { state.correctBySubject[it] } ?: 0
    AchievementMetric.WITHOUT_HINTS -> state.correctWithoutHints
    AchievementMetric.STREAK -> state.bestCorrectStreak
    AchievementMetric.ACTIVE_DAYS -> activeDays
    AchievementMetric.ACTIVE_DAY_STREAK -> longestStudyStreak
    AchievementMetric.PET_LEVEL -> state.petExperience.values.maxOfOrNull { petStage(it).level } ?: 1
    AchievementMetric.PETS -> state.ownedPets.count { id -> slimePets.any { it.id == id } }
    AchievementMetric.CLOTHES -> state.owned.count { id -> kittenAccessories.any { it.id == id } }
    AchievementMetric.WALLPAPERS -> state.ownedWallpapers.count { id -> id != "plain" && wallpaperOffers.any { it.id == id } }
}

/** Полученный значок остаётся навсегда, даже если позже сменились вещи, фон или питомец. */
fun WardrobeState.withAchievements(): WardrobeState {
    val earned = achievements.filter { achievementValue(this, it) >= it.target }.map { it.id }
    // Удаляем идентификаторы достижений, которых больше нет в альбоме.
    val currentIds = achievements.mapTo(mutableSetOf()) { it.id }
    val retained = unlockedAchievements.intersect(currentIds)
    return copy(unlockedAchievements = retained + earned)
}

enum class AchievementDestination { STATISTICS, PET_DEVELOPMENT }
data class AchievementNotice(
    val id: String, val title: String, val description: String, val badge: String,
    val destination: AchievementDestination = AchievementDestination.STATISTICS
)

fun achievementNotice(id: String): AchievementNotice? {
    if (id.startsWith("achievement:")) {
        val item = achievements.find { it.id == id.removePrefix("achievement:") } ?: return null
        return AchievementNotice(id, item.title, item.description, item.badge)
    }
    val parts = id.split(':')
    if (parts.size != 3 || parts[0] != "level") return null
    val pet = slimePets.find { it.id == parts[1] } ?: return null
    val stage = petStages.find { it.level == parts[2].toIntOrNull() && it.level > 1 } ?: return null
    return AchievementNotice(id, "Новый уровень ${stage.level}!", "${pet.name}: ${stage.title}", "🐾",
        AchievementDestination.PET_DEVELOPMENT)
}

/** Только новые события попадают в очередь. Исторические награды при обновлении не показываются повторно. */
fun WardrobeState.queueNewAchievements(before: WardrobeState): WardrobeState {
    val badges = achievements.filter { it.id in unlockedAchievements && it.id !in before.unlockedAchievements }
        .map { "achievement:${it.id}" }
    val levels = slimePets.flatMap { pet ->
        val old = petStage(before.petExperience[pet.id] ?: 0).level
        val current = petStage(petExperience[pet.id] ?: 0).level
        petStages.filter { it.level in (old + 1)..current }.map { "level:${pet.id}:${it.level}" }
    }
    return copy(pendingCelebrations = (pendingCelebrations + badges + levels).distinct())
}

/** При паузе развития убираем и старые уведомления из головы очереди, чтобы они не блокировали ответы. */
internal fun visibleCelebrations(ids: List<String>): List<String> = ids.filter { id ->
    achievementNotice(id) != null && (PET_DEVELOPMENT_ENABLED ||
        !id.startsWith("level:") && achievements.none {
            id == "achievement:${it.id}" && it.metric == AchievementMetric.PET_LEVEL
        })
}.distinct()
