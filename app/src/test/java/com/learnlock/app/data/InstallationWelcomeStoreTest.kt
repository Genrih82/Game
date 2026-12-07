package com.learnlock.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class InstallationWelcomeStoreTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun freshInstallShowsWelcome() {
        assertFalse(InstallationWelcomeStore(files.newFolder("no_backup")).isCompleted())
    }

    @Test fun completionSurvivesRestartWithinSameInstallation() {
        val directory = files.newFolder("no_backup")
        InstallationWelcomeStore(directory).markCompleted()
        assertTrue(InstallationWelcomeStore(directory).isCompleted())
    }

    @Test fun restoredLegacyPreferencesDoNotSkipWelcome() {
        val app = files.newFolder("restored")
        File(app, "shared_prefs").mkdirs()
        File(app, "shared_prefs/onboarding.xml").writeText("<map><boolean name=\"welcome_completed\" value=\"true\" /></map>")
        assertFalse(InstallationWelcomeStore(File(app, "no_backup")).isCompleted())
    }

    @Test fun reinstallAndDataResetRequireWelcomeAgain() {
        val first = files.newFolder("first_install_no_backup")
        InstallationWelcomeStore(first).markCompleted()
        assertFalse(InstallationWelcomeStore(files.newFolder("second_install_no_backup")).isCompleted())
        first.deleteRecursively()
        assertFalse(InstallationWelcomeStore(first).isCompleted())
    }

    @Test fun partialOrInvalidWriteDoesNotSkipWelcome() {
        val directory = files.newFolder("no_backup")
        File(directory, "welcome_completed_v1.tmp").writeText("completed")
        assertFalse(InstallationWelcomeStore(directory).isCompleted())
        File(directory, "welcome_completed_v1").writeText("incomplete")
        assertFalse(InstallationWelcomeStore(directory).isCompleted())
    }

    @Test fun completingTwiceIsSafeAndDoesNotChangeOtherData() {
        val directory = files.newFolder("no_backup")
        val other = File(directory, "other_data").apply { writeText("preserved") }
        val store = InstallationWelcomeStore(directory)
        store.markCompleted()
        store.markCompleted()
        assertTrue(store.isCompleted())
        assertTrue(other.readText() == "preserved")
    }
}
