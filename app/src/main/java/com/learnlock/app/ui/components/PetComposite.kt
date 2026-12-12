package com.learnlock.app.ui.components

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val petComposites = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
}

/** Мех и одежда рисуются вместе, затем одна и та же сетка сгибает и лапу, и рукав. */
@Composable
internal fun rememberPetComposite(
    base: ImageBitmap, fit: PetArtFit, petId: String,
    outfits: List<Pair<String, OutfitArt>>, sheets: Map<String, ImageBitmap>
): ImageBitmap {
    if (outfits.isEmpty()) return base
    val bitmap = base.asAndroidBitmap()
    val key = "$petId:${System.identityHashCode(bitmap)}:${bitmap.generationId}:" + outfits.joinToString { it.first }
    val image by produceState(petComposites.get(key) ?: base, key) {
        value = petComposites.get(key) ?: withContext(Dispatchers.Default) {
            val result = ImageBitmap(768, 768)
            val body = outfits.firstOrNull { it.second.sheet == "body" }
            val clothing = body?.let { FittedClothing(it.first, fit, it.second, sheets.getValue("body"), petId) }
            val foreground = body?.let { clothingForeground(fit, petId, it.first) }
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(result), Size(768f,768f)) {
                scale(.768f,.768f,pivot=androidx.compose.ui.geometry.Offset.Zero) {
                    drawImage(base,dstSize=IntSize(1000,1000),filterQuality=FilterQuality.High)
                    clothing?.draw(this)
                    if (foreground != null) drawClothingForeground(base,foreground)
                    for ((id,art) in outfits) if (art.sheet.startsWith("neck")) {
                        drawAnimalOutfit(sheets.getValue(art.sheet),art,outfitDestination(id,fit,art))
                    }
                }
            }
            petComposites.put(key,result)
            result
        }
    }
    return image
}
