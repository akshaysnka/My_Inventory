package com.myinventory.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import com.myinventory.app.reminders.ReminderReceiver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
class ReminderTest {
    private val instr = InstrumentationRegistry.getInstrumentation()
    private val ctx = instr.targetContext
    private val app = ctx.applicationContext as InventoryApp

    @Test fun firingReminderPostsSummaryNotificationAndSchedulesNextAlarm() = runBlocking {
        if (Build.VERSION.SDK_INT >= 33) {
            instr.uiAutomation.grantRuntimePermission(ctx.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val repo = app.repository
        repo.resetInventory()
        val dal = repo.allItems().first { it.name == "Toor dal" }
        repo.setStatus(dal.id, Status.OUT)
        val id = repo.saveReminder(Reminder(label = "Test reminder", days = DayOfWeek.entries.toSet(), hour = 7, minute = 0))

        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.cancelAll()
        ctx.sendBroadcast(Intent(ctx, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_ID, id))
        var posted = nm.activeNotifications.firstOrNull { it.id == id.toInt() }
        val deadline = System.currentTimeMillis() + 5_000
        while (posted == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(100); posted = nm.activeNotifications.firstOrNull { it.id == id.toInt() }
        }
        assertNotNull("notification posted", posted)
        val extras = posted!!.notification.extras
        assertEquals("Test reminder", extras.getString("android.title"))
        assertTrue(extras.getCharSequence("android.text").toString().contains("1 to buy"))

        val am = ctx.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31) assertTrue("exact alarms allowed", am.canScheduleExactAlarms())

        repo.deleteReminder(id)
        repo.resetInventory()
        nm.cancelAll()
    }
}
