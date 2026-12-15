package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.model.WallyCategory
import com.example.data.model.WallyTransaction
import com.example.data.model.formatMonthLabel
import com.example.ui.components.QuickPreset
import com.example.ui.components.categoryStyleFor
import com.example.ui.theme.WallyDeepGreen
import com.example.ui.theme.WallyGoldBright
import com.example.ui.theme.WallyGoldSoft
import com.example.ui.theme.WallyMint
import com.example.ui.viewmodel.WallyDashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TransactionFilter(val label: String) {
    ALL("All"),
    EXPENSE("Spent"),
    INCOME("Income")
}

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
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Clean Header & Month Switcher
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
                                .size(38.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Hi, ${data.profile?.displayName ?: "Friend"}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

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

            // 2. Start-of-Month Banner (only first week of month when unconfirmed)
            item {
                AnimatedVisibility(visible = data.showMonthlyCheckInBanner) {
                    Surface(
                        color = WallyGoldSoft,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "New month check-in",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF4A3500)
                                )
                                Text(
                                    text = "Confirm income & goal for ${formatMonthLabel(data.selectedMonthKey)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D4300)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onDismissMonthlyBanner) {
                                    Text("Later", color = Color(0xFF5D4300))
                                }
                                Button(
                                    onClick = onOpenMonthlyBudgetDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = WallyDeepGreen,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("monthly_checkin_button")
                                ) {
                                    Text("Set Goal")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Clean Solid Deep-Green Wallet Card
            item {
                Surface(
                    color = WallyDeepGreen,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = if (overBudget) "Over budget by" else "Left to spend",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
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

                            Text(
                                text = "Edit goal",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(onClick = onOpenMonthlyBudgetDialog)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = if (overBudget) Color(0xFFFF8A80)
                                else if (rawProgress > 0.85f) WallyGoldBright
                                else WallyMint,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Spent ${fmt(data.totalMonthExpenses)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "Limit ${fmt(data.budgetGoal)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Income",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = fmt(data.totalMonthlyIncome),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Est. savings",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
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

            // 4. Two Simple Quick-Entry Buttons (Expense / Income)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            onOpenQuickEntry(
                                QuickPreset("", WallyCategory.FOOD, EntryType.EXPENSE)
                            )
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Expense")
                    }

                    OutlinedButton(
                        onClick = {
                            onOpenQuickEntry(
                                QuickPreset("", WallyCategory.SALARY, EntryType.INCOME)
                            )
                        },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Income")
                    }
                }
            }

            // 5. Compact Weekly Status Row (tap for full breakdown, or open Advisor)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onOpenWeeklyInsights)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Last 7 days: ${fmt(data.weeklyStatement.weekSpent)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (data.weeklyStatement.onTrack) "On pace with your monthly budget"
                                else "Slightly above your weekly pace",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (data.weeklyStatement.onTrack) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onOpenAiAssistant) {
                                Text("Ask Wally")
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "View summary",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 6. Clean Entries Header + Minimal Filter Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Entries",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            TransactionFilter.entries.forEach { option ->
                                val selected = filter == option
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shape = MaterialTheme.shapes.extraSmall,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .clickable { filter = option }
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Single Clean Grouped Surface for Transactions (no per-row floating cards)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (filteredTxs.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No entries yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Tap Add Expense or Add Income above. Date and time are added automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredTxs.forEachIndexed { index, tx ->
                                TransactionRow(
                                    tx = tx,
                                    formattedAmount = fmt(tx.amount),
                                    onClick = { onEditTransaction(tx) }
                                )
                                if (index < filteredTxs.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(
    tx: WallyTransaction,
    formattedAmount: String,
    onClick: () -> Unit
) {
    val isIncome = tx.resolvedType() == EntryType.INCOME
    val style = categoryStyleFor(tx.category)
    val dateLabel = remember(tx.occurredAtMillis) {
        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(tx.occurredAtMillis))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("transaction_card_${tx.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = style.color.copy(alpha = 0.12f),
            shape = CircleShape,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.color,
                    modifier = Modifier.size(20.dp)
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
                text = "${tx.category} • $dateLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = if (isIncome) "+$formattedAmount" else "-$formattedAmount",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}
