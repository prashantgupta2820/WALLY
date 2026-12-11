package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SupportedCurrencies
import com.example.notifications.WallyNotificationHelper
import com.example.ui.viewmodel.WallyDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    data: WallyDashboardData,
    userEmail: String?,
    onOpenCurrencyPicker: () -> Unit,
    onOpenMonthlyBudgetDialog: () -> Unit,
    onUpdateNotificationSettings: (
        reminderEnabled: Boolean,
        reminderIntervalHours: Int,
        weeklyStatementEnabled: Boolean,
        monthlyPromptEnabled: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = data.profile
    val reminderEnabled = profile?.reminderEnabled ?: true
    val reminderHours = profile?.reminderIntervalHours ?: 6
    val weeklyEnabled = profile?.weeklyStatementEnabled ?: true
    val monthlyEnabled = profile?.monthlyPromptEnabled ?: true

    val currencyCode = profile?.currencyCode ?: "USD"
    val currencySymbol = profile?.currencySymbol ?: "$"
    val currencyOption = SupportedCurrencies.findByCode(currencyCode)

    var hasNotifPermission by remember {
        mutableStateOf(WallyNotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Settings & Reminders",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = userEmail ?: "Signed in with Google",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Notification Permission Prompt (Android 13+)
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Allow notifications for 6-hour expense check-ins, weekly statements, and monthly reminders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            // 2. Currency & Monthly Budget
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenCurrencyPicker)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CurrencyExchange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Display Currency",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${currencyOption.flagEmoji} ${currencyOption.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "$currencyCode ($currencySymbol)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenMonthlyBudgetDialog)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Monthly Income & Budget Goal",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Income ${
                                            SupportedCurrencies.format(
                                                data.totalMonthlyIncome,
                                                currencyCode,
                                                currencySymbol
                                            )
                                        } • Goal ${
                                            SupportedCurrencies.format(
                                                data.budgetGoal,
                                                currencyCode,
                                                currencySymbol
                                            )
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 3. Smart Notification Scheduler
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Notification Schedule",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        // Daily/Periodic Expense Reminder
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Expense Entry Reminders",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Reminds you every $reminderHours hours to log any expenses.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationSettings(
                                        enabled,
                                        reminderHours,
                                        weeklyEnabled,
                                        monthlyEnabled
                                    )
                                },
                                modifier = Modifier.testTag("switch_expense_reminders")
                            )
                        }

                        if (reminderEnabled) {
                            Text(
                                text = "Reminder Interval",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2, 4, 6, 8, 12, 24).forEach { hours ->
                                    val label = if (hours == 24) "24h (Daily)" else "Every ${hours}h"
                                    FilterChip(
                                        selected = reminderHours == hours,
                                        onClick = {
                                            onUpdateNotificationSettings(
                                                true,
                                                hours,
                                                weeklyEnabled,
                                                monthlyEnabled
                                            )
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        // Weekly Statement
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Weekly Financial Statement",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Shares weekly expenses & action steps for your budget goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = weeklyEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationSettings(
                                        reminderEnabled,
                                        reminderHours,
                                        enabled,
                                        monthlyEnabled
                                    )
                                },
                                modifier = Modifier.testTag("switch_weekly_statement")
                            )
                        }

                        HorizontalDivider()

                        // Monthly Prompt
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Start-of-Month Check-In",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Prompts during week 1 of each month for income, budget goal & savings tips.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = monthlyEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationSettings(
                                        reminderEnabled,
                                        reminderHours,
                                        weeklyEnabled,
                                        enabled
                                    )
                                },
                                modifier = Modifier.testTag("switch_monthly_prompt")
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = "Preview Notifications Now",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        WallyNotificationHelper.showExpenseReminderNotification(
                                            context = context,
                                            intervalHours = reminderHours
                                        )
                                    }
                                }
                            ) {
                                Text("Test ${reminderHours}h Reminder")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val spentFmt = SupportedCurrencies.format(
                                            data.weeklyStatement.weekSpent,
                                            currencyCode,
                                            currencySymbol
                                        )
                                        val top = data.weeklyStatement.topCategory ?: "daily expenses"
                                        WallyNotificationHelper.showWeeklyStatementNotification(
                                            context = context,
                                            summaryLine = "Spent $spentFmt this week (top: $top).",
                                            goalTip = data.weeklyStatement.actionGuidance
                                        )
                                    }
                                }
                            ) {
                                Text("Test Weekly Statement")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        WallyNotificationHelper.showMonthlyIncomePromptNotification(context)
                                    }
                                }
                            ) {
                                Text("Test Monthly Prompt")
                            }
                        }
                    }
                }
            }

            // 4. Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}
