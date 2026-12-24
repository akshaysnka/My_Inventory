package com.myinventory.app

import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.myinventory.app.domain.FirstRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The guide shown on a new install. Each test starts as if the app had never been opened. */
@RunWith(AndroidJUnit4::class)
class QuickStartTest {
    @get:Rule(order = 0) val awake = AwakeRule(quickStartDone = false)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    private val prefs get() = instrumentation.targetContext.getSharedPreferences(FirstRun.PREFS, Context.MODE_PRIVATE)
    private val done get() = prefs.getBoolean(FirstRun.KEY_QUICK_START_DONE, false)

    @Before fun setUp() = freshData()

    private fun launch(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

    private fun assertGuideShown() = compose.onNodeWithTag("quick_start").assertIsDisplayed()
    private fun assertGuideHidden() {
        compose.waitForIdle()
        compose.onNodeWithTag("quick_start").assertDoesNotExist()
    }

    @Test fun showsOnFirstLaunchAndNeverAgainAfterContinue() {
        launch().use {
            assertGuideShown()
            compose.onNodeWithText("Welcome to Inventory").assertIsDisplayed()
            compose.onNodeWithTag("quick_start_dont_show").assertIsOn()
            compose.onNodeWithTag("quick_start_continue").performClick()
            assertGuideHidden()
            compose.onNodeWithTag("tab_INVENTORY").assertIsDisplayed()
        }
        assertTrue(done)
        launch().use { assertGuideHidden() }
        launch().use { assertGuideHidden() }
    }

    @Test fun untickingShowsItAgainNextLaunch() {
        launch().use {
            compose.onNodeWithTag("quick_start_dont_show").performClick().assertIsOff()
            compose.onNodeWithTag("quick_start_continue").performClick()
            assertGuideHidden()
        }
        assertFalse(done)
        launch().use {
            assertGuideShown()
            compose.onNodeWithTag("quick_start_dont_show").assertIsOn()
            compose.onNodeWithTag("quick_start_continue").performClick()
            assertGuideHidden()
        }
        assertTrue(done)
    }

    @Test fun backClosesItForNowOnly() {
        launch().use {
            assertGuideShown()
            Espresso.pressBack()
            assertGuideHidden()
            assertEquals(androidx.lifecycle.Lifecycle.State.RESUMED, it.state)
        }
        assertFalse(done)
        launch().use { assertGuideShown() }
    }

    @Test fun rotatingKeepsTheGuideAndDoesNotBringItBack() {
        launch().use { scenario ->
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            compose.waitForIdle()
            assertGuideShown()
            compose.onNodeWithTag("quick_start_dont_show").assertIsDisplayed().performClick()
            compose.onNodeWithTag("quick_start_continue").assertIsDisplayed().performClick()
            assertGuideHidden()
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            compose.waitForIdle()
            assertGuideHidden()
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }

    @Test fun canBeReopenedFromRoutineWithoutTheCheckbox() {
        prefs.edit().putBoolean(FirstRun.KEY_QUICK_START_DONE, true).commit()
        launch().use {
            assertGuideHidden()
            compose.onNodeWithTag("tab_ROUTINE").performClick()
            compose.onNodeWithTag("open_quick_start").performScrollTo().performClick()
            assertGuideShown()
            compose.onNodeWithTag("quick_start_dont_show").assertDoesNotExist()
            compose.onNodeWithTag("quick_start_continue").performClick()
            assertGuideHidden()
        }
        assertTrue(done)
    }
}
