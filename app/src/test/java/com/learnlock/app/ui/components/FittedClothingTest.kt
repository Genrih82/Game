package com.learnlock.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FittedClothingTest {
    @Test fun fittingMeshNeverFoldsForAnyAnimalOrGarment() {
        for ((petId, fit) in petArtFits) for ((id, art) in outfitArtSprites.filterValues { it.sheet == "body" }) {
            val mesh = buildClothingMesh(id, fit, art, petId)
            assertTrue("$petId/$id empty mesh", mesh.indices.isNotEmpty())
            for (triangle in mesh.indices.chunked(3)) {
                val (a, b, c) = triangle.map { mesh.positions[it] }
                val area = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
                assertTrue("$petId/$id folds at $triangle", area > 0f)
            }
        }
        ClothingReviewExport.write()
    }

    @Test fun sleevesFollowTheDownwardArmsAndEveryPetHasForegroundPaws() {
        assertEquals(petArtFits.keys, petForepaws.keys)
        val fit = petArtFits.getValue("cat")
        val id = "blue_shirt"
        val d = outfitDestination(id, fit, outfitArtSprites.getValue(id))
        val rig = petArmRigs.getValue("cat")
        val sleeve = sleeveFit(id)!!
        val actual = clothingSurfacePoint(id, d, sleeve.cuff.x, sleeve.cuff.y, rig)
        val expected = rig.leftShoulder + (rig.paws.left - rig.leftShoulder) * sleeve.armFraction
        assertEquals(expected.x, actual.x, .0001f)
        assertEquals(expected.y, actual.y, .0001f)
        assertTrue(sleeveFit("blue_hoodie")!!.armFraction > sleeve.armFraction)
        assertTrue(d.bottom < fit.body.bottom)
        for ((_, paws) in petForepaws) {
            assertTrue(paws.left.x < paws.right.x)
            assertTrue(paws.radius.x > 0 && paws.radius.y > 0)
        }
    }
    @Test fun bothCuffsMeetTheArmsForEveryPetAndSleevedGarment() {
        for ((petId, fit) in petArtFits) for ((id, art) in outfitArtSprites.filterValues { it.sheet == "body" }) {
            val sleeve = sleeveFit(id) ?: continue
            val rig = petArmRigs.getValue(petId)
            val d = outfitDestination(id, fit, art)
            for (right in listOf(false, true)) {
                val u = if (right) 1f - sleeve.cuff.x else sleeve.cuff.x
                val actual = clothingSurfacePoint(id, d, u, sleeve.cuff.y, rig)
                val shoulder = if (right) rig.rightShoulder else rig.leftShoulder
                val paw = if (right) rig.paws.right else rig.paws.left
                val expected = shoulder + (paw - shoulder) * sleeve.armFraction
                assertEquals("$petId/$id cuff x", expected.x, actual.x, .001f)
                assertEquals("$petId/$id cuff y", expected.y, actual.y, .001f)
            }
        }
    }

    @Test fun shouldersMeetSeamsForEverySleevedGarment() {
        for ((petId, fit) in petArtFits) for ((id, art) in outfitArtSprites.filterValues { it.sheet == "body" }) {
            val sleeve = sleeveFit(id) ?: continue
            val rig = petArmRigs.getValue(petId)
            val d = outfitDestination(id, fit, art)
            for (right in listOf(false, true)) {
                val u = if (right) 1f - sleeve.shoulder.x else sleeve.shoulder.x
                val actual = clothingSurfacePoint(id, d, u, sleeve.shoulder.y, rig)
                val expected = if (right) rig.rightShoulder else rig.leftShoulder
                assertEquals("$petId/$id shoulder x", expected.x, actual.x, .005f)
                assertEquals("$petId/$id shoulder y", expected.y, actual.y, .005f)
            }
        }
    }

    @Test fun torsoPanelsFitActualTorsoWithFabricEase() {
        for ((petId, fit) in petArtFits) for ((id, rule) in garmentArtFits) {
            val d = outfitDestination(id, fit, outfitArtSprites.getValue(id))
            val left = clothingSurfacePoint(id, d, .5f - rule.panelHalf, .60f, petArmRigs.getValue(petId))
            val right = clothingSurfacePoint(id, d, .5f + rule.panelHalf, .60f, petArmRigs.getValue(petId))
            // Рамка body включает лапы. Проверяется измеренное туловище, а не эта рамка.
            assertTrue("$petId/$id tight", right.x - left.x >= fit.torsoWidth * 1.04f)
            assertTrue("$petId/$id oversized", right.x - left.x <= fit.torsoWidth * 1.18f)
        }
    }

    @Test fun cuffsStayAttachedInEveryActivity() {
        for ((petId, skeleton) in petSkeletons) for ((id, rule) in garmentArtFits) {
            val sleeve = rule.sleeve ?: continue
            val fit = skeleton.fit
            val d = outfitDestination(id, fit, outfitArtSprites.getValue(id))
            val deformation = PetDeformation(skeleton)
            for (activity in 0..4) for (frame in 0..7) {
                deformation.prepare(samplePetMotion(frame / 8f, if (activity == 1) 1f else 0f,
                    if (activity == 2) 1f else 0f, if (activity == 3) 1f else 0f, if (activity == 4) 1f else 0f))
                for (right in listOf(false, true)) {
                    val u = if (right) 1 - sleeve.cuff.x else sleeve.cuff.x
                    val p = clothingSurfacePoint(id, d, u, sleeve.cuff.y, skeleton.arms)
                    val shoulder = if (right) skeleton.arms.rightShoulder else skeleton.arms.leftShoulder
                    val paw = if (right) skeleton.arms.paws.right else skeleton.arms.paws.left
                    val expected = shoulder + (paw - shoulder) * sleeve.armFraction
                    val moved = deformation.point(skinWeights(skeleton, p))
                    val target = deformation.point(skinWeights(skeleton, expected))
                    assertEquals("$petId/$id cuff moves x", target.x, moved.x, .002f)
                    assertEquals("$petId/$id cuff moves y", target.y, moved.y, .002f)
                }
            }
        }
    }

    @Test fun jacketNecklineReachesTheNeckWithoutAnOversizedHem() {
        val art = outfitArtSprites.getValue("jacket")
        for ((petId, fit) in petArtFits) {
            val d = outfitDestination("jacket", fit, art)
            val visibleTop = d.top + d.height * outfitFrontFraction(art)
            assertTrue("$petId jacket sits below neck", visibleTop <= fit.neck.top + .012f)
            assertTrue("$petId oversized jacket", d.width <= fit.body.width * 1.50f)
            assertTrue("$petId jacket below body", d.bottom < fit.body.bottom)
        }
    }
    @Test fun overallStrapsRestOnShouldersWithoutMovingButtonsOrBib() {
        val art = outfitArtSprites.getValue("overalls")
        val straps = garmentArtFits.getValue("overalls").straps!!
        for ((petId, fit) in petArtFits) {
            val rig = petArmRigs.getValue(petId)
            val d = outfitDestination("overalls", fit, art)
            for ((u, target) in listOf(straps.anchor.x to fit.shoulderCrests.first,
                    (1 - straps.anchor.x) to fit.shoulderCrests.second)) {
                val actual = clothingSurfacePoint("overalls", d, u, straps.anchor.y, rig)
                assertEquals("$petId strap shoulder x", target.x, actual.x, .00001f)
                assertEquals("$petId strap shoulder y", target.y, actual.y, .00001f)
                val deformation = PetDeformation(petSkeletons.getValue(petId))
                for (activity in 0..4) {
                    deformation.prepare(samplePetMotion(.13f, if (activity == 1) 1f else 0f,
                        if (activity == 2) 1f else 0f, if (activity == 3) 1f else 0f, if (activity == 4) 1f else 0f))
                    val moved = deformation.point(skinWeights(petSkeletons.getValue(petId), actual))
                    val shoulder = deformation.point(skinWeights(petSkeletons.getValue(petId), target))
                    assertEquals("$petId moving strap x", shoulder.x, moved.x, .00001f)
                    assertEquals("$petId moving strap y", shoulder.y, moved.y, .00001f)
                }
            }
            // Координаты застёжек сняты с рисунка комбинезона, ниже подвижной части.
            for ((u, v) in listOf(.32f to .30f, .68f to .30f, .5f to .60f)) {
                val before = clothingBasePoint("overalls", d, u, v)
                val after = clothingSurfacePoint("overalls", d, u, v, rig)
                assertEquals("$petId fixed clasp/bib x", before.x, after.x, .00001f)
                assertEquals("$petId fixed clasp/bib y", before.y, after.y, .00001f)
            }
        }
    }
}
