package com.learnlock.app.ui.feedback

import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerEncouragementTest {
    @Test fun bothOutcomesOfferVarietyWithoutConsecutiveRepeats() {
        val phrases = AnswerEncouragement(Random(42))
        val praise = mutableListOf<String>()
        val support = mutableListOf<String>()
        repeat(100) {
            praise += phrases.next(true)
            support += phrases.next(false)
        }
        for (group in listOf(praise, support)) {
            assertTrue(group.all { it.isNotBlank() })
            assertTrue(group.toSet().size >= 10)
            assertTrue(group.zipWithNext().all { (a, b) -> a != b })
        }
        assertTrue(praise.toSet().intersect(support.toSet()).isEmpty())
    }
}
