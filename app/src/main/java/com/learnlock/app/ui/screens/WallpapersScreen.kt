package com.learnlock.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learnlock.app.data.WardrobeState
import com.learnlock.app.data.wallpaperOffers
import com.learnlock.app.ui.components.LlBackground
import com.learnlock.app.ui.components.LlPanel
import com.learnlock.app.ui.components.LlPrimaryButton
import com.learnlock.app.ui.components.LlGhostButton
import com.learnlock.app.ui.components.StarBalance
import com.learnlock.app.ui.components.WallpaperPicker

/** Черновой просмотр не выдаёт владение: покупка идёт через общий атомарный кошелёк. */
@Composable
fun WallpapersScreen(
    backgroundColor: Int,
    selectedId: String,
    wardrobe: WardrobeState,
    ready: Boolean,
    busy: Boolean,
    error: String?,
    onBuy: (String) -> Unit,
    onSelect: (String) -> Unit,
    onBack: () -> Unit
) {
    var previewId by remember(selectedId) { mutableStateOf(selectedId) }
    var attempted by remember(previewId) { mutableStateOf(false) }
    val offer = wallpaperOffers.find { it.id == previewId } ?: wallpaperOffers.first()
    val freeAccess = com.learnlock.app.BuildConfig.WARDROBE_FREE_TESTING
    val owned = freeAccess || offer.id in wardrobe.ownedWallpapers || offer.price == 0
    BackHandler(onBack = onBack)
    LlBackground(backgroundColor = backgroundColor, wallpaperId = offer.id) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text("Фоны", modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center)
            StarBalance(wardrobe)
            if (!freeAccess) Text("5 верных ответов = 1 звезда", style = MaterialTheme.typography.bodySmall)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                LlPanel {
                    WallpaperPicker(
                        selectedId = offer.id,
                        ownedIds = if (freeAccess) wallpaperOffers.map { it.id }.toSet() else wardrobe.ownedWallpapers,
                        enabled = ready && !busy,
                        onPreview = { previewId = it }
                    )
                }
            }
            if (attempted && !owned && wardrobe.stars < offer.price) {
                Text("Не хватает ${offer.price - wardrobe.stars} ⭐", color = MaterialTheme.colorScheme.error)
            }
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            LlPrimaryButton(
                text = when {
                    !ready -> "Загрузка…"
                    busy -> "Сохраняем…"
                    owned -> "Выбрать фон"
                    else -> "Купить за ${offer.price} ⭐"
                },
                enabled = ready && !busy,
                onClick = {
                    when {
                        owned -> onSelect(offer.id)
                        wardrobe.stars < offer.price -> attempted = true
                        else -> onBuy(offer.id)
                    }
                }
            )
            LlGhostButton(text = "Назад", onClick = onBack)
        }
    }
}
