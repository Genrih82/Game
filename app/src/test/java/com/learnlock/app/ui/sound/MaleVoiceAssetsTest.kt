package com.learnlock.app.ui.sound

import com.learnlock.app.ui.feedback.AnswerPhrases
import org.junit.Assert.*
import org.junit.Test

class MaleVoiceAssetsTest {
    @Test fun everyDisplayedReactionAndPreviewHasItsOwnMaleRecording() {
        val expected = (AnswerPhrases.praise + AnswerPhrases.support + AnswerPhrases.preview).toSet()
        assertEquals("A changed or new phrase must receive a recording", expected, MaleVoiceAssets.phrases.keys)
        assertEquals(expected.size, MaleVoiceAssets.phrases.values.toSet().size)
        assertTrue(MaleVoiceAssets.phrases.values.all { it != 0 })
    }
}
