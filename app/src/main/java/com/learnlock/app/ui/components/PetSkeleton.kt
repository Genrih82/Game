package com.learnlock.app.ui.components

import androidx.compose.ui.geometry.Offset
import com.learnlock.app.data.PetTrick
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

internal enum class PetActivity { Sitting, Walking, Dancing, Jumping, Resting }
internal data class EarJoint(val root: Offset, val tip: Offset, val radius: Float)
internal data class PetSkeleton(
    val fit: PetArtFit, val arms: ArmRig, val leftHip: Offset, val rightHip: Offset,
    val leftFoot: Offset, val rightFoot: Offset, val leftEar: EarJoint, val rightEar: EarJoint,
    val mouth: Offset, val mouthRadius: Offset, val eyeRadius: Offset
) {
    val neck = Offset(fit.body.center.x, fit.body.top + .015f)
}

internal val petSkeletons: Map<String, PetSkeleton> = petArtFits.mapValues { (id, fit) ->
    val parts = when (id) {
        "dog" -> floatArrayOf(.43f,.79f,.61f,.79f,.39f,.91f,.62f,.91f, .32f,.20f,.24f,.40f,.08f, .72f,.19f,.79f,.39f,.08f, .52f,.41f,.08f,.055f,.045f,.050f)
        "mouse" -> floatArrayOf(.425f,.82f,.60f,.82f,.405f,.92f,.615f,.92f, .37f,.24f,.28f,.12f,.10f, .67f,.23f,.77f,.12f,.10f, .52f,.425f,.05f,.025f,.038f,.045f)
        "capybara" -> floatArrayOf(.40f,.83f,.61f,.83f,.375f,.92f,.625f,.92f, .36f,.16f,.34f,.08f,.06f, .65f,.14f,.67f,.07f,.06f, .52f,.425f,.08f,.035f,.025f,.030f)
        "rabbit" -> floatArrayOf(.43f,.81f,.59f,.81f,.40f,.92f,.60f,.92f, .39f,.28f,.30f,.07f,.075f, .64f,.28f,.72f,.06f,.075f, .53f,.494f,.06f,.035f,.035f,.041f)
        "fox" -> floatArrayOf(.43f,.80f,.61f,.80f,.40f,.91f,.62f,.91f, .36f,.24f,.31f,.08f,.08f, .68f,.23f,.73f,.07f,.08f, .525f,.415f,.055f,.028f,.036f,.040f)
        "panda" -> floatArrayOf(.405f,.82f,.61f,.82f,.385f,.92f,.625f,.92f, .35f,.18f,.32f,.09f,.07f, .67f,.17f,.71f,.08f,.07f, .515f,.402f,.07f,.040f,.032f,.037f)
        else -> floatArrayOf(.425f,.79f,.615f,.79f,.40f,.91f,.615f,.91f, .355f,.205f,.30f,.045f,.08f, .69f,.20f,.735f,.04f,.08f, .53f,.397f,.055f,.026f,.050f,.052f)
    }
    PetSkeleton(fit, petArmRigs.getValue(id), Offset(parts[0],parts[1]), Offset(parts[2],parts[3]),
        Offset(parts[4],parts[5]), Offset(parts[6],parts[7]),
        EarJoint(Offset(parts[8],parts[9]),Offset(parts[10],parts[11]),parts[12]),
        EarJoint(Offset(parts[13],parts[14]),Offset(parts[15],parts[16]),parts[17]),
        Offset(parts[18],parts[19]), Offset(parts[20],parts[21]), Offset(parts[22],parts[23]))
}

internal data class PetMotionFrame(
    val leftArm: Float = 0f, val rightArm: Float = 0f, val leftElbow: Float = 0f, val rightElbow: Float = 0f,
    val leftLeg: Float = 0f, val rightLeg: Float = 0f, val leftLift: Float = 0f, val rightLift: Float = 0f,
    val head: Float = 0f, val leftEar: Float = 0f, val rightEar: Float = 0f,
    val gazeX: Float = 0f, val gazeY: Float = 0f, val smile: Float = 0f, val mouth: Float = 0f,
    val blink: Float = 0f, val wink: Float = 0f, val rootX: Float = 0f, val rootY: Float = 0f, val rootTilt: Float = 0f,
    val waveArm: Float = 0f
)

/** Два мягких покачивания «нет», с нулевым углом в начале и в конце реакции. */
internal fun wrongAnswerHeadAngle(progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val phase = progress * PI.toFloat()
    return 6f * sin(4f * phase) * sin(phase)
}

/** Выученные движения используют тот же скелет и плавно возвращаются к нейтральной позе. */
internal fun samplePetTrick(trick: PetTrick, progress: Float): PetMotionFrame {
    if (progress <= 0f || progress >= 1f) return PetMotionFrame()
    val a = progress * PI.toFloat()
    val envelope = sin(a) * sin(a)
    val beat = sin(a * 8f)
    return when (trick) {
        PetTrick.BLINK -> PetMotionFrame(blink = envelope)
        PetTrick.VOICE -> PetMotionFrame(smile = .25f * envelope)
        PetTrick.DANCE -> PetMotionFrame(
            leftArm = (8f + beat * 5f) * envelope, rightArm = (-8f + beat * 5f) * envelope,
            leftElbow = beat * 3f * envelope, rightElbow = beat * 3f * envelope,
            leftLeg = beat * 3f * envelope, rightLeg = -beat * 3f * envelope,
            head = sin(a * 4f) * 2f * envelope, rootTilt = beat * 2f * envelope,
            rootY = -kotlin.math.abs(beat) * .025f * envelope,
            smile = envelope, mouth = beat * .5f * envelope
        )
        PetTrick.HEAD_SHAKE -> PetMotionFrame(head = wrongAnswerHeadAngle(progress))
    }
}

/** Все циклы замкнуты на одной шкале: на границе периода нет скачка лап или взгляда. */
internal fun samplePetMotion(phase: Float, walking: Float, dancing: Float, jumping: Float, resting: Float): PetMotionFrame {
    val a = phase * 2f * PI.toFloat()
    val step = sin(a * 6f)
    val beat = sin(a * 8f)
    val bounce = abs(sin(a * 4f))
    fun pulse(center: Float, radius: Float): Float {
        val distance = abs(phase - center)
        val t = (1f - distance / radius).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
    return PetMotionFrame(
        leftArm = step * 8f * walking + (10f + beat * 7f) * dancing + 7f * jumping,
        rightArm = -step * 8f * walking + (-10f + beat * 7f) * dancing - 7f * jumping,
        leftElbow = -step * 4f * walking + beat * 5f * dancing,
        rightElbow = step * 4f * walking - beat * 5f * dancing,
        leftLeg = step * 7f * walking + beat * 4f * dancing + bounce * 3f * jumping,
        rightLeg = -step * 7f * walking + beat * 4f * dancing - bounce * 3f * jumping,
        leftLift = maxOf(0f, step) * .012f * walking + maxOf(0f, beat) * .008f * dancing,
        rightLift = maxOf(0f, -step) * .012f * walking + maxOf(0f, -beat) * .008f * dancing,
        head = step * 1.2f * walking + beat * 2.5f * dancing - resting * 3f + sin(a) * .5f,
        leftEar = sin(a * 4f) * 2f + step * 2f * walking + beat * 3f * dancing,
        rightEar = sin(a * 4f + .5f) * 2f - step * 2f * walking - beat * 3f * dancing,
        gazeX = sin(a) * .004f, gazeY = sin(a * 2f) * .001f,
        smile = .20f + .7f * dancing + .2f * jumping,
        mouth = sin(a * 8f) * (.15f + .7f * dancing),
        blink = maxOf(pulse(.43f,.022f),pulse(.49f,.013f)),
        wink = pulse(.71f,.03f) * dancing,
        rootX = sin(a) * .045f * walking,
        rootY = -bounce * .065f * jumping - abs(step) * .008f * walking - abs(beat) * .006f * dancing,
        rootTilt = beat * 2f * dancing - resting * 4f
    )
}

internal data class SkinWeights(
    val point: Offset, val leftArm: Float, val rightArm: Float, val leftLower: Float, val rightLower: Float,
    val leftLeg: Float, val rightLeg: Float, val head: Float, val leftEar: Float, val rightEar: Float,
    val leftEye: Float, val rightEye: Float, val mouth: Float
)

private fun smooth(start: Float, end: Float, value: Float): Float {
    val t = ((value - start) / (end - start)).coerceIn(0f,1f)
    return t * t * (3f - 2f * t)
}

private fun boneWeight(point: Offset, root: Offset, tip: Offset, radius: Float): Pair<Float, Float> {
    val line = tip - root
    val length2 = line.x * line.x + line.y * line.y
    val t = ((point.x-root.x)*line.x + (point.y-root.y)*line.y) / length2
    val nearest = root + line * t.coerceIn(0f,1f)
    val distance = hypot(point.x-nearest.x, point.y-nearest.y) / radius
    val weight=exp(-distance*distance)*smooth(0f,.35f,t)
    return (if(weight<.005f) 0f else weight) to smooth(.40f,.90f,t)
}

/** Веса вершин вычисляются один раз при выборе животного, не в каждом кадре. */
internal fun skinWeights(rig: PetSkeleton, point: Offset): SkinWeights {
    val l = boneWeight(point,rig.arms.leftShoulder,rig.arms.paws.left,rig.arms.paws.radius.x*1.35f)
    val r = boneWeight(point,rig.arms.rightShoulder,rig.arms.paws.right,rig.arms.paws.radius.x*1.35f)
    val ll = boneWeight(point,rig.leftHip,rig.leftFoot,.080f).first
    val rl = boneWeight(point,rig.rightHip,rig.rightFoot,.080f).first
    val le = boneWeight(point,rig.leftEar.root,rig.leftEar.tip,rig.leftEar.radius).first
    val re = boneWeight(point,rig.rightEar.root,rig.rightEar.tip,rig.rightEar.radius).first
    fun ellipse(center: Offset, radius: Offset): Float = 1f - smooth(.25f,1f,
        hypot((point.x-center.x)/radius.x,(point.y-center.y)/radius.y))
    val faceCenter = (rig.fit.leftEye + rig.fit.rightEye) / 2f
    val faceRadius = Offset(
        (abs(rig.fit.rightEye.x - rig.fit.leftEye.x) * 1.75f).coerceAtLeast(.20f),
        (abs(rig.fit.rightEye.y - rig.fit.leftEye.y) + rig.eyeRadius.y * 5f).coerceAtLeast(.22f)
    )
    fun earHeadWeight(ear: EarJoint): Float {
        // Покачивание головы должно захватывать всё ухо, а не только область морды.
        // Маска остаётся ограниченной верхней частью головы и не затрагивает хвост.
        val center = (ear.root + ear.tip) / 2f
        val radius = Offset(
            ear.radius * 1.25f,
            abs(ear.tip.y - ear.root.y) / 2f + ear.radius * 1.25f
        )
        return ellipse(center, radius)
    }
    val headWeight = maxOf(
        ellipse(faceCenter, faceRadius),
        earHeadWeight(rig.leftEar),
        earHeadWeight(rig.rightEar)
    )
    return SkinWeights(point,l.first,r.first,l.second,r.second,ll,rl,
        headWeight,
        le*(1f-smooth(rig.leftEar.root.x-.02f,rig.leftEar.root.x+.05f,point.x)),
        re*smooth(rig.rightEar.root.x-.05f,rig.rightEar.root.x+.02f,point.x),
        ellipse(rig.fit.leftEye,rig.eyeRadius*.55f),ellipse(rig.fit.rightEye,rig.eyeRadius*.55f),
        ellipse(rig.mouth,rig.mouthRadius))
}

private class Rotation {
    var cosine = 1f
    var sine = 0f
    fun set(degrees: Float) { val radians=degrees*PI.toFloat()/180f;cosine=cos(radians);sine=sin(radians) }
    fun apply(point: Offset, pivot: Offset): Offset {
        val p=point-pivot
        return pivot+Offset(p.x*cosine-p.y*sine,p.x*sine+p.y*cosine)
    }
}

/** Тригонометрия — один раз на кадр; буферы сетки переиспользуются. */
internal class PetDeformation(val rig: PetSkeleton) {
    private val leftArm=Rotation();private val rightArm=Rotation()
    private val leftElbow=Rotation();private val rightElbow=Rotation()
    private val leftLeg=Rotation();private val rightLeg=Rotation()
    private val head=Rotation();private val leftEar=Rotation();private val rightEar=Rotation()
    private val waveStep=Rotation()
    private var frame=PetMotionFrame()
    fun prepare(value: PetMotionFrame) {
        frame=value
        waveStep.set(value.waveArm / 12f)
        leftArm.set(value.leftArm);rightArm.set(value.rightArm)
        leftElbow.set(value.leftElbow);rightElbow.set(value.rightElbow)
        leftLeg.set(value.leftLeg);rightLeg.set(value.rightLeg)
        head.set(value.head);leftEar.set(value.leftEar);rightEar.set(value.rightEar)
    }
    fun headPoint(point: Offset): Offset = head.apply(point,rig.neck)
    fun point(w: SkinWeights): Offset {
        val p=w.point
        var result=p
        fun arm(shoulder: Offset,paw: Offset,upper: Rotation,lower: Rotation,weight: Float,distal: Float): Offset {
            val elbow=shoulder+(paw-shoulder)*.55f
            val upperPoint=upper.apply(p,shoulder)
            val bent=upper.apply(lower.apply(p,elbow),shoulder)
            return (upperPoint-p)*weight+(bent-upperPoint)*(weight*distal)
        }
        if(w.leftArm>0f && (frame.leftArm!=0f || frame.leftElbow!=0f)) result+=arm(rig.arms.leftShoulder,rig.arms.paws.left,leftArm,leftElbow,w.leftArm,w.leftLower)
        if(w.rightArm>0f && (frame.rightArm!=0f || frame.rightElbow!=0f)) result+=arm(rig.arms.rightShoulder,rig.arms.paws.right,rightArm,rightElbow,w.rightArm,w.rightLower)
        if(frame.waveArm!=0f) {
            // Поток малых поворотов вместо одного смешивания большого угла.
            // Вес пересчитывается в текущей точке: соседние вершины не пересекаются
            // у края лапы, мех и рукав остаются единой поверхностью.
            repeat(12) {
                val weight=boneWeight(result,rig.arms.rightShoulder,rig.arms.paws.right,rig.arms.paws.radius.x*1.35f).first
                result+=(waveStep.apply(result,rig.arms.rightShoulder)-result)*weight
            }
        }
        if(w.leftLeg>0f && (frame.leftLeg!=0f || frame.leftLift!=0f)) result+=(leftLeg.apply(p,rig.leftHip)-p-Offset(0f,frame.leftLift))*w.leftLeg
        if(w.rightLeg>0f && (frame.rightLeg!=0f || frame.rightLift!=0f)) result+=(rightLeg.apply(p,rig.rightHip)-p-Offset(0f,frame.rightLift))*w.rightLeg
        if(w.leftEar>0f) result+=(leftEar.apply(p,rig.leftEar.root)-p)*w.leftEar
        if(w.rightEar>0f) result+=(rightEar.apply(p,rig.rightEar.root)-p)*w.rightEar
        val eye=w.leftEye+w.rightEye
        if(eye>0f) result+=Offset(frame.gazeX,frame.gazeY)*eye
        if(w.mouth>0f) {
            val mouth=p-rig.mouth
            result+=Offset(mouth.x*frame.smile*.08f,
                mouth.y*frame.mouth*.12f-abs(mouth.x)*frame.smile*.07f)*w.mouth
        }
        return if(w.head>0f) result+(head.apply(result,rig.neck)-result)*w.head else result
    }
}
