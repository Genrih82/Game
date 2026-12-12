package com.learnlock.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learnlock.app.data.PET_DEVELOPMENT_ENABLED
import com.learnlock.app.data.AchievementMetric
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.achievements
import com.learnlock.app.data.achievementValue
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlGhostButton

/** Альбом получает только сохранённый прогресс; просмотр не выдаёт повторных наград. */
@Composable
fun AchievementAlbumScreen(
    wardrobe: WardrobeState,
    backgroundColor: Int,
    activeDays: Int = 0,
    longestStudyStreak: Int = 0,
    onBack: () -> Unit
) {
    val visibleAchievements = achievements.filter { PET_DEVELOPMENT_ENABLED || it.metric != AchievementMetric.PET_LEVEL }
    fun earned(id: String) = id in wardrobe.unlockedAchievements ||
        visibleAchievements.firstOrNull { it.id == id }?.let {
            achievementValue(wardrobe, it, activeDays, longestStudyStreak) >= it.target
        } == true
    BackHandler(onBack = onBack)
    LlBackground(backgroundColor = backgroundColor) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Альбом достижений", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text("Получено ${visibleAchievements.count { earned(it.id) }} из ${visibleAchievements.size}",
                Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            LazyVerticalGrid(
                GridCells.Adaptive(144.dp), modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleAchievements, key = { it.id }) { achievement ->
                    val isEarned = earned(achievement.id)
                    val value = if (isEarned) achievement.target else achievementValue(
                        wardrobe, achievement, activeDays, longestStudyStreak
                    ).coerceIn(0, achievement.target)
                    LlPanel {
                        Box(
                            Modifier.size(52.dp).align(Alignment.CenterHorizontally)
                                .background(if (isEarned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text(if (isEarned) achievement.badge else "🔒", style = MaterialTheme.typography.headlineMedium) }
                        Text(achievement.title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(achievement.description, style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { value.toFloat() / achievement.target }, modifier = Modifier.fillMaxWidth())
                        Text(if (isEarned) "Получено!" else "$value / ${achievement.target}",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            LlGhostButton("Назад в статистику", onBack)
        }
    }
}
