package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** Мерки сняты с рисунков, а не с общей рамки, включающей лапы и хвост. */
internal data class GarmentArtFit(
    val neckline: Offset?, val hemFraction: Float, val panelHalf: Float,
    val ease: Float, val neckPinStrength: Float, val sleeve: SleeveFit?,
    val hiddenRear: List<Offset> = emptyList(), val straps: StrapFit? = null,
    val placementByPet: Map<Int, Offset> = emptyMap(),
    val widthScaleByPet: Map<Int, Float> = emptyMap()
)

/** Верхняя опора лямки на исходном рисунке и граница неподвижной застёжки. */
internal data class StrapFit(val anchor: Offset, val lowerV: Float)

internal fun fitShoulderStraps(id: String, d: Rect, u: Float, v: Float, rig: ArmRig, strap: StrapFit): Offset {
    val base = clothingBasePoint(id, d, u, v)
    if (v >= strap.lowerV) return base
    fun fade(y: Float): Float {
        val t = (1 - y / strap.lowerV).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }
    val strength = fade(v) / fade(strap.anchor.y)
    val left = clothingBasePoint(id, d, strap.anchor.x, strap.anchor.y)
    val right = clothingBasePoint(id, d, 1 - strap.anchor.x, strap.anchor.y)
    val span = .5f - strap.anchor.x
    val leftWeight = ((.5f - u) / span).coerceIn(0f, 1f)
    val rightWeight = ((u - .5f) / span).coerceIn(0f, 1f)
    // Лямки расходятся к настоящим плечам; ниже границы пуговицы не перемещаются.
    return base + (rig.shoulderCrests.first - left) * (leftWeight * strength) +
        (rig.shoulderCrests.second - right) * (rightWeight * strength)
}

/** Подбираем ширину по готовой ткани после подгонки рукавов, с запасом на облегание. */
internal fun fittedGarmentDestination(id: String, fit: PetArtFit, rule: GarmentArtFit, rig: ArmRig): Rect {
    val bottom = fit.body.top + fit.body.height * rule.hemFraction
    val necklineY = fit.neck.top + .012f
    val top = rule.neckline?.let {
        necklineY - (bottom - necklineY) / (1f - it.y) * it.y
    } ?: fit.body.top
    val targetWidth = fit.torsoWidth * rule.ease
    fun rectangle(width: Float) = Rect(fit.neck.center.x - width / 2, top,
        fit.neck.center.x + width / 2, bottom)
    val measuredWidths = HashMap<Float, Float>()
    fun panelWidth(width: Float): Float = measuredWidths.getOrPut(width) {
        val d = rectangle(width)
        val left = clothingSurfacePoint(id, d, .5f - rule.panelHalf, .6f, rig)
        val right = clothingSurfacePoint(id, d, .5f + rule.panelHalf, .6f, rig)
        right.x - left.x
    }
    // После переноса весов ширина не обязана быть монотонной: ищем все соседние корни.
    val samples = (0..24).map { fit.body.width * (.70f + .95f * it / 24) }
    val candidates = samples.toMutableList()
    for ((a, b) in samples.zipWithNext()) {
        var low = a
        var high = b
        var lowError = panelWidth(low) - targetWidth
        if (lowError * (panelWidth(high) - targetWidth) > 0) continue
        repeat(14) {
            val middle = (low + high) / 2
            val error = panelWidth(middle) - targetWidth
            if (error * lowError <= 0) high = middle else { low = middle; lowError = error }
        }
        candidates += (low + high) / 2
    }
    val art = outfitArtSprites.getValue(id)
    val aspect = art.source.height * 1024f / (art.source.width * 1536f)
    val naturalWidth = (bottom - top) / aspect
    fun score(width: Float) = kotlin.math.abs(panelWidth(width) - targetWidth) / fit.torsoWidth +
        .08f * kotlin.math.abs(kotlin.math.ln(width / naturalWidth))
    fun valid(width: Float): Boolean {
        val actual = panelWidth(width)
        if (actual < fit.torsoWidth * 1.04f || actual > fit.torsoWidth * 1.18f) return false
        val d = rectangle(width)
        val cut = outfitFrontFraction(art)
        val points = (0..16).flatMap { y -> (0..16).map { x ->
            clothingSurfacePoint(id, d, x / 16f, cut + (1 - cut) * y / 16f, rig)
        } }
        fun area(a: Offset, b: Offset, c: Offset) =
            (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
        for (y in 0 until 16) for (x in 0 until 16) {
            val i = y * 17 + x
            if (area(points[i], points[i + 1], points[i + 17]) <= 0f ||
                area(points[i + 1], points[i + 18], points[i + 17]) <= 0f) return false
        }
        return true
    }
    // Расчёт идёт при создании кеша. На кадрах движения поиск размеров не запускается.
    val width = candidates.distinct().map { it to score(it) }.sortedBy { it.second }
        .firstOrNull { valid(it.first) }?.first
        ?: error("No valid garment fit: $id / ${fit.resource}")
    return rectangle(width)
}

/** Общая геометрия используется и Android-рисованием, и проверкой/визуальным отчётом. */
internal data class ClothingMeshData(
    val positions: List<Offset>, val texture: List<Offset>, val indices: List<Int>,
    val hiddenRear: List<Offset> = emptyList()
)

internal fun buildClothingMesh(id: String, fit: PetArtFit, art: OutfitArt, petId: String): ClothingMeshData {
    val positions = ArrayList<Offset>()
    val texture = ArrayList<Offset>()
    val indices = ArrayList<Int>()
    val steps = 16
    val destination = outfitDestination(id, fit, art)
    val firstVisibleV = outfitFrontFraction(art)
    val rig = petArmRigs.getValue(petId)
    for (row in 0..steps) for (col in 0..steps) {
        val u = col.toFloat() / steps
        val v = firstVisibleV + (1f - firstVisibleV) * row.toFloat() / steps
        positions += clothingSurfacePoint(id, destination, u, v, rig)
        texture += Offset(art.source.left + u * art.source.width, art.source.top + v * art.source.height)
        if (row < steps && col < steps) {
            val a = row * (steps + 1) + col
            val b = a + 1
            val c = a + steps + 1
            indices += listOf(a, b, c, b, c + 1, c)
        }
    }
    // Задние детали исключаются до общей деформации питомца и одежды.
    val rear = garmentArtFits.getValue(id).hiddenRear.map {
        clothingSurfacePoint(id, destination, it.x, it.y, rig)
    }
    // Пользовательская поправка двигает всю вещь, включая застёжки и вырез задней детали.
    val rule = garmentArtFits.getValue(id)
    val placement = rule.placementByPet[fit.resource] ?: Offset.Zero
    val widthScale = rule.widthScaleByPet[fit.resource] ?: 1f
    if (placement == Offset.Zero && widthScale == 1f) return ClothingMeshData(positions, texture, indices, rear)
    // Ширина меняется вокруг центра туловища; высота сохраняется, вырез следует за тканью.
    fun adjusted(point: Offset) = Offset(
        fit.neck.center.x + (point.x - fit.neck.center.x) * widthScale, point.y
    ) + placement
    return ClothingMeshData(positions.map(::adjusted), texture, indices, rear.map(::adjusted))
}
