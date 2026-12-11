package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.model.currentMonthKey
import com.example.data.model.isFirstWeekOfMonth
import com.example.data.preferences.NotificationPrefsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WallyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(WallyNotificationHelper.EXTRA_NOTIFICATION_TYPE) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = NotificationPrefsDataStore(context.applicationContext)
                val snapshot = store.getSnapshot()
                when (type) {
                    WallyNotificationHelper.TYPE_EXPENSE_REMINDER -> {
                        if (snapshot.reminderEnabled) {
                            WallyNotificationHelper.showExpenseReminderNotification(
                                context = context.applicationContext,
                                intervalHours = snapshot.reminderIntervalHours
                            )
                        }
                    }

                    WallyNotificationHelper.TYPE_WEEKLY_STATEMENT -> {
                        if (snapshot.weeklyStatementEnabled) {
                            WallyNotificationHelper.showWeeklyStatementNotification(
                                context = context.applicationContext,
                                summaryLine = snapshot.weeklySummaryLine,
                                goalTip = snapshot.weeklyGoalTip
                            )
                        }
                    }

                    WallyNotificationHelper.TYPE_MONTHLY_PROMPT -> {
                        val monthKey = currentMonthKey()
                        if (snapshot.monthlyPromptEnabled &&
                            isFirstWeekOfMonth() &&
                            snapshot.lastMonthlyPromptedMonth != monthKey
                        ) {
                            WallyNotificationHelper.showMonthlyIncomePromptNotification(
                                context = context.applicationContext
                            )
                            store.markMonthlyPromptSent(monthKey)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
