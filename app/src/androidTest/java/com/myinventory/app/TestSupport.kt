package com.myinventory.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.ui.test.SemanticsMatcher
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
import kotlinx.coroutines.runBlocking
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

fun AndroidComposeTestRule<*, *>.waitFor(m: SemanticsMatcher, timeoutMs: Long = 10_000) = waitUntil(timeoutMs) {
    runCatching { onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
}

fun AndroidComposeTestRule<*, *>.waitGone(m: SemanticsMatcher, timeoutMs: Long = 10_000) = waitUntil(timeoutMs) {
    runCatching { onAllNodes(m).fetchSemanticsNodes().isEmpty() }.getOrDefault(false)
}

fun AndroidComposeTestRule<*, *>.tapRoutine(tag: String) {
    onNodeWithTag(tag).performScrollTo().performClick()
}
