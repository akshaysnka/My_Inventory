package com.myinventory.app

import android.app.Application
import com.myinventory.app.data.AppDatabase
import com.myinventory.app.data.Repository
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
    }
}
