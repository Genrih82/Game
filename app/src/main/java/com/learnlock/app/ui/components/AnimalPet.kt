package com.learnlock.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import com.learnlock.app.data.PetTrick
import com.learnlock.app.data.slimePetColors
import com.learnlock.app.data.slimePets
import com.learnlock.app.ui.theme.LocalDarkTheme
import com.learnlock.app.ui.sound.rememberPetInteraction
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun PlayfulAnimalPet(
    modifier: Modifier = Modifier, accessories: Set<String> = emptySet(), petId: String = "cat",
    colorId: String = "original", celebrating: Boolean = false, wrongAnswer: Boolean = false,
    learnedTricks: List<PetTrick> = emptyList(), soundsEnabled: Boolean = false
) {
    var randomTrick by remember(petId) { mutableStateOf<PetTrick?>(null) }
    var trickEvent by remember(petId) { mutableIntStateOf(0) }
    val available by rememberUpdatedState(learnedTricks)
    val reacting by rememberUpdatedState(celebrating || wrongAnswer)
    val playPetVoice = rememberPetInteraction(soundsEnabled, vibrationEnabled = false)
    val latestPlayPetVoice by rememberUpdatedState(playPetVoice)
    val owner = LocalLifecycleOwner.current
    val unlocked = learnedTricks.toSet()
    val answerReaction = when {
        celebrating -> learnedTricks.filter { it != PetTrick.HEAD_SHAKE }
            .maxByOrNull { it.requiredLevel }
        wrongAnswer -> PetTrick.HEAD_SHAKE.takeIf { it in unlocked }
        else -> null
    }
    LaunchedEffect(celebrating, wrongAnswer, answerReaction, petId) {
        if (celebrating || wrongAnswer) {
            randomTrick = null
            trickEvent++
            if (celebrating && answerReaction == PetTrick.VOICE) latestPlayPetVoice(petId)
        }
    }
    LaunchedEffect(owner, petId) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                randomTrick = null
                while (true) {
                    delay(4600)
                    if (!reacting && available.isNotEmpty()) {
                        val next = available.random()
                        randomTrick = next
                        trickEvent++
                        if (next == PetTrick.VOICE) latestPlayPetVoice(petId)
                        delay(2400L)
                        randomTrick = null
                    }
                }
            } finally {
                randomTrick = null
            }
        }
    }
    val canShakeHead = wrongAnswer && answerReaction == PetTrick.HEAD_SHAKE
    val activeTrick = if (celebrating || wrongAnswer) answerReaction else randomTrick
    AnimalPetDrawing(
        modifier, PetActivity.Sitting, accessories, petId, colorId, canShakeHead,
        trick = activeTrick, trickEvent = trickEvent, ambientMotionEnabled = false
    )
}

@Composable
fun AnimalPet(
    modifier: Modifier = Modifier, accessories: Set<String> = emptySet(), petId: String = "cat",
    colorId: String = "original", trick: PetTrick? = null, trickEvent: Int = 0,
    ambientMotionEnabled: Boolean = true
) {
    AnimalPetDrawing(
        modifier, PetActivity.Sitting, accessories, petId, colorId,
        trick = trick, trickEvent = trickEvent, ambientMotionEnabled = ambientMotionEnabled
    )
}

private data class AnimalClock(val breath: State<Float>, val phase: State<Float>, val active: Boolean)

@Composable
private fun animalClock(ambientMotionEnabled: Boolean): AnimalClock {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val stopped = remember { mutableFloatStateOf(0f) }
    if (!lifecycle.isAtLeast(Lifecycle.State.RESUMED)) return AnimalClock(stopped, stopped, false)
    if (!ambientMotionEnabled) return AnimalClock(stopped, stopped, true)
    val clock = rememberInfiniteTransition(label = "petClock")
    val breath = clock.animateFloat(0f,1f,infiniteRepeatable(tween(1900,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="breath")
    val phase = clock.animateFloat(0f,1f,infiniteRepeatable(tween(6000,easing=LinearEasing)),label="skeletonClock")
    return AnimalClock(breath,phase,true)
}

@Composable
private fun AnimalPetDrawing(modifier: Modifier, pose: PetActivity, accessories: Set<String>, petId: String, colorId: String, wrongAnswer: Boolean = false, trick: PetTrick? = null, trickEvent: Int = 0, ambientMotionEnabled: Boolean = true) {
    val id = petId.takeIf { it in petSkeletons } ?: "cat"
    val rig = petSkeletons.getValue(id)
    val fit = rig.fit
    val base = rememberFurArt(fit,id,colorId)
    val sheets = outfitArtSheets.mapValues { rememberPetArt(it.value) }
    val ordered = remember(accessories) {
        accessories.mapNotNull { item -> outfitArtSprites[item]?.let { item to it } }
            .sortedBy { (_,art) -> when(art.sheet) { "body"->0;"neck","neck_black"->1;"glasses"->2;else->3 } }
    }
    val body = remember(ordered) { ordered.filter { it.second.sheet=="body" || it.second.sheet.startsWith("neck") } }
    val headwear = remember(ordered) { ordered.filter { it.second.sheet=="hats" || it.second.sheet=="glasses" } }
    val bitmap = rememberPetComposite(base,fit,id,body,sheets)
    val mesh = remember(rig) { SkinnedPetMesh(rig) }
    val deformation = remember(rig) { PetDeformation(rig) }
    val eyelids = remember(rig) { PetEyelids(rig) }
    val bowWeight = remember(rig) { skinWeights(rig,fit.hairBow).rightEar }
    val clock = animalClock(ambientMotionEnabled)
    val headShake = remember(id) { Animatable(1f) }
    // Одна короткая реакция на ошибку; следующий вопрос сбрасывает флаг.
    // При паузе Activity движение отменяется, а не продолжает работать в фоне.
    LaunchedEffect(wrongAnswer, id, clock.active) {
        headShake.snapTo(1f)
        if (wrongAnswer && clock.active) {
            headShake.snapTo(0f)
            headShake.animateTo(1f, tween(900, easing = LinearEasing))
        }
    }
    val trickProgress = remember(id) { Animatable(1f) }
    // Счётчик события позволяет повторно запустить ту же кнопку, не меняя выбранный трюк.
    LaunchedEffect(trick, trickEvent, id, clock.active) {
        trickProgress.snapTo(1f)
        if (trick != null && clock.active) {
            trickProgress.snapTo(0f)
            val duration = 2400
            trickProgress.animateTo(1f, tween(duration, easing = LinearEasing))
        }
    }
    // Один Transition согласует все веса при смене позы и при радости за верный ответ.
    val transition = updateTransition(pose,label="petActivity")
    val walking = transition.animateFloat({ tween(450) },label="walking") { if(it==PetActivity.Walking) 1f else 0f }
    val dancing = transition.animateFloat({ tween(450) },label="dancing") { if(it==PetActivity.Dancing) 1f else 0f }
    val jumping = transition.animateFloat({ tween(450) },label="jumping") { if(it==PetActivity.Jumping) 1f else 0f }
    val resting = transition.animateFloat({ tween(450) },label="resting") { if(it==PetActivity.Resting) 1f else 0f }
    val dark = LocalDarkTheme.current
    val target = slimePetColors.find { it.id==colorId && it.id!="original" }
    val fur = remember(colorId,fit) {
        target?.let { Color(FurColoring(fit,id,it.bottom.toInt()).pixel(fit.eyelid.toArgb(),0f,0f)) } ?: fit.eyelid
    }
    val label = slimePets.first { it.id==id }.name
    val phaseOffset = remember(id) { (id.hashCode().and(255))/256f }
    val capybaraWreathClip = remember(petId, fit) {
        if (petId != "capybara") null else {
            val art = outfitArtSprites.getValue("flower_crown")
            val d = outfitDestination("flower_crown", fit, art)
            fun pixels(r: androidx.compose.ui.geometry.Rect) = androidx.compose.ui.geometry.Rect(
                r.left * 1000, r.top * 1000, r.right * 1000, r.bottom * 1000)
            var visible = Path().apply { addRect(pixels(d)) }
            // Крайние розовые цветы заходили на уши; маска кешируется между кадрами.
            for (hole in capybaraWreathPetalHoles(d)) {
                val petal = Path().apply { addOval(pixels(hole)) }
                visible = Path.combine(PathOperation.Difference, visible, petal)
            }
            visible
        }
    }
    Canvas(modifier.semantics { contentDescription = "$label — подвижный питомец" }) {
        val phase=if (ambientMotionEnabled) (clock.phase.value+phaseOffset)%1f else phaseOffset
        val motion = when {
            !clock.active -> PetMotionFrame()
            trick != null && trickProgress.value < 1f -> samplePetTrick(trick, trickProgress.value)
            ambientMotionEnabled -> samplePetMotion(phase, walking.value, dancing.value, jumping.value, resting.value)
            else -> PetMotionFrame()
        }
        // Значение Animatable читается только при рисовании, без пересборки экрана на каждом кадре.
        val frame = if (clock.active && wrongAnswer) motion.copy(head = motion.head + wrongAnswerHeadAngle(headShake.value)) else motion
        deformation.prepare(frame)
        mesh.update(deformation)
        val unit=minOf(size.width,size.height)/1200f
        withTransform({
            translate((size.width-1200*unit)/2,(size.height-1200*unit)/2)
            scale(unit,unit,pivot=Offset.Zero)
        }) {
            if(dark) drawCircle(Brush.radialGradient(listOf(Color(0xFF5EEAD4).copy(alpha=.10f),Color.Transparent),Offset(600f,650f),510f),510f,Offset(600f,650f))
            drawOval(Color(0xFF122130).copy(alpha=if(dark) .28f else .10f),Offset(350f+frame.rootX*1000,1065f),Size(500f,35f))
            withTransform({
                translate(100f+frame.rootX*1000,100f+frame.rootY*1000)
                rotate(frame.rootTilt,Offset(500f,920f))
                val breath = if (ambientMotionEnabled) clock.breath.value else 0f
                scale(1f+breath*.006f,1f-breath*.006f,Offset(500f,920f))
            }) {
                mesh.draw(this,bitmap)
                withTransform({ rotate(frame.head,rig.neck*1000f) }) {
                    eyelids.draw(this,frame,fur)
                    for((item,art) in headwear) {
                        val destination=outfitDestination(item,fit,art)
                        if(art.sheet=="glasses") {
                            val center=(fit.leftEye+fit.rightEye)*500f
                            val angle=atan2(fit.rightEye.y-fit.leftEye.y,fit.rightEye.x-fit.leftEye.x)*180f/PI.toFloat()
                            withTransform({rotate(angle,center)}) {drawAnimalOutfit(sheets.getValue(art.sheet),art,destination)}
                        } else if(item=="hair_bow") {
                            withTransform({rotate(frame.rightEar*bowWeight,rig.rightEar.root*1000f)}) {drawAnimalOutfit(sheets.getValue(art.sheet),art,destination)}
                        } else if (petId == "capybara" && item == "flower_crown") {
                            clipPath(capybaraWreathClip!!) { drawAnimalOutfit(sheets.getValue(art.sheet), art, destination) }
                        } else drawAnimalOutfit(sheets.getValue(art.sheet),art,destination)
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawAnimalOutfit(image: ImageBitmap, art: OutfitArt, destination: androidx.compose.ui.geometry.Rect) {
    val fraction = outfitFrontFraction(art)
    val source = outfitFrontRect(art.source, fraction)
    val front = outfitFrontRect(destination, fraction)
    val left = (source.left * image.width).roundToInt().coerceIn(0, image.width - 1)
    val top = (source.top * image.height).roundToInt().coerceIn(0, image.height - 1)
    val right = (source.right * image.width).roundToInt().coerceIn(left + 1, image.width)
    val bottom = (source.bottom * image.height).roundToInt().coerceIn(top + 1, image.height)
    drawImage(image, srcOffset = IntOffset(left, top), srcSize = IntSize(right - left, bottom - top),
        dstOffset = IntOffset((front.left * 1000).roundToInt(), (front.top * 1000).roundToInt()),
        dstSize = IntSize((front.width * 1000).roundToInt().coerceAtLeast(1), (front.height * 1000).roundToInt().coerceAtLeast(1)),
        colorFilter = if (art.sheet == "neck_black") ColorFilter.tint(Color(0xFF171717), BlendMode.Modulate) else null,
        filterQuality = FilterQuality.High)
}
