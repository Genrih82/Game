package com.learnlock.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import com.learnlock.app.R
import com.learnlock.app.data.wallpaperOffers
import com.learnlock.app.ui.theme.LlColors

/** Корни обеих Activity передают настройку профиля всем дочерним экранам. */
val LocalWallpaperId = staticCompositionLocalOf { "plain" }

private data class AppWallpaper(val id: String, val title: String, val resource: Int?, val price: Int)

private val wallpaperResources = mapOf<String, Int?>(
    "plain" to null,
    "stitch" to R.drawable.wallpaper_stitch,
    "minions" to R.drawable.wallpaper_minions,
    "zootopia" to R.drawable.wallpaper_zootopia,
    "minions_friends" to R.drawable.wallpaper_minions_friends,
    "lion_cubs" to R.drawable.wallpaper_lion_cubs,
    "princesses" to R.drawable.wallpaper_princesses,
    "pink_butterflies" to R.drawable.wallpaper_pink_butterflies,
    "tom_jerry" to R.drawable.wallpaper_tom_jerry,
    "tom_jerry_pattern" to R.drawable.wallpaper_tom_jerry_pattern,
    "cars" to R.drawable.wallpaper_cars,
    "naruto" to R.drawable.wallpaper_naruto,
    "naruto_collage" to R.drawable.wallpaper_naruto_collage,
    "smurfs" to R.drawable.wallpaper_smurfs,
    "paw_patrol" to R.drawable.wallpaper_paw_patrol
)

private val wallpapers = wallpaperOffers.map { offer ->
    AppWallpaper(offer.id, offer.title, wallpaperResources.getValue(offer.id), offer.price)
}

private fun wallpaper(id: String) = wallpapers.firstOrNull { it.id == id } ?: wallpapers.first()

/** Удалённые и неизвестные варианты безопасно отображаются как обычный фон. */
fun availableWallpaperId(id: String): String = wallpaper(id).id

/** Один способ отрисовки для миниатюры и полного экрана: без растягивания пропорций. */
@Composable
private fun WallpaperArtwork(option: AppWallpaper, modifier: Modifier) {
    val resource = option.resource
    Box(modifier.clipToBounds().background(MaterialTheme.colorScheme.background)) {
        if (resource != null) {
            Image(
                bitmap = ImageBitmap.imageResource(resource),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low
            )
        }
    }
}

/** Миниатюра в общем окне выбора фонов. */
@Composable
fun WallpaperPreview(wallpaperId: String, modifier: Modifier = Modifier) {
    WallpaperArtwork(wallpaper(wallpaperId), modifier.clip(RoundedCornerShape(8.dp)))
}

/** Неподвижные обои под содержимым: не перехватывают касания и скрыты от TalkBack. */
@Composable
internal fun WallpaperLayer(wallpaperId: String, darkTheme: Boolean, modifier: Modifier = Modifier) {
    val option = wallpaper(wallpaperId)
    if (option.resource == null) return
    Box(modifier) {
        WallpaperArtwork(option, Modifier.matchParentSize())
        // Лёгкая подложка сохраняет читаемость подписей вне карточек в обеих темах.
        Box(Modifier.matchParentSize().background(
            MaterialTheme.colorScheme.background.copy(alpha = if (darkTheme) 0.68f else 0.32f)
        ))
    }
}

/** Чистый выбор: черновик и сохранение остаются у вызывающего экрана настроек. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperPicker(
    selectedId: String, ownedIds: Set<String>, enabled: Boolean,
    onPreview: (String) -> Unit
) {
    val resolvedId = wallpaper(selectedId).id
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        wallpapers.forEach { option ->
            val selected = resolvedId == option.id
            FilterChip(
                selected = selected,
                onClick = { onPreview(option.id) },
                enabled = enabled,
                modifier = Modifier.size(128.dp, 210.dp).shadow(3.dp, RoundedCornerShape(10.dp)),
                label = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WallpaperPreview(option.id, Modifier.size(80.dp, 112.dp))
                        Box(Modifier.size(104.dp, 48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                option.title,
                                style = MaterialTheme.typography.labelMedium.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                                softWrap = true,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            if (option.id in ownedIds || option.price == 0) "Доступен" else "${option.price} ⭐",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LlColors.MintDeep,
                    selectedLabelColor = LlColors.TextOnAccent,
                    labelColor = LlColors.TextPrimary
                )
            )
        }
    }
}
