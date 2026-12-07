package com.learnlock.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GreetingMotionTest {
    @Test fun greetingEntersOnceAndLandsOnAQuietRaisedPaw() {
        assertEquals(greetingPose(0f), greetingPose(-1f))
        assertEquals(greetingPose(1f), greetingPose(2f))
        assertEquals(0f, greetingPose(0f).entrance, .0001f)
        assertEquals(1f, greetingPose(1f).entrance, .0001f)
        assertEquals(0f, greetingPose(1f).offsetY, .0001f)
        assertEquals(1f, greetingPose(1f).scaleX, .0001f)
        assertEquals(1f, greetingPose(1f).scaleY, .0001f)
        assertEquals(60f, greetingPose(1f).armDegrees, .001f)
    }

    @Test fun raisingAndWavingNeverJumpOrSwingBehindTheBody() {
        var previous = greetingPose(0f)
        for (frame in 1..1000) {
            val pose = greetingPose(frame / 1000f)
            assertTrue(pose.entrance >= previous.entrance)
            assertTrue(pose.armDegrees in 49.9f..152.1f)
            assertTrue(abs(pose.armDegrees - previous.armDegrees) < 3f)
            previous = pose
        }
    }
    @Test fun kittenJumpsAndSettlesBeforeRaisingItsPawOrShowingHello() {
        assertTrue(greetingPose(0f).offsetY > 1200f)
        assertTrue(greetingPose(GreetingTiming.apex).offsetY < 0f)
        assertEquals(0f,greetingPose(GreetingTiming.landed).offsetY,.001f)
        val landing=greetingPose((GreetingTiming.landed+GreetingTiming.settled)/2)
        assertTrue(landing.scaleX > 1f && landing.scaleY < 1f)
        for(frame in 0 until 440) {
            val pose=greetingPose(frame/1000f)
            assertEquals(152f,pose.armDegrees,.001f)
            assertTrue(!pose.greetingVisible)
        }
        assertTrue(greetingPose(GreetingTiming.hello).greetingVisible)
        assertTrue(greetingPose(.6f).armDegrees < 100f)
    }

    @Test fun flightRisesThenFallsAndGreetingKeepsFeetOnTheGround() {
        var previous=greetingPose(0f).offsetY
        for(frame in 1..220) {
            val y=greetingPose(frame/1000f).offsetY
            assertTrue(y<=previous+.001f)
            previous=y
        }
        for(frame in 221..340) {
            val y=greetingPose(frame/1000f).offsetY
            assertTrue(y>=previous-.001f)
            previous=y
        }
        for(frame in 440..1000) {
            val pose=greetingPose(frame/1000f)
            assertEquals(0f,pose.offsetY,.001f)
            assertEquals(1f,pose.scaleX,.0001f)
            assertEquals(1f,pose.scaleY,.0001f)
        }
    }

}
