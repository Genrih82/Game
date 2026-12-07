package com.learnlock.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FurColoringTest {
    private val fit = petArtFits.getValue("cat")
    private val ginger = FurColoring(fit, "cat", 0xFFCC793E.toInt())

    @Test fun eyesNoseTransparentEdgesAndWhiteChestKeepTheirColors() {
        val greenEye = 0xFF6B851C.toInt()
        assertEquals(greenEye, ginger.pixel(greenEye, fit.leftEye.x, fit.leftEye.y))
        val pinkNose = 0xFFF0958D.toInt()
        assertEquals(pinkNose, ginger.pixel(pinkNose, .52f, .36f))
        assertEquals(0x00123456, ginger.pixel(0x00123456, 0f, 0f))
        val whiteChest = 0xFFF8F0E8.toInt()
        assertEquals(whiteChest, ginger.pixel(whiteChest, .5f, .65f))
    }

    @Test fun grayCoatRemovesOrangeFurWithoutLosingStripesOrAlpha() {
        val gray = FurColoring(fit, "dog", 0xFF888888.toInt())
        val light = gray.pixel(0xFFC08040.toInt(), .3f, .6f)
        val stripe = gray.pixel(0xFF805030.toInt(), .3f, .6f)
        assertEquals((light ushr 16) and 255, (light ushr 8) and 255)
        assertEquals((light ushr 8) and 255, light and 255)
        assertTrue((stripe and 255) < (light and 255))
        val edge = ginger.pixel(0x806F6258.toInt(), .3f, .6f)
        assertEquals(128, edge ushr 24)
        assertNotEquals(0x806F6258.toInt(), edge)
    }

    @Test fun pandasDarkMarkingsStayDarkWhileWhiteFurCanChange() {
        val panda = FurColoring(petArtFits.getValue("panda"), "panda", 0xFFCC793E.toInt())
        assertEquals(0xFF101010.toInt(), panda.pixel(0xFF101010.toInt(), .3f, .6f))
        assertNotEquals(0xFFF0F0F0.toInt(), panda.pixel(0xFFF0F0F0.toInt(), .5f, .6f))
    }
    @Test fun mouseTailAndCapybaraNoseRemainSkinColored() {
        val mouse = FurColoring(petArtFits.getValue("mouse"), "mouse", 0xFF81858E.toInt())
        val pink = 0xFFF08C91.toInt()
        assertEquals(pink, mouse.pixel(pink, .18f, .65f))
        assertEquals(pink, mouse.pixel(pink, .7f, .28f))
        val capyFit = petArtFits.getValue("capybara")
        val capy = FurColoring(capyFit, "capybara", 0xFF81858E.toInt())
        val nose = 0xFF98694C.toInt()
        assertEquals(nose, capy.pixel(nose,
            (capyFit.leftEye.x + capyFit.rightEye.x) / 2,
            (capyFit.leftEye.y + capyFit.rightEye.y) / 2 + .096f))
    }

}
