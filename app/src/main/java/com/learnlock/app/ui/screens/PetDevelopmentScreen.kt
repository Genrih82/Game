package com.learnlock.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learnlock.app.data.PetTrick
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.learnedPetTricks
import com.learnlock.app.data.nextPetStage
import com.learnlock.app.data.petStage
import com.learnlock.app.ui.components.AnimalPet
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.sound.rememberPetInteraction

/** Кнопки движений — местное UI-состояние, а опыт приходит из общего сохранённого прогресса. */
@Composable
fun PetDevelopmentScreen(
    wardrobe: WardrobeState, backgroundColor: Int, enabled: Boolean, error: String?, soundsEnabled: Boolean,
    onBack: () -> Unit
) {
    val petId = wardrobe.selectedPet
    var trick by remember(petId) { mutableStateOf<PetTrick?>(null) }
    var trickEvent by remember(petId) { mutableIntStateOf(0) }
    val xp = wardrobe.petExperience[petId] ?: 0
    val stage = petStage(xp)
    val next = nextPetStage(xp)
    val learned = learnedPetTricks(xp)
    val playPetVoice = rememberPetInteraction(soundsEnabled, vibrationEnabled = false)
    BackHandler(onBack = onBack)
    LlBackground(backgroundColor = backgroundColor) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp).shadow(6.dp, CircleShape),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад в гардероб")
                }
                Text("Развитие питомца", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.width(48.dp))
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                // Питомец закреплён над прокруткой. В альбомной ориентации остаётся место кнопкам.
                val petHeight = (maxHeight * .42f).coerceAtMost(250.dp)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AnimalPet(Modifier.fillMaxWidth().height(petHeight), wardrobe.equipped.values.toSet(), petId,
                        wardrobe.petColors[petId] ?: "original", trick, trickEvent,
                        ambientMotionEnabled = false)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LlPanel {
                            Text(wardrobe.petName(petId), style = MaterialTheme.typography.titleLarge)
                            Text("Уровень ${stage.level} · ${stage.title}", style = MaterialTheme.typography.titleMedium)
                            Text("Опыт: $xp")
                            if (next != null) {
                                val gained = xp - stage.requiredXp
                                val needed = next.requiredXp - stage.requiredXp
                                LinearProgressIndicator(progress = { gained.toFloat() / needed }, modifier = Modifier.fillMaxWidth())
                                Text("До уровня ${next.level}: ${next.requiredXp - xp} верных ответов", style = MaterialTheme.typography.bodySmall)
                            } else Text("Все движения освоены!", color = MaterialTheme.colorScheme.primary)
                            Text("Каждый верный ответ с выбранным питомцем даёт 1 опыт. Ошибки опыт не отнимают.", style = MaterialTheme.typography.bodySmall)
                        }
                        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                        Text("Выученные движения", style = MaterialTheme.typography.titleLarge)
                        PetTrick.entries.forEach { move ->
                            val available = move in learned
                            LlPrimaryButton(
                                text = if (available) move.title else "${move.title} · уровень ${move.requiredLevel}",
                                enabled = enabled && available,
                                onClick = {
                                    trick = move
                                    trickEvent++
                                    if (move == PetTrick.VOICE) playPetVoice(petId)
                                }
                            )
                        }
                        Text("Каждый верный ответ с выбранным питомцем открывает следующую ступень дружбы.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
