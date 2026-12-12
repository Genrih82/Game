package com.learnlock.app.ui.components

import com.learnlock.app.data.PetTrick
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class PetSkeletonTest {
    @Test fun waveMovesThePawVisiblyBackAndForthForEveryPet() {
        for ((pet, rig) in petSkeletons) {
            val deformation = PetDeformation(rig)
            val positions = (0..120).map { index ->
                deformation.prepare(samplePetTrick(PetTrick.WAVE, index / 120f))
                deformation.point(skinWeights(rig,rig.arms.paws.right))
            }
            val origin = positions.first()
            val distance = positions.maxOf { hypot(it.x - origin.x, it.y - origin.y) }
            val travel = positions.zipWithNext().sumOf { (a,b) -> hypot(b.x-a.x,b.y-a.y).toDouble() }
            assertTrue("$pet wave must move the paw visibly: $distance", distance > .025f)
            assertTrue("$pet wave must repeat: $travel", travel > .09)
        }
    }
    @Test fun everyPetHasAnatomyAndNeutralPosePreservesItsArtwork() {
        assertEquals(petArtFits.keys,petSkeletons.keys)
        for(rig in petSkeletons.values) {
            val deformation=PetDeformation(rig)
            deformation.prepare(PetMotionFrame())
            for(y in 0..20) for(x in 0..20) {
                val p=Offset(x/20f,y/20f)
                val actual=deformation.point(skinWeights(rig,p))
                assertEquals(p.x,actual.x,.000001f)
                assertEquals(p.y,actual.y,.000001f)
            }
        }
    }

    @Test fun walkingAlternatesFeetAndDancingMovesBothForepaws() {
        val walk=samplePetMotion(1f/24f,1f,0f,0f,0f)
        assertTrue(walk.leftLeg*walk.rightLeg<0f)
        assertTrue(walk.leftLift>0f && walk.rightLift==0f)
        for(rig in petSkeletons.values) {
            val d=PetDeformation(rig)
            d.prepare(samplePetMotion(1f/32f,0f,1f,0f,0f))
            for(p in listOf(rig.arms.paws.left,rig.arms.paws.right)) {
                val moved=d.point(skinWeights(rig,p))
                assertTrue(hypot(moved.x-p.x,moved.y-p.y)>.001f)
            }
        }
    }

    @Test fun everyAnimationLoopLandsWithoutAJumpAndBlinkHasAClosedFrame() {
        for(rig in petSkeletons.values) for(activity in 0..4) {
            fun frame(p: Float)=samplePetMotion(p,if(activity==1)1f else 0f,if(activity==2)1f else 0f,
                if(activity==3)1f else 0f,if(activity==4)1f else 0f)
            val d=PetDeformation(rig)
            for(p in listOf(rig.leftFoot,rig.rightFoot,rig.arms.paws.left,rig.arms.paws.right,rig.fit.leftEye)) {
                val w=skinWeights(rig,p)
                d.prepare(frame(0f));val start=d.point(w)
                d.prepare(frame(1f));val end=d.point(w)
                assertTrue(abs(start.x-end.x)<.00001f && abs(start.y-end.y)<.00001f)
            }
        }
        assertEquals(1f,samplePetMotion(.43f,0f,0f,0f,0f).blink,.0001f)
        assertEquals(0f,samplePetMotion(0f,0f,0f,0f,0f).blink,.0001f)
        assertTrue(samplePetMotion(.71f,0f,1f,0f,0f).wink>.99f)
    }

    @Test fun wrongAnswerShakeAlternatesAndReturnsToNeutral() {
        assertEquals(0f, wrongAnswerHeadAngle(0f), 0f)
        assertEquals(0f, wrongAnswerHeadAngle(1f), 0f)
        val angles = (0..100).map { wrongAnswerHeadAngle(it / 100f) }
        assertTrue(angles.any { it > 5f } && angles.any { it < -5f })
        assertTrue(angles.all { it.isFinite() && abs(it) <= 6f })
    }

    @Test fun wrongAnswerShakeMovesHeadButKeepsFeetAndMeshIntact() {
        val cols = 20
        val rows = 24
        for ((pet, rig) in petSkeletons) {
            val weights = Array((cols + 1) * (rows + 1)) { i ->
                skinWeights(rig, Offset((i % (cols + 1)).toFloat() / cols, (i / (cols + 1)).toFloat() / rows))
            }
            val d = PetDeformation(rig)
            for (frame in 0..30) {
                d.prepare(PetMotionFrame(head = wrongAnswerHeadAngle(frame / 30f)))
                for (foot in listOf(rig.leftFoot, rig.rightFoot)) {
                    val actual = d.point(skinWeights(rig, foot))
                    assertEquals("$pet foot x", foot.x, actual.x, .000001f)
                    assertEquals("$pet foot y", foot.y, actual.y, .000001f)
                }
                val points = weights.map { d.point(it) }
                fun area(a: Offset, b: Offset, c: Offset) = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
                for (y in 0 until rows) for (x in 0 until cols) {
                    val i = y * (cols + 1) + x
                    assertTrue("$pet shake mesh $frame/$x/$y",
                        area(points[i], points[i + 1], points[i + cols + 1]) > 0f &&
                        area(points[i + 1], points[i + cols + 2], points[i + cols + 1]) > 0f)
                }
            }
            d.prepare(PetMotionFrame(head = wrongAnswerHeadAngle(.375f)))
            val eye = d.point(skinWeights(rig, rig.fit.leftEye))
            assertTrue("$pet head must move", hypot(eye.x - rig.fit.leftEye.x, eye.y - rig.fit.leftEye.y) > .005f)
        }
    }

    @Test fun learnedTricksReturnToNeutralAndKeepEveryPetMeshIntact() {
        val cols = 20
        val rows = 24
        for (trick in PetTrick.entries) {
            assertEquals(PetMotionFrame(), samplePetTrick(trick, 0f))
            assertEquals(PetMotionFrame(), samplePetTrick(trick, 1f))
            for ((pet, rig) in petSkeletons) {
                val weights = Array((cols + 1) * (rows + 1)) { i ->
                    skinWeights(rig, Offset((i % (cols + 1)).toFloat() / cols, (i / (cols + 1)).toFloat() / rows))
                }
                val deformation = PetDeformation(rig)
                for (frame in 0..30) {
                    deformation.prepare(samplePetTrick(trick, frame / 30f))
                    val points = weights.map { deformation.point(it) }
                    fun area(a: Offset, b: Offset, c: Offset) = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
                    for (y in 0 until rows) for (x in 0 until cols) {
                        val i = y * (cols + 1) + x
                        assertTrue("$pet $trick frame $frame at $x/$y",
                            area(points[i], points[i + 1], points[i + cols + 1]) > 0f &&
                            area(points[i + 1], points[i + cols + 2], points[i + cols + 1]) > 0f)
                    }
                }
            }
        }
    }

    @Test fun skinMeshStaysContinuousAndNeverFoldsDuringAnyActivity() {
        val cols=20;val rows=24
        for((pet,rig) in petSkeletons) {
            val weights=Array((cols+1)*(rows+1)) { i->skinWeights(rig,Offset((i%(cols+1)).toFloat()/cols,(i/(cols+1)).toFloat()/rows)) }
            val points=Array(weights.size) { Offset.Zero }
            val d=PetDeformation(rig)
            for(activity in 0..4) for(frame in 0..23) {
                d.prepare(samplePetMotion(frame/24f,if(activity==1)1f else 0f,if(activity==2)1f else 0f,
                    if(activity==3)1f else 0f,if(activity==4)1f else 0f))
                for(i in weights.indices) points[i]=d.point(weights[i])
                fun area(a: Offset,b: Offset,c: Offset)=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x)
                for(y in 0 until rows) for(x in 0 until cols) {
                    val i=y*(cols+1)+x
                    val a=points[i];val b=points[i+1];val c=points[i+cols+1];val e=points[i+cols+2]
                    assertTrue("$pet activity $activity frame $frame at $x,$y",area(a,b,c)>0f && area(b,e,c)>0f)
                }
            }
        }
    }
}
