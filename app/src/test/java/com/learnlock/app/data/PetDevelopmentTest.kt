package com.learnlock.app.data

import com.learnlock.taskengine.TaskCategory
import org.junit.Assert.*
import org.junit.Test

class PetDevelopmentTest {
    @Test fun eachPetKeepsIndependentExperienceAcrossSwitchesAndPurchases() {
        val dog = slimePets.first { it.id == "dog" }
        var state = WardrobeState(stars = 100).acquirePet(dog)
        state = state.reward("dog-1", TaskCategory.MATH)
            .acquirePet(slimePets.first { it.id == "cat" })
            .reward("cat-1", TaskCategory.READING)
        assertEquals(1, state.petExperience["dog"])
        assertEquals(1, state.petExperience["cat"])
        val before = state.petExperience
        state = state.acquire(kittenAccessories.first()).acquireWallpaper(wallpaperOffers.first { it.id == "stitch" })
        assertEquals(before, state.petExperience)
        assertEquals(1, state.correctBySubject[TaskCategory.MATH])
        assertEquals(1, state.correctBySubject[TaskCategory.READING])
    }

    @Test fun stagesAndTricksUnlockAtBoundaries() {
        assertEquals(1, petStage(-1).level)
        assertEquals(1, petStage(9).level)
        assertEquals(2, petStage(10).level)
        assertEquals(3, petStage(25).level)
        assertEquals(4, petStage(50).level)
        assertEquals(5, petStage(100).level)
        assertNull(nextPetStage(100))
        assertTrue(learnedPetTricks(0).isEmpty())
        assertEquals(listOf(PetTrick.WAVE), learnedPetTricks(10))
        assertEquals(PetTrick.entries.toList(), learnedPetTricks(50))
    }

    @Test fun wrongAnswersOnlyResetCurrentSeriesAndNeverRemoveBadgesOrExperience() {
        var state = WardrobeState()
        repeat(10) { state = state.reward("answer-$it", TaskCategory.MATH) }
        assertTrue("streak_ten" in state.unlockedAchievements)
        val wrong = state.recordIncorrect()
        assertEquals(0, wrong.currentCorrectStreak)
        assertEquals(10, wrong.bestCorrectStreak)
        assertEquals(state.stars, wrong.stars)
        assertEquals(state.petExperience, wrong.petExperience)
        assertEquals(state.unlockedAchievements, wrong.unlockedAchievements)
        assertEquals(state.correctTowardsStar, wrong.correctTowardsStar)
    }

    @Test fun duplicateRewardDoesNotDuplicateExperienceOrAchievements() {
        val state = WardrobeState().reward("one", TaskCategory.MATH)
        assertEquals(state, state.reward("one", TaskCategory.MATH))
        assertEquals(1, state.totalCorrect)
        assertEquals(1, state.petExperience["cat"])
        assertFalse("first_answer" in state.unlockedAchievements)
    }

    @Test fun subjectAndHintlessAchievementsUseTheCorrectCounters() {
        var state = WardrobeState()
        repeat(25) { state = state.reward("hint-$it", TaskCategory.MATH, usedHint = true) }
        assertTrue("math" in state.unlockedAchievements)
        assertFalse("reading" in state.unlockedAchievements)
        assertFalse("independent" in state.unlockedAchievements)
        repeat(10) { state = state.reward("solo-$it", TaskCategory.READING) }
        assertTrue("independent" in state.unlockedAchievements)
        assertEquals(10, state.correctWithoutHints)
    }

    @Test fun historicalSeedIsAppliedOnceAndDoesNotInventPetExperienceOrStars() {
        val baseline = DevelopmentBaseline(totalCorrect = 100, withoutHints = 20,
            correctBySubject = mapOf(TaskCategory.READING to 25), bestStreak = 10)
        val state = WardrobeState(stars = 7).initializeDevelopment(baseline)
        assertEquals(7, state.stars)
        assertTrue(state.petExperience.isEmpty())
        assertTrue(state.unlockedAchievements.containsAll(listOf("hundred", "reading", "independent", "streak_ten")))
        assertEquals(state, state.initializeDevelopment(DevelopmentBaseline(totalCorrect = 999)))
        assertEquals(101, state.reward("new").totalCorrect)
    }

    @Test fun historicalParentUnlocksAreExcludedAndPracticeCounts() {
        fun attempt(time: Long, correct: Boolean, parent: Boolean = false) = TaskAttemptEntity(
            timestampMillis = time, category = "MATH", correct = correct, usedHint = false,
            usedParentUnlock = parent, difficultyLevel = 1, practice = true)
        val baseline = DevelopmentBaseline.fromAttempts(listOf(
            attempt(4, true), attempt(3, false), attempt(2, true, true), attempt(1, true)))
        assertEquals(2, baseline.totalCorrect)
        assertEquals(2, baseline.withoutHints)
        assertEquals(1, baseline.currentStreak)
        assertEquals(1, baseline.bestStreak)
    }

    @Test fun collectionAchievementsArePermanentAndCounterCannotOverflow() {
        var state = WardrobeState(stars = 500)
        for (pet in slimePets.take(3)) state = state.acquirePet(pet)
        for (item in kittenAccessories.take(5)) state = state.acquire(item)
        for (offer in wallpaperOffers.filter { it.price > 0 }.take(3)) state = state.acquireWallpaper(offer)
        assertTrue(state.unlockedAchievements.containsAll(listOf("pets_three", "outfits_five", "wallpapers_three")))
        assertEquals(state.unlockedAchievements, state.copy(owned = emptySet()).withAchievements().unlockedAchievements)
        val saturated = WardrobeState(totalCorrect = Int.MAX_VALUE, petExperience = mapOf("cat" to Int.MAX_VALUE)).reward("last")
        assertEquals(Int.MAX_VALUE, saturated.totalCorrect)
        assertEquals(Int.MAX_VALUE, saturated.petExperience["cat"])
    }
}
