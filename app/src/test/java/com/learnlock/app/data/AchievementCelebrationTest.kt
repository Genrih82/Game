package com.learnlock.app.data

import org.junit.Assert.*
import org.junit.Test

class AchievementCelebrationTest {
    @Test fun pausedDevelopmentSkipsOldLevelNoticesWithoutBlockingLearningAchievements() {
        assertFalse(PET_DEVELOPMENT_ENABLED)
        val queued=listOf("level:cat:2","achievement:pet_three","achievement:first_answer",
            "level:dog:3","achievement:fifty","achievement:pet_five")
        assertEquals(listOf("achievement:first_answer","achievement:fifty"),visibleCelebrations(queued))
        assertEquals(emptyList<String>(),visibleCelebrations(listOf("level:panda:5","invalid")))
    }

    @Test fun albumBadgesGoToStatisticsAndPetLevelsGoToDevelopment() {
        achievements.forEach { item ->
            assertEquals(AchievementDestination.STATISTICS, achievementNotice("achievement:${item.id}")?.destination)
        }
        slimePets.forEach { pet ->
            petStages.filter { it.level > 1 }.forEach { stage ->
                assertEquals(AchievementDestination.PET_DEVELOPMENT, achievementNotice("level:${pet.id}:${stage.level}")?.destination)
            }
        }
    }
    @Test fun firstSuccessStartsAtTenAndIsQueuedOnlyOnce() {
        var state = WardrobeState()
        repeat(9) { state = state.reward("a-$it") }
        assertFalse("first_answer" in state.unlockedAchievements)
        assertFalse("achievement:first_answer" in state.pendingCelebrations)
        state = state.reward("ten")
        assertTrue("first_answer" in state.unlockedAchievements)
        assertEquals(1, state.pendingCelebrations.count { it == "achievement:first_answer" })
        assertEquals(state, state.reward("ten"))
        assertEquals(1, state.reward("eleven").pendingCelebrations.count { it == "achievement:first_answer" })
        assertTrue("level:cat:2" in state.pendingCelebrations)
    }

    @Test fun acknowledgementRemovesOnlyTheDisplayedNoticeAndRetainsEarnedBadge() {
        var state = WardrobeState()
        repeat(10) { state = state.reward("a-$it") }
        val head = state.pendingCelebrations.first()
        assertEquals(state, state.acknowledgeCelebration("missing"))
        val after = state.acknowledgeCelebration(head)
        assertEquals(state.pendingCelebrations.drop(1), after.pendingCelebrations)
        assertEquals(after, after.acknowledgeCelebration(head))
        assertEquals(state.unlockedAchievements, after.unlockedAchievements)
        assertEquals(state.petExperience, after.petExperience)
        assertEquals(state.stars, after.stars)
    }

    @Test fun oldHistoryDoesNotReplayCelebrationsAndOldFirstSuccessUsesNewThreshold() {
        val state = WardrobeState(unlockedAchievements = setOf("first_answer"), totalCorrect = 1)
            .withAchievements()
        assertFalse("first_answer" in state.unlockedAchievements)
        val seeded = state.initializeDevelopment(DevelopmentBaseline(totalCorrect = 100, bestStreak = 10))
        assertTrue(seeded.pendingCelebrations.isEmpty())
        assertTrue("first_answer" in seeded.unlockedAchievements)
        assertFalse("first_ten" in seeded.copy(unlockedAchievements = seeded.unlockedAchievements + "first_ten").withAchievements().unlockedAchievements)
    }

    @Test fun everyQueuedNoticeIsResolvableAndInvalidIdsAreRejected() {
        var state = WardrobeState()
        repeat(100) { state = state.reward("a-$it") }
        state.pendingCelebrations.forEach { assertNotNull(achievementNotice(it)) }
        assertEquals(state.pendingCelebrations.distinct(), state.pendingCelebrations)
        assertEquals(listOf(2,3,4,5), state.pendingCelebrations.filter { it.startsWith("level:") }.map { it.substringAfterLast(':').toInt() })
        for (id in listOf("", "level:cat:1", "level:cat:99", "level:unknown:2", "achievement:missing")) {
            assertNull(achievementNotice(id))
        }
    }
}
