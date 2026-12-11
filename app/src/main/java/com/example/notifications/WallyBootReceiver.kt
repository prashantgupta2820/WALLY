package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.preferences.NotificationPrefsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WallyBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = NotificationPrefsDataStore(context.applicationContext).getSnapshot()
                WallyNotificationHelper.scheduleAll(
                    context = context.applicationContext,
                    reminderEnabled = snapshot.reminderEnabled,
                    reminderIntervalHours = snapshot.reminderIntervalHours,
                    weeklyStatementEnabled = snapshot.weeklyStatementEnabled,
                    monthlyPromptEnabled = snapshot.monthlyPromptEnabled
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
