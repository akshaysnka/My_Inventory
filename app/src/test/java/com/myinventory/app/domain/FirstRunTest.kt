package com.myinventory.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunTest {
    @Test fun newInstallShowsTheGuide() = assertFalse(FirstRun.quickStartDone(saved = null, databaseExisted = false))

    @Test fun updatingAnAppInUseSkipsTheGuide() = assertTrue(FirstRun.quickStartDone(saved = null, databaseExisted = true))

    @Test fun aSavedAnswerWins() {
        assertTrue(FirstRun.quickStartDone(saved = true, databaseExisted = false))
        assertFalse(FirstRun.quickStartDone(saved = false, databaseExisted = true))
    }
}
