package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Контур меняется по высоте: рукава опускаются к лапам, талия облегает туловище. */
internal fun clothingSurfacePoint(id: String, destination: Rect, u: Float, v: Float, rig: ArmRig): Offset {
    val rule = garmentArtFits[id]
    val fitted = rule?.straps?.let { fitShoulderStraps(id, destination, u, v, rig, it) }
        ?: fitSleeves(id, destination, u, v, rig)
    if (rule == null) return fitted
    if (rule.neckline == null) return fitted
    // Горловина и капюшон опираются на шею, а не тянутся вслед за рукавами.
    val center = (1f - abs(u - .5f) / .18f).coerceIn(0f, 1f)
    val upper = ((.45f - v) / .25f).coerceIn(0f, 1f)
    val weight = center * center * (3 - 2 * center) * upper * upper * (3 - 2 * upper) * rule.neckPinStrength
    return fitted + (clothingBasePoint(id, destination, u, v) - fitted) * weight
}

internal fun clothingBasePoint(id: String, destination: Rect, u: Float, v: Float): Offset {
    val width = when (id) {
        // У платья широкая юбка, но узкий лиф: расширяем именно область талии.
        "dress" -> when {
            v < .5f -> 1.28f + v * 1.10f
            else -> 1.83f - (v - .5f) * 1.66f
        }
        // Плечи остаются компактными, расширение приходится на туловище.
        "blue_hoodie", "pink_hoodie" -> .90f + .50f * sin(v * PI * .8).toFloat()
        "overalls" -> 1f - .05f * sin(v * PI).toFloat()
        else -> 1f - .08f * v + .04f * sin(v * PI).toFloat()
    }
    return Offset(destination.center.x + (u - .5f) * destination.width * width,
        destination.top + v * destination.height)
}

/** Геометрия и кисти кешируются при выборе одежды, не создаются каждый кадр. */
internal class FittedClothing(id: String, fit: PetArtFit, art: OutfitArt, image: ImageBitmap, petId: String) {
    private val paint = Paint().apply { shader = ImageShader(image); filterQuality = FilterQuality.High }
    private val shadow = Paint().apply {
        shader = ImageShader(image)
        filterQuality = FilterQuality.High
        colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn)
        alpha = .16f
    }
    private val vertices: Vertices
    private val visibleClothing: Path?

    init {
        val mesh = buildClothingMesh(id, fit, art, petId)
        val positions = mesh.positions.map { it * 1000f }
        val texture = mesh.texture.map { Offset(it.x * image.width, it.y * image.height) }
        val colors = mesh.texture.map {
            val u = (it.x - art.source.left) / art.source.width
            val shade = 1f - .08f * abs(u - .5f) * 2f
            Color(shade, shade, shade)
        }
        vertices = Vertices(VertexMode.Triangles, positions, texture, colors, mesh.indices)
        visibleClothing = if (mesh.hiddenRear.isEmpty()) null else {
            val rear = Path().apply {
                moveTo(mesh.hiddenRear.first().x * 1000, mesh.hiddenRear.first().y * 1000)
                mesh.hiddenRear.drop(1).forEach { lineTo(it.x * 1000, it.y * 1000) }
                close()
            }
            val viewport = Path().apply { addRect(Rect(-100f, -100f, 1100f, 1100f)) }
            Path.combine(PathOperation.Difference, viewport, rear)
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        val visible = visibleClothing
        if (visible == null) drawMesh(this) else clipPath(visible) { drawMesh(this) }
    }

    private fun drawMesh(scope: DrawScope) = with(scope) {
        // Небольшая контактная тень по краям ткани, без эффекта парящей наклейки.
        translate(top = 3f) { drawIntoCanvas { it.drawVertices(vertices, BlendMode.Modulate, shadow) } }
        drawIntoCanvas { it.drawVertices(vertices, BlendMode.Modulate, paint) }
    }
}

internal data class ForepawFit(val left: Offset, val right: Offset, val radius: Offset)
internal val petForepaws = mapOf(
    "cat" to ForepawFit(Offset(.32f, .69f), Offset(.72f, .69f), Offset(.058f, .053f)),
    "dog" to ForepawFit(Offset(.30f, .69f), Offset(.72f, .69f), Offset(.060f, .050f)),
    "mouse" to ForepawFit(Offset(.36f, .69f), Offset(.69f, .69f), Offset(.030f, .030f)),
    "capybara" to ForepawFit(Offset(.245f, .665f), Offset(.755f, .665f), Offset(.052f, .058f)),
    "rabbit" to ForepawFit(Offset(.32f, .715f), Offset(.675f, .715f), Offset(.046f, .050f)),
    "fox" to ForepawFit(Offset(.32f, .705f), Offset(.72f, .705f), Offset(.050f, .052f)),
    "panda" to ForepawFit(Offset(.25f, .68f), Offset(.75f, .68f), Offset(.058f, .055f))
)

internal fun clothingForeground(fit: PetArtFit, petId: String, itemId: String): Path {
    val fittedNeck = itemId == "jacket"
    val headBottom = if (fittedNeck) fit.neck.top + .005f else fit.body.top + .006f
    var mask = Path().apply { addRect(Rect(0f, 0f, 1000f, headBottom * 1000f)) }
    if (itemId == "jacket") {
        val neck = fit.neck
        // Шея перекрывает задний край воротника; передние лацканы остаются по бокам.
        val openingBottom = neck.top + .01f
        val openingTip = neck.top + .03f
        val opening = Path().apply {
            moveTo(neck.left * 1000, (neck.top - .04f) * 1000)
            lineTo(neck.right * 1000, (neck.top - .04f) * 1000)
            lineTo(neck.right * 1000, openingBottom * 1000)
            quadraticTo(neck.center.x * 1000, openingTip * 1000,
                neck.left * 1000, openingBottom * 1000)
            close()
        }
        mask = Path.combine(PathOperation.Union, mask, opening)
    }
    val rig = petArmRigs.getValue(petId)
    val paws = rig.paws
    val fraction = sleeveFit(itemId)?.armFraction ?: 0f
    for ((shoulder, center) in listOf(rig.leftShoulder to paws.left, rig.rightShoulder to paws.right)) {
        val arm = center - shoulder
        val start = shoulder + arm * fraction
        val length = kotlin.math.hypot(arm.x, arm.y)
        val side = Offset(-arm.y / length, arm.x / length) * (paws.radius.x * .82f)
        val forearm = Path().apply {
            moveTo((start.x - side.x) * 1000, (start.y - side.y) * 1000)
            lineTo((start.x + side.x) * 1000, (start.y + side.y) * 1000)
            lineTo((center.x + side.x) * 1000, (center.y + side.y) * 1000)
            lineTo((center.x - side.x) * 1000, (center.y - side.y) * 1000)
            close()
        }
        val paw = Path().apply {
            addOval(Rect((center.x - paws.radius.x) * 1000, (center.y - paws.radius.y) * 1000,
                (center.x + paws.radius.x) * 1000, (center.y + paws.radius.y) * 1000))
        }
        // Явное объединение не допускает дырок при противоположном обходе контура.
        mask = Path.combine(PathOperation.Union, mask, forearm)
        mask = Path.combine(PathOperation.Union, mask, paw)
    }
    return mask
}

internal fun DrawScope.drawClothingForeground(pet: ImageBitmap, mask: Path) {
    clipPath(mask) { drawImage(pet, dstSize = IntSize(1000, 1000), filterQuality = FilterQuality.High) }
}
