package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class AchievementFlightTest {
    @Test fun flightAlwaysMovesTowardItsVerticalDestinationAndLandsOnIt() {
        val start = Offset(180f, 400f)
        // Проверяем близкие и дальние цели, в том числе после поворота и изменения размеров окна.
        for (target in listOf(Offset(190f,60f), Offset(140f,750f), Offset(190f,410f), Offset(140f,390f))) {
            val path = (0..100).map { start + achievementFlightTranslation(start, target, it/100f,60f) }
            path.zipWithNext().forEach { (a,b) ->
                if (target.y > start.y) assertTrue("Pet award must fly down", b.y >= a.y)
                else assertTrue("Statistics award must fly up", b.y <= a.y)
            }
            assertEquals(start, path.first())
            assertEquals(target.x, path.last().x, .001f)
            assertEquals(target.y, path.last().y, .001f)
        }
    }
}
