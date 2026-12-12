package com.learnlock.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import com.learnlock.app.data.TaskAttemptEntity
import com.learnlock.app.data.AttemptTotals
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.theme.LlColors
import com.learnlock.taskengine.AttemptRecord
import com.learnlock.taskengine.LearnerStats
import com.learnlock.taskengine.SkillTag
import com.learnlock.taskengine.TaskCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Статистика попыток за 7 дней и сводка по навыкам (LearnerStats). */
@Composable
fun StatsScreen(
    attempts: List<TaskAttemptEntity>,
    learningTimestamps: List<Long> = emptyList(),
    totals: AttemptTotals = AttemptTotals(),
    backgroundColor: Int = 0,
    wardrobe: WardrobeState = WardrobeState(),
    onBack: () -> Unit
) {
    var albumOpen by rememberSaveable { mutableStateOf(false) }
    var detailsOpen by rememberSaveable { mutableStateOf(false) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    val activeDayCounts = remember(learningTimestamps) { studyDayCounts(learningTimestamps) }
    val longestStudyStreak = remember(activeDayCounts) { longestConsecutiveStudyDays(activeDayCounts.keys) }
    if (albumOpen) {
        AchievementAlbumScreen(wardrobe, backgroundColor, activeDayCounts.size, longestStudyStreak) { albumOpen = false }
        return
    }
    if (calendarOpen) {
        ActivityCalendarScreen(activeDayCounts, backgroundColor) { calendarOpen = false }
        return
    }
    if (detailsOpen) {
        DetailedStatsScreen(attempts, backgroundColor) { detailsOpen = false }
        return
    }
    BackHandler(onBack = onBack)
    val learning = attempts.filter { !it.usedParentUnlock }
    val subjectAccuracy = learning.groupBy { it.category }
        .toList()
        .sortedBy { it.first }
    val weakTopics = weakTopicsFromAttempts(learning).take(3)

    LlBackground(backgroundColor = backgroundColor) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад", tint = LlColors.MintDeep)
                }
                Text(
                    "Статистика",
                    style = MaterialTheme.typography.displayMedium,
                    color = LlColors.MintDeep,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.size(48.dp))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LlGhostButton("Альбом достижений", onClick = { albumOpen = true }, modifier = Modifier.weight(1f))
                LlGhostButton("Календарь занятий", onClick = { calendarOpen = true }, modifier = Modifier.weight(1f))
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LlPanel {
                            Text("Всего примеров: ${totals.correct + totals.incorrect}", style = MaterialTheme.typography.titleLarge)
                            Text("Верных ответов: ${totals.correct}", style = MaterialTheme.typography.titleLarge, color = LlColors.MintDeep)
                            Text("Неверных ответов: ${totals.incorrect}", style = MaterialTheme.typography.titleLarge, color = LlColors.Coral)
                        }

                        if (subjectAccuracy.isNotEmpty()) {
                            LlPanel {
                                Text("Точность по предметам", style = MaterialTheme.typography.titleLarge)
                                subjectAccuracy.forEach { (category, subjectAttempts) ->
                                    val correct = subjectAttempts.count { it.correct }
                                    val accuracy = correct.toDouble() / subjectAttempts.size
                                    Text(
                                        "${categoryDisplayName(category)}: ${"%.0f".format(accuracy * 100)}% ($correct из ${subjectAttempts.size})",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }

                        if (weakTopics.isNotEmpty()) {
                            LlPanel {
                                Text("Слабые темы", style = MaterialTheme.typography.titleLarge, color = LlColors.Coral)
                                weakTopics.forEach { (name, acc, count) ->
                                    Text(
                                        "• $name — ${"%.0f".format(acc * 100)}% ($count)",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                Text(
                                    "Адаптивный режим чаще даёт эти темы.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LlColors.TextSecondary
                                )
                            }
                        }

                    }
                }
            }
            LlGhostButton("Подробно", onClick = { detailsOpen = true })
        }
    }
}

/** Количество решённых заданий по локальным календарным дням; 11 и больше отмечается галочкой. */
private fun studyDayCounts(timestamps: List<Long>): Map<LocalDate, Int> {
    val zone = ZoneId.systemDefault()
    return timestamps.groupingBy { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.eachCount()
        .filterValues { it > 10 }
}

/** Самая длинная последовательность дней подряд, в которые было выполнено условие календаря. */
private fun longestConsecutiveStudyDays(days: Set<LocalDate>): Int {
    var longest = 0
    var current = 0
    var previous: LocalDate? = null
    days.sorted().forEach { day ->
        current = if (previous?.plusDays(1) == day) current + 1 else 1
        longest = maxOf(longest, current)
        previous = day
    }
    return longest
}

@Composable
private fun ActivityCalendarScreen(
    activeDays: Map<LocalDate, Int>,
    backgroundColor: Int,
    onBack: () -> Unit
) {
    var visibleMonth by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = remember(visibleMonth) { YearMonth.parse(visibleMonth) }
    val firstWeekdayOffset = month.atDay(1).dayOfWeek.value - 1 // Понедельник — первый день недели.
    val cellCount = firstWeekdayOffset + month.lengthOfMonth()
    val monthLabel = remember(month) { month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))) }
    BackHandler(onBack = onBack)

    LlBackground(backgroundColor = backgroundColor) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Календарь занятий", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            LlPanel {
                Text("Галочка появится за день, когда решено 11 или больше заданий.", style = MaterialTheme.typography.bodyLarge)
                Text("Дней с достижением: ${activeDays.size}", style = MaterialTheme.typography.titleMedium)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("‹", Modifier.size(44.dp).clickable { visibleMonth = month.minusMonths(1).toString() }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(monthLabel.replaceFirstChar { it.titlecase(Locale("ru")) }, style = MaterialTheme.typography.titleLarge)
                Text("›", Modifier.size(44.dp).clickable { visibleMonth = month.plusMonths(1).toString() }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(7), modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(cellCount, key = { it }) { index ->
                    val day = index - firstWeekdayOffset + 1
                    if (day < 1) {
                        Spacer(Modifier.fillMaxWidth().aspectRatio(1f))
                    } else {
                        val date = month.atDay(day)
                        val answers = activeDays[date]
                        Column(
                            Modifier.fillMaxWidth().aspectRatio(1f)
                                .background(
                                    if (answers != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(12.dp)
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(day.toString(), style = MaterialTheme.typography.labelLarge)
                            if (answers != null) Text("✓", color = Color(0xFF238636), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            LlGhostButton("Назад в статистику", onBack)
        }
    }
}

@Composable
private fun DetailedStatsScreen(attempts: List<TaskAttemptEntity>, backgroundColor: Int, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val formatter = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
    LlBackground(backgroundColor = backgroundColor) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Подробная статистика", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(attempts) { item ->
                    LlPanel {
                        val skillLabel = item.skillTag.takeIf { it.isNotBlank() }
                            ?.let { runCatching { SkillTag.valueOf(it).displayNameRu() }.getOrNull() }
                        Text(buildString {
                            append(categoryDisplayName(item.category))
                            if (skillLabel != null) append(" · ").append(skillLabel)
                        }, style = MaterialTheme.typography.titleMedium)
                        if (item.questionText.isNotBlank()) {
                            Text(item.questionText, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (!item.usedParentUnlock && item.userAnswer.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    item.userAnswer,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        textDecoration = if (item.correct) TextDecoration.None else TextDecoration.LineThrough
                                    ),
                                    color = if (item.correct) LlColors.MintDeep else LlColors.Coral
                                )
                                if (!item.correct && item.correctAnswer.isNotBlank()) {
                                    Text("→ ${item.correctAnswer}", style = MaterialTheme.typography.bodyLarge,
                                        color = LlColors.MintDeep)
                                }
                            }
                        } else if (item.usedParentUnlock) {
                            Text("Разблокировано родителем", style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(formatter.format(Date(item.timestampMillis)), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            LlGhostButton("Назад к статистике", onClick = onBack)
        }
    }
}

private fun categoryDisplayName(category: String): String = when (category.uppercase()) {
    "MATH", "МАТЕМАТИКА" -> "Математика"
    "RUSSIAN", "РУССКИЙ" -> "Русский язык"
    "READING", "ЧТЕНИЕ" -> "Чтение"
    "LOGIC", "ЛОГИКА" -> "Логика"
    else -> category
}

private fun weakTopicsFromAttempts(
    attempts: List<TaskAttemptEntity>
): List<Triple<String, Double, Int>> {
    val records = attempts.mapNotNull { entity ->
        val skill = entity.skillTag.takeIf { it.isNotBlank() }
            ?.let { runCatching { SkillTag.valueOf(it) }.getOrNull() }
            ?: return@mapNotNull null
        val category = runCatching { TaskCategory.valueOf(entity.category) }.getOrNull()
            ?: skill.category
        AttemptRecord(skillTag = skill, category = category, correct = entity.correct)
    }
    val stats = LearnerStats.fromAttempts(records.take(30))
    return stats.weakSkills().map { skill ->
        Triple(
            skill.displayNameRu(),
            stats.skillAccuracy[skill] ?: 0.0,
            stats.skillAttempts[skill] ?: 0
        )
    }
}
