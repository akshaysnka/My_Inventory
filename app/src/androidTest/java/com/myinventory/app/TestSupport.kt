package com.myinventory.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.platform.app.InstrumentationRegistry
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.DEFAULT_ITEMS
import com.myinventory.app.domain.DEFAULT_REMINDER
import com.myinventory.app.domain.FirstRun
import kotlinx.coroutines.runBlocking
import android.view.WindowManager
import org.junit.rules.ExternalResource
import java.io.File

val instrumentation: Instrumentation get() = InstrumentationRegistry.getInstrumentation()
val testRepo: Repository get() = (instrumentation.targetContext.applicationContext as InventoryApp).repository

fun freshData() {
    if (Build.VERSION.SDK_INT >= 33) {
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName, android.Manifest.permission.POST_NOTIFICATIONS,
        )
    }
    runBlocking { testRepo.replaceAll(DEFAULT_ITEMS, listOf(DEFAULT_REMINDER)) }
}

fun testFile(name: String): File = File(instrumentation.targetContext.cacheDir, name).apply { parentFile?.mkdirs() }

/** Makes the next system file picker with [action] return [file] (or "cancelled" when null). */
fun stubPicker(action: String, file: File?) {
    val result = if (file == null) Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
    else Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
    Intents.intending(hasAction(action)).respondWith(result)
}

// useUnmergedTree: tags on text inside a tappable row are merged away in the default tree.
fun AndroidComposeTestRule<*, *>.waitFor(m: SemanticsMatcher, timeoutMs: Long = 10_000) = waitUntil(timeoutMs) {
    runCatching { onAllNodes(m, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
}

fun AndroidComposeTestRule<*, *>.waitGone(m: SemanticsMatcher, timeoutMs: Long = 10_000) = waitUntil(timeoutMs) {
    runCatching { onAllNodes(m, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }.getOrDefault(false)
}

/** From the Routine tab: opens Settings if it isn't open yet, then taps [tag] in it. */
fun ComposeTestRule.tapSettings(tag: String) {
    if (onAllNodes(hasTestTag("settings")).fetchSemanticsNodes().isEmpty()) onNodeWithTag("open_settings").performClick()
    waitUntil(5_000) { onAllNodes(hasTestTag("settings")).fetchSemanticsNodes().isNotEmpty() }
    waitForIdle()
    onNodeWithTag(tag).performScrollTo()
    // The page scrolls under the tab bar, so "scrolled into view" can still mean "behind the bar".
    val bar = onNodeWithTag("tab_ROUTINE").fetchSemanticsNode().boundsInRoot.top
    val hidden = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.bottom - bar
    if (hidden > 0) onNodeWithTag("settings").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, hidden + 20f) }
    waitForIdle()
    onNodeWithTag(tag).performClick()
}

/**
 * Wakes and unlocks the phone before the activity launches; phones with short screen timeouts sleep mid-run.
 * Also sets whether the first-run quick start guide has been seen, since it covers the whole screen.
 */
class AwakeRule(private val quickStartDone: Boolean = true) : ExternalResource() {
    override fun before() {
        instrumentation.targetContext.getSharedPreferences(FirstRun.PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putBoolean(FirstRun.KEY_QUICK_START_DONE, quickStartDone).commit()
        listOf("input keyevent KEYCODE_WAKEUP", "wm dismiss-keyguard").forEach {
            instrumentation.uiAutomation.executeShellCommand(it).close()
        }
        Thread.sleep(300)
    }
}

/** Test-only: keep the screen on while the activity is open so the run isn't interrupted. */
fun keepScreenOn(rule: AndroidComposeTestRule<androidx.test.ext.junit.rules.ActivityScenarioRule<MainActivity>, MainActivity>) =
    rule.activityRule.scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }

/** Closes the keyboard first: while it animates the tab bar moves and a tap can miss. */
fun AndroidComposeTestRule<*, *>.goToTab(name: String) {
    androidx.test.espresso.Espresso.closeSoftKeyboard()
    waitForIdle()
    waitUntil(10_000) {
        onNodeWithTag("tab_$name").performClick()
        runCatching {
            onAllNodes(androidx.compose.ui.test.hasTestTag("tab_$name") and androidx.compose.ui.test.isSelected())
                .fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }
}

fun MainActivity.viewModelForTest(): com.myinventory.app.ui.AppViewModel =
    androidx.lifecycle.ViewModelProvider(this)[com.myinventory.app.ui.AppViewModel::class.java]
