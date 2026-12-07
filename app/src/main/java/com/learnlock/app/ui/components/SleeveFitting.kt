package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.exp
import kotlin.math.sin

internal data class ArmRig(
    val leftShoulder: Offset, val rightShoulder: Offset, val paws: ForepawFit,
    val shoulderCrests: Pair<Offset, Offset> = leftShoulder to rightShoulder
)
internal val petArmRigs = mapOf(
    "cat" to ArmRig(Offset(.40f, .52f), Offset(.64f, .52f), petForepaws.getValue("cat")),
    "dog" to ArmRig(Offset(.39f, .50f), Offset(.66f, .50f), petForepaws.getValue("dog")),
    "mouse" to ArmRig(Offset(.40f, .55f), Offset(.64f, .55f), petForepaws.getValue("mouse")),
    "capybara" to ArmRig(Offset(.345f, .51f), Offset(.66f, .51f), petForepaws.getValue("capybara")),
    "rabbit" to ArmRig(Offset(.40f, .59f), Offset(.61f, .59f), petForepaws.getValue("rabbit")),
    "fox" to ArmRig(Offset(.40f, .54f), Offset(.65f, .54f), petForepaws.getValue("fox")),
    "panda" to ArmRig(Offset(.36f, .52f), Offset(.67f, .52f), petForepaws.getValue("panda"))
).mapValues { (id, rig) -> rig.copy(shoulderCrests = petArtFits.getValue(id).shoulderCrests) }

internal data class SleeveFit(val cuff: Offset, val shoulder: Offset, val armFraction: Float)
internal fun sleeveFit(id: String): SleeveFit? = garmentArtFits[id]?.sleeve

/** Манжета привязана к оси плечо→лапа; соседняя ткань плавно следует за ней. */
private fun fitCuffs(id: String, destination: Rect, u: Float, v: Float, rig: ArmRig): Offset {
    val original = clothingBasePoint(id, destination, u, v)
    val sleeve = sleeveFit(id) ?: return original
    var result = original
    for (right in listOf(false, true)) {
        val cuffU = if (right) 1f - sleeve.cuff.x else sleeve.cuff.x
        val shoulderU = if (right) 1f - sleeve.shoulder.x else sleeve.shoulder.x
        val distance = hypot((u - cuffU) / .28f, (v - sleeve.cuff.y) / .22f)
        val weight = exp(-distance * distance)
        if (weight == 0f) continue
        val sourceCuff = clothingBasePoint(id, destination, cuffU, sleeve.cuff.y)
        val sourceShoulder = clothingBasePoint(id, destination, shoulderU, sleeve.shoulder.y)
        val shoulder = if (right) rig.rightShoulder else rig.leftShoulder
        val paw = if (right) rig.paws.right else rig.paws.left
        val arm = paw - shoulder
        val targetCuff = shoulder + arm * sleeve.armFraction
        val sourceArm = sourceCuff - sourceShoulder
        val angle = (atan2(arm.y, arm.x) - atan2(sourceArm.y, sourceArm.x)).coerceIn(-.7f, .7f)
        val local = original - sourceCuff
        val sourceLength = hypot(sourceArm.x, sourceArm.y)
        val direction = sourceArm / sourceLength
        val armLength = hypot(arm.x, arm.y)
        val lengthScale = (armLength * sleeve.armFraction / sourceLength).coerceIn(.25f, 1.5f)
        val along = local.x * direction.x + local.y * direction.y
        val shaped = local + direction * (along * (lengthScale - 1f))
        val rotated = Offset(shaped.x * cos(angle) - shaped.y * sin(angle), shaped.x * sin(angle) + shaped.y * cos(angle))
        result += (targetCuff + rotated - original) * weight
    }
    return result
}

/** Подгоняем плечевой шов отдельно от манжеты, сохраняя её привязку к лапе. */
internal fun fitSleeves(id: String, destination: Rect, u: Float, v: Float, rig: ArmRig): Offset {
    val sleeve = sleeveFit(id) ?: return clothingBasePoint(id, destination, u, v)
    fun weight(x: Float, y: Float, right: Boolean): Float {
        val shoulderU = if (right) 1 - sleeve.shoulder.x else sleeve.shoulder.x
        val cuffU = if (right) 1 - sleeve.cuff.x else sleeve.cuff.x
        val distance = hypot((x - shoulderU) / .20f, (y - sleeve.shoulder.y) / .24f)
        val cuffDistance = hypot((x - cuffU) / .14f, (y - sleeve.cuff.y) / .16f)
        val separation = hypot((shoulderU - cuffU) / .14f, (sleeve.shoulder.y - sleeve.cuff.y) / .16f)
        return exp(-distance * distance) * (1 - exp(-cuffDistance * cuffDistance)) /
            (1 - exp(-separation * separation))
    }
    val leftU = sleeve.shoulder.x
    val rightU = 1 - leftU
    val leftDelta = rig.leftShoulder - fitCuffs(id, destination, leftU, sleeve.shoulder.y, rig)
    val rightDelta = rig.rightShoulder - fitCuffs(id, destination, rightU, sleeve.shoulder.y, rig)
    // Решаем две связанные привязки одновременно: правое плечо больше не сдвигает левое.
    val rightAtLeft = weight(leftU, sleeve.shoulder.y, true)
    val leftAtRight = weight(rightU, sleeve.shoulder.y, false)
    val determinant = 1 - rightAtLeft * leftAtRight
    val leftCorrection = (leftDelta - rightDelta * rightAtLeft) / determinant
    val rightCorrection = (rightDelta - leftDelta * leftAtRight) / determinant
    return fitCuffs(id, destination, u, v, rig) +
        leftCorrection * weight(u, v, false) + rightCorrection * weight(u, v, true)
}
