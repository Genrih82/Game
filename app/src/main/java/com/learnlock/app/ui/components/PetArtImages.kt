package com.learnlock.app.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.learnlock.app.data.slimePetColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

/** Один общий bitmap на ресурс: примерки не декодируют повторно те же рисунки. */
private object PetArtImages {
    private val images = object : LruCache<Int, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.allocationByteCount
    }

    private val coats = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    @Synchronized
    fun coat(resources: Resources, fit: PetArtFit, petId: String, color: Int): ImageBitmap {
        val key = "${fit.resource}:$color"
        coats.get(key)?.let { return it.asImageBitmap() }
        // Вычисляется один раз на окрас, а не при каждом кадре анимации.
        val source = loadBitmap(resources, fit.resource)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val coloring = FurColoring(fit, petId, color)
        for (y in 0 until source.height) for (x in 0 until source.width) {
            val i = y * source.width + x
            pixels[i] = coloring.pixel(pixels[i], x.toFloat() / source.width, y.toFloat() / source.height)
        }
        return Bitmap.createBitmap(pixels, source.width, source.height, Bitmap.Config.ARGB_8888)
            .also { coats.put(key, it) }.asImageBitmap()
    }

    private fun loadBitmap(resources: Resources, id: Int): Bitmap = images.get(id)
        ?: requireNotNull(BitmapFactory.decodeResource(resources, id,
            BitmapFactory.Options().apply { inScaled = false; inSampleSize = 2 }))
            .also { images.put(id, it) }

    @Synchronized
    fun load(resources: Resources, @DrawableRes id: Int): ImageBitmap {
        return loadBitmap(resources, id).asImageBitmap()
    }
}

@Composable
internal fun rememberPetArt(@DrawableRes id: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    return remember(resources, id) { PetArtImages.load(resources, id) }
}

/** Готовим мех в рабочем потоке; одежда и детали лица не получают общий ColorFilter. */
@Composable
internal fun rememberFurArt(fit: PetArtFit, petId: String, colorId: String): ImageBitmap {
    val original = rememberPetArt(fit.resource)
    val color = slimePetColors.find { it.id == colorId && it.id != "original" } ?: return original
    val resources = LocalContext.current.resources
    val image by produceState(original, resources, fit.resource, color.bottom) {
        value = withContext(Dispatchers.Default) { PetArtImages.coat(resources, fit, petId, color.bottom.toInt()) }
    }
    return image
}
