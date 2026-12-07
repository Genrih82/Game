package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Rect
import kotlin.math.hypot

/** Привязки измерены по каждому животному, размеры задаются в долях исходного рисунка. */
internal fun outfitDestination(id: String, fit: PetArtFit, art: OutfitArt): Rect {
    val aspect = art.source.height * 1024f / (art.source.width * 1536f)
    val body = fit.body
    val centerX = body.center.x
    if (art.sheet == "body") {
        val rule = garmentArtFits.getValue(id)
        val petId = petArtFits.entries.first { it.value.resource == fit.resource }.key
        return fittedGarmentDestination(id, fit, rule, petArmRigs.getValue(petId))
    }
    if (art.sheet == "glasses") {
        val eyeDistance = hypot(fit.rightEye.x - fit.leftEye.x, fit.rightEye.y - fit.leftEye.y)
        val width = eyeDistance * 2.05f
        val height = width * aspect
        val yFraction = when (id) { "heart_glasses" -> .60f; "goggles" -> .58f; else -> .54f }
        val eyeCenter = (fit.leftEye + fit.rightEye) / 2f
        return Rect(eyeCenter.x - width / 2, eyeCenter.y - height * yFraction,
            eyeCenter.x + width / 2, eyeCenter.y + height * (1 - yFraction))
    }
    if (art.sheet == "hats") {
        if (id == "hair_bow") return Rect(fit.hairBow.x - .09f, fit.hairBow.y - .07f, fit.hairBow.x + .09f, fit.hairBow.y + .07f)
        if (id == "space_helmet") {
            val eyes = (fit.leftEye + fit.rightEye) / 2f
            return Rect(eyes.x - .285f, fit.hat.y - .12f, eyes.x + .285f, body.top + .055f)
        }
        if (id == "flower_crown") {
            // Передняя дуга должна иметь объём и лежать на лбу, а не висеть над шерстью.
            val width = hypot(fit.rightEye.x - fit.leftEye.x, fit.rightEye.y - fit.leftEye.y) * 2.15f
            val height = .24f
            val bottom = minOf(fit.leftEye.y, fit.rightEye.y) - .055f
            return Rect(fit.hat.x - width / 2, bottom - height, fit.hat.x + width / 2, bottom)
        }
        val desiredWidth = when (id) { "party_hat" -> .25f; "crown" -> .33f; "cap" -> .36f; "beanie" -> .36f; else -> .36f }
        val contact = headwearContactFraction(id)
        val contactY = minOf(fit.hat.y + if (id == "crown") .015f else 0f,
            minOf(fit.leftEye.y, fit.rightEye.y) - .075f)
        // Контакт по непрозрачному краю в центре, а не по пустым углам спрайта.
        val height = minOf(desiredWidth * aspect, (contactY + .085f) / contact)
        val width = height / aspect
        val top = contactY - height * contact
        return Rect(fit.hat.x - width / 2, top, fit.hat.x + width / 2, top + height)
    }
    if (id in setOf("star_pendant", "scarf", "medal")) {
        // Размер шеи измерен отдельно: ширина живота не определяет размер украшения.
        val neck = fit.neck
        val width = neck.width * when (id) {
            "scarf" -> 1.12f
            "star_pendant" -> 1.05f
            else -> .95f
        }
        val height = width * aspect
        // Привязываем к шее именно видимый передний край, учитывая скрытую заднюю дугу.
        val dropFraction = neckAccessoryPetDrops[id]?.get(fit.resource) ?: neckAccessoryDrops[id] ?: 0f
        val drop = neck.height * dropFraction
        val top = neck.top + drop - height * outfitFrontFraction(art)
        return Rect(neck.center.x - width / 2, top, neck.center.x + width / 2, top + height)
    }
    if (id == "bow") {
        val width = fit.neck.width * .85f
        return Rect(fit.neck.center.x - width / 2, fit.neck.top,
            fit.neck.center.x + width / 2, fit.neck.top + width * aspect)
    }
    val width = when (id) { "bow" -> .18f; "tie" -> .105f; else -> body.width * .65f }
    val top = body.top + if (id == "bow" || id == "tie") .008f else -.012f
    return Rect(centerX - width / 2, top, centerX + width / 2, top + width * aspect)
}

/** Задние дуги скрыты головой/шеей; передняя часть сохраняет исходный масштаб. */
internal fun outfitFrontFraction(art: OutfitArt): Float = when (art) {
    outfitArtSprites["flower_crown"] -> .48f
    outfitArtSprites["scarf"] -> .23f
    outfitArtSprites["tie"] -> .16f
    outfitArtSprites["medal"] -> .18f
    outfitArtSprites["jacket"] -> .14f
    else -> 0f
}

internal fun outfitFrontRect(rect: Rect, fraction: Float): Rect =
    Rect(rect.left, rect.top + rect.height * fraction, rect.right, rect.bottom)

/** Доля высоты до нижнего непрозрачного края в центре каждого головного убора. */
internal fun headwearContactFraction(id: String): Float = when (id) {
    "crown" -> .779f
    "cap" -> .762f
    "beanie" -> .770f
    "party_hat" -> .845f
    else -> .842f
}

/** Овальные области двух крайних розовых цветов, без центральных цветов венка. */
internal fun capybaraWreathPetalHoles(destination: Rect): List<Rect> =
    listOf(.08f, .868f).map { x ->
        Rect(destination.left + destination.width * (x - .20f),
            destination.top + destination.height * .372f,
            destination.left + destination.width * (x + .20f),
            destination.top + destination.height * .812f)
    }
