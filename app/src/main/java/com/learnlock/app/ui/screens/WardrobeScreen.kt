package com.learnlock.app.ui.screens

import androidx.compose.foundation.clickable
import com.learnlock.app.ui.sound.rememberPetInteraction
import com.learnlock.app.ui.components.PetNameEditor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.learnlock.app.data.slimePetColors
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learnlock.app.ui.components.StarBalance
import com.learnlock.app.BuildConfig
import com.learnlock.app.data.OutfitStyle
import com.learnlock.app.data.slimePets
import com.learnlock.app.data.AccessorySlot
import com.learnlock.app.data.PET_DEVELOPMENT_ENABLED
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.kittenAccessories
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.components.AnimalPet
import kotlinx.coroutines.launch

/** В тестовой сборке примерять, надевать и выбирать можно без покупки за звёзды. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    wardrobe: WardrobeState,
    backgroundColor: Int,
    soundsEnabled: Boolean,
    vibrationEnabled: Boolean,
    ready: Boolean,
    busy: Boolean,
    error: String?,
    onSelect: (String) -> Unit,
    onSelectPet: (String) -> Unit,
    onColorChange: (String, String) -> Unit,
    onNameChange: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val freeAccess = BuildConfig.WARDROBE_FREE_TESTING
    BackHandler(onBack = onBack)
    val onPetTap = rememberPetInteraction(soundsEnabled, vibrationEnabled)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showPets by remember { mutableStateOf(true) }
    var showDevelopment by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(AccessorySlot.BODY) }
    var style by remember { mutableStateOf<OutfitStyle?>(null) }
    var previewId by remember { mutableStateOf<String?>(null) }
    var previewPetId by remember { mutableStateOf<String?>(null) }
    val selectedItem = if (showPets) null else kittenAccessories.find { it.id == previewId }
    val pet = slimePets.first { it.id == (if (showPets) previewPetId ?: wardrobe.selectedPet else wardrobe.selectedPet) }
    val preview = if (selectedItem == null) wardrobe.equipped else wardrobe.equipped + (selectedItem.slot to selectedItem.id)
    val clothes = kittenAccessories.filter {
        style != null && (it.slot == category || category == AccessorySlot.BODY && it.slot == AccessorySlot.HAT) &&
            (it.style == style || it.style == OutfitStyle.UNIVERSAL)
    }
    // Не предупреждаем заранее; при смене товара или вкладки попытка сбрасывается.
    var purchaseAttempted by remember(showPets, pet.id, selectedItem?.id, category, style) { mutableStateOf(false) }


    // Вложенные окна не закрывают гардероб и не теряют состояние примерки/прокрутки.
    if (PET_DEVELOPMENT_ENABLED && showDevelopment) {
        PetDevelopmentScreen(wardrobe, backgroundColor, ready && !busy, error, soundsEnabled) { showDevelopment = false }
        return
    }

    LlBackground(backgroundColor = backgroundColor) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth > maxHeight && maxWidth >= 600.dp
            val chipHeight = with(LocalDensity.current) {
                (MaterialTheme.typography.labelMedium.lineHeight * 2).toDp()
            } + 16.dp
            val previewSize = (maxHeight * .18f).coerceIn(80.dp, 125.dp)
            val title = if (showPets) wardrobe.petName(pet.id) else selectedItem?.name ?: wardrobe.petName(pet.id)
            val selectionControls: @Composable () -> Unit = {
                if (showPets) {
                    val owned = freeAccess || pet.id in wardrobe.ownedPets
                    val active = pet.id == wardrobe.selectedPet
                    Text(
                        when {
                            active -> "Твой питомец"
                            freeAccess -> "Можно выбрать"
                            owned -> "Уже есть в коллекции"
                            else -> "Знакомство · ${pet.price} ⭐"
                        }, style = MaterialTheme.typography.bodyMedium
                    )
                    if (!active) {
                        LlPrimaryButton(
                            text = when {
                                busy -> "Сохраняем…"
                                owned -> "Выбрать питомца"
                                else -> "Купить за ${pet.price} ⭐"
                            },
                            enabled = ready && !busy,
                            onClick = {
                                if (!owned && wardrobe.stars < pet.price) {
                                    purchaseAttempted = true
                                } else {
                                    purchaseAttempted = false
                                    onSelectPet(pet.id)
                                }
                            }
                        )
                    }
                    if (ready && purchaseAttempted && !owned && wardrobe.stars < pet.price) {
                        StarsShortage(pet.price - wardrobe.stars)
                    }
                } else if (selectedItem != null) {
                    val owned = freeAccess || selectedItem.id in wardrobe.owned
                    val equipped = wardrobe.equipped[selectedItem.slot] == selectedItem.id
                    Text(
                        when {
                            equipped -> "Уже надето"
                            freeAccess -> "Можно надеть"
                            owned -> "Есть в твоём гардеробе"
                            else -> "Примерка · ${selectedItem.price} ⭐"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LlPrimaryButton(
                        text = when {
                            busy -> "Сохраняем…"
                            equipped -> "Снять"
                            owned -> "Надеть"
                            else -> "Купить за ${selectedItem.price} ⭐"
                        },
                        enabled = ready && !busy,
                        onClick = {
                            if (!owned && wardrobe.stars < selectedItem.price) {
                                purchaseAttempted = true
                            } else {
                                purchaseAttempted = false
                                onSelect(selectedItem.id)
                                if (equipped) previewId = null
                            }
                        }
                    )
                    if (ready && purchaseAttempted && !owned && wardrobe.stars < selectedItem.price) {
                        StarsShortage(selectedItem.price - wardrobe.stars)
                    }
                } else {
                    Text("Выбери аксессуар ниже, чтобы примерить", style = MaterialTheme.typography.bodyMedium)
                }
            }
            val catalogContent: @Composable (Modifier) -> Unit = { listModifier ->
                LazyColumn(listModifier, state = listState, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (showPets) item {
                        LlPanel {
                            if (showPets && (freeAccess || pet.id in wardrobe.ownedPets)) {
                                PetNameEditor(
                                    petId = pet.id, name = wardrobe.petNames[pet.id], defaultName = pet.name,
                                    enabled = ready && !busy, onSave = { onNameChange(pet.id, it) }
                                )
                            }
                        }
                    }
                    if (showPets) {
                        items(slimePets.chunked(2)) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { animal ->
                                    val selected = pet.id == animal.id
                                    LlPanel(
                                        Modifier.weight(1f)
                                            .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(24.dp))
                                            .selectable(selected, enabled = !busy, role = Role.RadioButton, onClick = { previewPetId = animal.id })
                                    ) {
                                        AnimalPet(Modifier.fillMaxWidth().height(90.dp), petId = animal.id, colorId = wardrobe.petColors[animal.id] ?: "original")
                                        WardrobeTileTitle(wardrobe.petName(animal.id))
                                        Text(
                                            when {
                                                wardrobe.selectedPet == animal.id -> "Выбран"
                                                freeAccess -> "Доступен"
                                                animal.id in wardrobe.ownedPets -> "В коллекции"
                                                else -> "${animal.price} ⭐"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            minLines = 1, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        item {
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Одежда для мальчиков" to OutfitStyle.BOY, "Одежда для девочек" to OutfitStyle.GIRL).forEach { (label, filter) ->
                                    FilterChip(
                                        modifier = Modifier.weight(1f).heightIn(min = chipHeight),
                                        selected = style == filter, enabled = !busy,
                                        onClick = { style = filter; previewId = null },
                                        label = { WardrobeChipLabel(label) }
                                    )
                                }
                            }
                            if (style != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Очки" to AccessorySlot.GLASSES, "Украшения" to AccessorySlot.NECK, "Одежда" to AccessorySlot.BODY).forEach { (label, slot) ->
                                    FilterChip(
                                        modifier = Modifier.weight(1f).heightIn(min = chipHeight),
                                        selected = category == slot, enabled = !busy,
                                        onClick = { category = slot; previewId = null },
                                        label = { WardrobeChipLabel(label) }
                                    )
                                }
                            }
                            Text("Любой образ можно надеть на любого питомца", style = MaterialTheme.typography.bodySmall)
                          }
                        }
                        items(clothes.chunked(2)) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { accessory ->
                                    val selected = previewId == accessory.id
                                    LlPanel(
                                        Modifier.weight(1f)
                                            .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(24.dp))
                                            .selectable(selected, enabled = !busy, role = Role.RadioButton, onClick = { previewId = accessory.id })
                                    ) {
                                        AnimalPet(Modifier.fillMaxWidth().height(90.dp), setOf(accessory.id), wardrobe.selectedPet, wardrobe.petColors[wardrobe.selectedPet] ?: "original")
                                        WardrobeTileTitle(accessory.name)
                                        Text(
                                            when {
                                                wardrobe.equipped[accessory.slot] == accessory.id -> "Надето"
                                                freeAccess -> "Можно надеть"
                                                accessory.id in wardrobe.owned -> "Куплено"
                                                else -> "${accessory.price} ⭐"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            minLines = 1, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        LlPanel {
                            if (!showPets && (freeAccess || pet.id in wardrobe.ownedPets)) {
                                Text("Окрас шерсти", style = MaterialTheme.typography.titleMedium)
                                // Строго две колонки, независимо от ширины и длины названий цветов.
                                slimePetColors.filter { it.id != "original" }.chunked(2).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { color ->
                                            FilterChip(
                                                modifier = Modifier.weight(1f).heightIn(min = chipHeight),
                                                shape = RoundedCornerShape(chipHeight / 2),
                                                selected = (wardrobe.petColors[pet.id] ?: "original") == color.id,
                                                enabled = ready && !busy,
                                                onClick = { onColorChange(pet.id, color.id) },
                                                label = { WardrobeChipLabel(color.label) },
                                                leadingIcon = {
                                                    Box(Modifier.size(16.dp).background(Color(color.top), CircleShape)
                                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                                                }
                                            )
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Питомцы и гардероб", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    StarBalance(wardrobe)
                }
                if (PET_DEVELOPMENT_ENABLED) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LlGhostButton("Развитие", { showDevelopment = true }, Modifier.weight(1f), enabled = ready)
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Питомцы", "Гардероб").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = showPets == (index == 0), enabled = !busy,
                            onClick = { showPets = index == 0; scope.launch { listState.scrollToItem(0) } },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            icon = {},
                            modifier = Modifier.weight(1f), label = { WardrobeChipLabel(label) }
                        )
                    }
                }
                if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        WardrobePetPreview(
                            Modifier.weight(.38f).fillMaxHeight(), pet.id,
                            wardrobe.petColors[pet.id] ?: "original", preview.values.toSet(), title,
                            previewSize, vertical = true, onTap = { onPetTap(pet.id) }
                        )
                        Column(Modifier.weight(.62f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { selectionControls() }
                            catalogContent(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                } else {
                    WardrobePetPreview(
                        Modifier.fillMaxWidth(), pet.id, wardrobe.petColors[pet.id] ?: "original",
                        preview.values.toSet(), title, previewSize, vertical = false,
                        onTap = { onPetTap(pet.id) }, controls = selectionControls
                    )
                    catalogContent(Modifier.weight(1f).fillMaxWidth())
                }
                LlGhostButton("Назад к заданиям", onClick = onBack)
            }
        }
    }
}

/** Превью — сосед каталога, поэтому прокрутка вещей не может увести его за экран. */
@Composable
private fun WardrobePetPreview(
    modifier: Modifier, petId: String, colorId: String, accessories: Set<String>, title: String,
    petSize: androidx.compose.ui.unit.Dp, vertical: Boolean, onTap: () -> Unit,
    controls: @Composable () -> Unit = {}
) {
    LlPanel(modifier) {
        if (vertical) {
            AnimalPet(
                Modifier.weight(1f).fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Погладить питомца", onClick = onTap),
                accessories, petId, colorId
            )
            Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimalPet(
                    Modifier.size(petSize).clickable(role = Role.Button, onClickLabel = "Погладить питомца", onClick = onTap),
                    accessories, petId, colorId
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    controls()
                }
            }
        }
    }
}


/** Контрастная подсказка после попытки покупки при нехватке звёзд. */
@Composable
private fun StarsShortage(missing: Int) {
    Text(
        "Не хватает $missing ⭐ для покупки",
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.onErrorContainer,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center
    )
}


/** Одинаковое место под короткие и длинные названия держит все карточки одной высоты. */
@Composable
private fun WardrobeTileTitle(name: String) {
    // Мягкий дефис виден только при переносе; название в каталоге хранится без изменений.
    val label = name.replace("путешественника", "путеше\u00ADствен\u00ADника")
    Text(
        label,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium.copy(
            localeList = LocaleList("ru-RU"), hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph
        ),
        minLines = 3, maxLines = 3, overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun WardrobeChipLabel(label: String) {
    Text(
        label,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.labelMedium.copy(localeList = LocaleList("ru-RU"), hyphens = Hyphens.Auto),
        maxLines = 2, overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
    )
}
