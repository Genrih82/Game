package com.learnlock.app.ui.components

import com.learnlock.app.data.kittenAccessories
import com.learnlock.app.data.slimePets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetArtContractTest {
    @Test fun everyPurchasablePetHasItsOwnArtAndFit() {
        assertEquals(slimePets.map { it.id }.toSet(), petArtFits.keys)
        assertEquals(slimePets.size, petArtFits.values.map { it.resource }.toSet().size)
    }

    @Test fun everyPreviouslyPurchasableItemHasNewArtwork() {
        assertEquals(kittenAccessories.map { it.id }.toSet(), outfitArtSprites.keys)
        assertTrue(outfitArtSprites.values.all { it.sheet in outfitArtSheets })
    }

    @Test fun everySpriteAndFitStaysInsideTheCharacterViewport() {
        for ((petId, fit) in petArtFits) for ((id, art) in outfitArtSprites) {
            assertTrue("source $id", art.source.left >= 0 && art.source.top >= 0 && art.source.right <= 1 && art.source.bottom <= 1)
            val r = outfitDestination(id, fit, art)
            assertTrue("positive size $petId/$id", r.width > 0 && r.height > 0)
            assertTrue("viewport $petId/$id $r", r.left >= -.10f && r.top >= -.10f && r.right <= 1.10f && r.bottom <= 1.10f)
        }
    }
    @Test fun hatsStayAboveEyesOnEveryPet() {
        for ((petId, fit) in petArtFits) for (id in listOf("party_hat", "crown", "cap", "beanie", "wizard_hat")) {
            val art = outfitArtSprites[id] ?: continue
            val r = outfitDestination(id, fit, art)
            val contactY = r.top + r.height * headwearContactFraction(id)
            assertTrue("hat covers eyes $petId/$id", contactY <= minOf(fit.leftEye.y, fit.rightEye.y) - .07f)
        }
    }

    @Test fun hiddenRearArcsDoNotStretchFrontAccessories() {
        for (id in listOf("flower_crown", "scarf", "tie", "medal", "jacket")) {
            val art = outfitArtSprites.getValue(id)
            val fraction = outfitFrontFraction(art)
            assertTrue("rear is hidden $id", fraction > 0f && fraction < 1f)
            for (fit in petArtFits.values) {
                val full = outfitDestination(id, fit, art)
                val front = outfitFrontRect(full, fraction)
                val source = outfitFrontRect(art.source, fraction)
                assertEquals(full.bottom, front.bottom, .00001f)
                assertEquals(full.height / art.source.height, front.height / source.height, .00001f)
            }
        }
    }
    @Test fun neckAccessoriesStartAtTheNeckRatherThanTheBelly() {
        for ((petId, fit) in petArtFits) for (id in listOf("star_pendant", "scarf", "medal")) {
            val art = outfitArtSprites.getValue(id)
            val full = outfitDestination(id, fit, art)
            val visible = outfitFrontRect(full, outfitFrontFraction(art))
            if (id == "medal") {
                assertTrue("$petId medal lowered but stays on neck", visible.top > fit.neck.top && visible.top < fit.neck.bottom)
            } else {
                assertEquals("$petId/$id neck edge", fit.neck.top, visible.top, .00001f)
            }
            assertEquals("$petId/$id center", fit.neck.center.x, visible.center.x, .00001f)
            assertTrue("$petId/$id too wide", visible.width <= fit.neck.width * 1.13f)
            assertTrue("$petId/$id covers belly", visible.bottom < fit.body.top + fit.body.height * .80f)
        }
        ClothingReviewExport.writeNeckAccessories()
    }

    @Test fun pendantsFitSmallPetsAndKeepLargePetsSizing() {
        val art = outfitArtSprites.getValue("star_pendant")
        for ((petId, fit) in petArtFits) {
            val width = outfitDestination("star_pendant", fit, art).width
            val oldWidth = fit.body.width * .65f
            if (petId in setOf("panda", "capybara")) {
                assertEquals("$petId original size", oldWidth, width, .015f)
            } else {
                assertTrue("$petId pendant not reduced", width <= oldWidth * .81f)
            }
        }
    }
    @Test fun wreathsStayVisibleAndHatEdgesReachMeasuredForeheads() {
        // Измеренные на исходных рисунках области лба, ниже первых прядей шерсти.
        val foreheads = mapOf("cat" to .10f.. .16f, "dog" to .09f.. .15f,
            "mouse" to .17f.. .23f, "capybara" to .10f.. .15f,
            "rabbit" to .24f.. .29f, "fox" to .16f.. .21f, "panda" to .10f.. .15f)
        for ((petId, fit) in petArtFits) {
            for (id in listOf("crown", "cap", "beanie", "party_hat", "wizard_hat")) {
                val d = outfitDestination(id, fit, outfitArtSprites.getValue(id))
                val contact = d.top + d.height * headwearContactFraction(id)
                assertTrue("floating hat $petId/$id", contact in foreheads.getValue(petId))
            }
            val art = outfitArtSprites.getValue("flower_crown")
            val wreath = outfitFrontRect(outfitDestination("flower_crown", fit, art), outfitFrontFraction(art))
            assertTrue("wreath flattened $petId", wreath.height >= .12f)
        }
    }
}
