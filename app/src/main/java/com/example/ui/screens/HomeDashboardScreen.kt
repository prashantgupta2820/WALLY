package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EntryType
import com.example.data.model.SupportedCurrencies
import com.example.data.model.WallyTransaction
import com.example.data.model.formatMonthLabel
import com.example.ui.components.QuickPreset
import com.example.ui.components.categoryStyleFor
import com.example.ui.components.defaultQuickPresets
import com.example.ui.theme.WallyCoral
import com.example.ui.theme.WallyDeepGreen
import com.example.ui.theme.WallyEmerald
import com.example.ui.theme.WallyForestGreen
import com.example.ui.theme.WallyGold
import com.example.ui.theme.WallyGoldBright
import com.example.ui.theme.WallyGoldSoft
import com.example.ui.theme.WallyMint
import com.example.ui.viewmodel.WallyDashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TransactionFilter { ALL, EXPENSE, INCOME }

@Composable
fun HomeDashboardScreen(
    data: WallyDashboardData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenQuickEntry: (QuickPreset?) -> Unit,
    onEditTransaction: (WallyTransaction) -> Unit,
    onOpenMonthlyBudgetDialog: () -> Unit,
    onDismissMonthlyBanner: () -> Unit,
    onOpenWeeklyInsights: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyCode = data.profile?.currencyCode ?: "USD"
    val currencySymbol = data.profile?.currencySymbol ?: "$"
    val fmt = { value: Double -> SupportedCurrencies.format(value, currencyCode, currencySymbol) }

    var filter by remember { mutableStateOf(TransactionFilter.ALL) }
    val filteredTxs = remember(data.monthTransactions, filter) {
        when (filter) {
            TransactionFilter.ALL -> data.monthTransactions
            TransactionFilter.EXPENSE -> data.monthTransactions.filter { it.resolvedType() == EntryType.EXPENSE }
            TransactionFilter.INCOME -> data.monthTransactions.filter { it.resolvedType() == EntryType.INCOME }
        }
    }

    val rawProgress = if (data.budgetGoal > 0.0) {
        (data.totalMonthExpenses / data.budgetGoal).toFloat().coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(),
        label = "budgetProgress"
    )
    val overBudget = data.budgetGoal > 0.0 && data.totalMonthExpenses > data.budgetGoal

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header with Wally Mascot & Month Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.wally_brand_logo),
                            contentDescription = "Wally logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Hi, ${data.profile?.displayName ?: "Friend"}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Monthly Wallet • $currencyCode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onPreviousMonth,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month"
                                )
                            }
                            Text(
                                text = formatMonthLabel(data.selectedMonthKey),
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month"
                                )
                            }
                        }
                    }
                }
            }

            // 2. Start-of-Month Check-In Banner (1st week of the month)
            item {
                AnimatedVisibility(visible = data.showMonthlyCheckInBanner) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = WallyGoldSoft),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = Color(0xFF6B4E00)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Start-of-Month Check-In",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF4A3500)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "It's the first week of the month! Confirm this month's income and budget goal so Wally can optimize your savings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF5D4300)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenMonthlyBudgetDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WallyDeepGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("monthly_checkin_button")
                                ) {
                                    Text("Set Income & Goal")
                                }
                                TextButton(onClick = onDismissMonthlyBanner) {
                                    Text("Later", color = Color(0xFF5D4300))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Hero Monthly Overview Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(WallyDeepGreen, WallyForestGreen, WallyEmerald)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (overBudget) "Over Budget By" else "Remaining Budget",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = if (data.budgetGoal > 0.0) {
                                            fmt(kotlin.math.abs(data.remainingBudget))
                                        } else {
                                            fmt(data.projectedSavings)
                                        },
                                        style = MaterialTheme.typography.displayMedium,
                                        color = if (overBudget) Color(0xFFFFB4AB) else WallyGoldBright
                                    )
                                }

                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable(onClick = onOpenMonthlyBudgetDialog)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit monthly income and budget goal",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Edit Goal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Spent ${fmt(data.totalMonthExpenses)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = "Goal ${fmt(data.budgetGoal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = if (overBudget) Color(0xFFFF8A80)
                                    else if (rawProgress > 0.85f) WallyGoldBright
                                    else WallyMint,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.13f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Monthly Income",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = fmt(data.totalMonthlyIncome),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.13f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Projected Savings",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = fmt(data.projectedSavings),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = WallyMint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Easy Entry Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Easy Entry",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = { onOpenQuickEntry(null) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom Entry")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        defaultQuickPresets.forEach { preset ->
                            val style = categoryStyleFor(preset.category.displayName)
                            AssistChip(
                                onClick = { onOpenQuickEntry(preset) },
                                label = { Text("+ ${preset.title}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = style.color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        }
                    }
                }
            }

            // 5. Weekly Statement Preview + AI Helper Row
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    onClick = onOpenWeeklyInsights,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Weekly Statement",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                color = if (data.weeklyStatement.onTrack) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = if (data.weeklyStatement.onTrack) "On Track" else "Over Weekly Pace",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (data.weeklyStatement.onTrack) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Spent ${fmt(data.weeklyStatement.weekSpent)} in the last 7 days" +
                                if (data.weeklyStatement.topCategory != null)
                                    " • Top: ${data.weeklyStatement.topCategory}"
                                else "",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = data.weeklyStatement.actionGuidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenWeeklyInsights,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Full Breakdown")
                            }
                            Button(
                                onClick = onOpenAiAssistant,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ask Wally")
                            }
                        }
                    }
                }
            }

            // 6. Recent Entries Header + Filter
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Entries (${filteredTxs.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TransactionFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = {
                                    Text(
                                        when (option) {
                                            TransactionFilter.ALL -> "All"
                                            TransactionFilter.EXPENSE -> "Spent"
                                            TransactionFilter.INCOME -> "Income"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (filteredTxs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = WallyGold,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No entries for ${formatMonthLabel(data.selectedMonthKey)} yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Tap a quick preset above or the + Easy Entry button to log your first expense or income.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTxs, key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        formattedAmount = fmt(tx.amount),
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: WallyTransaction,
    formattedAmount: String,
    onClick: () -> Unit
) {
    val isIncome = tx.resolvedType() == EntryType.INCOME
    val style = categoryStyleFor(tx.category)
    val dateLabel = remember(tx.occurredAtMillis) {
        SimpleDateFormat("MMM d • h:mm a", Locale.US).format(Date(tx.occurredAtMillis))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transaction_card_${tx.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = style.color.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = null,
                        tint = style.color,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (tx.note.isNotBlank()) "${tx.category} • ${tx.note}" else "${tx.category} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = if (isIncome) "+$formattedAmount" else "-$formattedAmount",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) WallyForestGreen else WallyCoral
            )
        }
    }
}
