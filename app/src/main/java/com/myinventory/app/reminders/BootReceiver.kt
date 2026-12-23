package com.myinventory.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.myinventory.app.InventoryApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alarms are cleared on reboot, app update and clock changes; put them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = (context.applicationContext as InventoryApp).repository
        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { repo.rescheduleAll() } finally { pending?.finish() }
        }
    }
}
