package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object WallyNotificationHelper {

    const val CHANNEL_EXPENSE_REMINDER = "wally_expense_reminders"
    const val CHANNEL_WEEKLY_STATEMENT = "wally_weekly_statements"
    const val CHANNEL_MONTHLY_CHECKIN = "wally_monthly_checkin"

    const val EXTRA_NOTIFICATION_TYPE = "extra_wally_notification_type"
    const val TYPE_EXPENSE_REMINDER = "expense_reminder"
    const val TYPE_WEEKLY_STATEMENT = "weekly_statement"
    const val TYPE_MONTHLY_PROMPT = "monthly_prompt"

    const val EXTRA_NAV_TARGET = "extra_wally_nav_target"
    const val TARGET_QUICK_ENTRY = "quick_entry"
    const val TARGET_WEEKLY_INSIGHTS = "weekly_insights"
    const val TARGET_MONTHLY_BUDGET = "monthly_budget"

    private const val REQ_CODE_EXPENSE = 1001
    private const val REQ_CODE_WEEKLY = 1002
    private const val REQ_CODE_MONTHLY = 1003

    private const val NOTIF_ID_EXPENSE = 2001
    private const val NOTIF_ID_WEEKLY = 2002
    private const val NOTIF_ID_MONTHLY = 2003

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val expenseChannel = NotificationChannel(
                CHANNEL_EXPENSE_REMINDER,
                "Expense Entry Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Periodic reminders to log recent expenses or income in Wally."
            }

            val weeklyChannel = NotificationChannel(
                CHANNEL_WEEKLY_STATEMENT,
                "Weekly Spending Statements",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Weekly summary of spending by category and steps to reach your budget goal."
            }

            val monthlyChannel = NotificationChannel(
                CHANNEL_MONTHLY_CHECKIN,
                "Monthly Income & Budget Prompts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Start-of-month prompt to enter monthly income, budget goal, and view savings tips."
            }

            manager.createNotificationChannels(
                listOf(expenseChannel, weeklyChannel, monthlyChannel)
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleAll(
        context: Context,
        reminderEnabled: Boolean,
        reminderIntervalHours: Int,
        weeklyStatementEnabled: Boolean,
        monthlyPromptEnabled: Boolean
    ) {
        createChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. Periodic Expense Reminder (default 6 hrs or user-selected interval)
        val expenseIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_EXPENSE,
            Intent(context, WallyReminderReceiver::class.java).apply {
                putExtra(EXTRA_NOTIFICATION_TYPE, TYPE_EXPENSE_REMINDER)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(expenseIntent)
        if (reminderEnabled) {
            val intervalMs = reminderIntervalHours.coerceIn(1, 168) * 60L * 60L * 1000L
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + intervalMs,
                intervalMs,
                expenseIntent
            )
        }

        // 2. Weekly Statement Notification
        val weeklyIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_WEEKLY,
            Intent(context, WallyReminderReceiver::class.java).apply {
                putExtra(EXTRA_NOTIFICATION_TYPE, TYPE_WEEKLY_STATEMENT)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(weeklyIntent)
        if (weeklyStatementEnabled) {
            val nextSunday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 19)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                while (get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY || timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextSunday.timeInMillis,
                AlarmManager.INTERVAL_DAY * 7L,
                weeklyIntent
            )
        }

        // 3. Start-of-Month Check-In (checks daily at 9 AM; fires during first week of month if unconfirmed)
        val monthlyIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_MONTHLY,
            Intent(context, WallyReminderReceiver::class.java).apply {
                putExtra(EXTRA_NOTIFICATION_TYPE, TYPE_MONTHLY_PROMPT)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(monthlyIntent)
        if (monthlyPromptEnabled) {
            val nextMorning = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextMorning.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                monthlyIntent
            )
        }
    }

    fun showExpenseReminderNotification(context: Context, intervalHours: Int) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val launchIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_EXPENSE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_TARGET, TARGET_QUICK_ENTRY)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_EXPENSE_REMINDER)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Wally Check-In: Any expenses?")
            .setContentText("It's been $intervalHours hours — tap to log any recent spending in seconds.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Any coffee, groceries, or bills in the last $intervalHours hours? Log them now to keep your monthly budget spot-on."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(launchIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_EXPENSE, notification)
    }

    fun showWeeklyStatementNotification(
        context: Context,
        summaryLine: String,
        goalTip: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val launchIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_WEEKLY,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_TARGET, TARGET_WEEKLY_INSIGHTS)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WEEKLY_STATEMENT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Your Weekly Wally Statement")
            .setContentText(summaryLine)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText("$summaryLine\nGoal action: $goalTip")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(launchIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_WEEKLY, notification)
    }

    fun showMonthlyIncomePromptNotification(context: Context) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)
        val launchIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_MONTHLY,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NAV_TARGET, TARGET_MONTHLY_BUDGET)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_MONTHLY_CHECKIN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New Month! Set Your Income & Budget Goal")
            .setContentText("Enter this month's income, update your budget goal, and get Wally savings tips.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "First week of the month check-in: enter your monthly income, confirm your spending budget goal, and get fresh savings optimization tips from Wally."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(launchIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_MONTHLY, notification)
    }
}
