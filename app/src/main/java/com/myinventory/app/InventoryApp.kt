package com.myinventory.app

import android.app.Application
import com.myinventory.app.data.AppDatabase
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.FirstRun
import com.myinventory.app.reminders.ReminderScheduler

class InventoryApp : Application() {
    val database by lazy { AppDatabase.build(this) }
    val repository by lazy {
        val scheduler = ReminderScheduler(this)
        Repository(database) { scheduler.scheduleAll(it) }
    }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannel(this)
        rememberIfAlreadyInUse()
    }

    /** Runs before the database is opened (it opens lazily), so a missing file really means a new install. */
    private fun rememberIfAlreadyInUse() {
        val prefs = getSharedPreferences(FirstRun.PREFS, MODE_PRIVATE)
        if (prefs.contains(FirstRun.KEY_QUICK_START_DONE)) return
        val done = FirstRun.quickStartDone(saved = null, databaseExisted = getDatabasePath(AppDatabase.NAME).exists())
        prefs.edit().putBoolean(FirstRun.KEY_QUICK_START_DONE, done).apply()
    }
}
