package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryBreakdown
import com.example.data.model.SupportedCurrencies
import com.example.data.model.formatMonthLabel
import com.example.ui.components.categoryStyleFor
import com.example.ui.viewmodel.AiStreamState
import com.example.ui.viewmodel.WallyDashboardData
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    data: WallyDashboardData,
    savingsTipsState: AiStreamState,
    onRequestAiSavingsTips: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyCode = data.profile?.currencyCode ?: "USD"
    val currencySymbol = data.profile?.currencySymbol ?: "$"
    val fmt = { value: Double -> SupportedCurrencies.format(value, currencyCode, currencySymbol) }

    var trimPercent by remember { mutableFloatStateOf(15f) }
    val monthlyPotentialGain = data.totalMonthExpenses * (trimPercent / 100f)
    val yearlyPotentialGain = monthlyPotentialGain * 12.0

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Summary",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = formatMonthLabel(data.selectedMonthKey),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Weekly Pace
            item {
                val weekly = data.weeklyStatement
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "Last 7 days",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = fmt(weekly.weekSpent),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Weekly pace",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = fmt(weekly.weeklyAllowance),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (weekly.onTrack) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        WeeklyBarChart(dailyTotals = weekly.dailyTotals)

                        Text(
                            text = weekly.actionGuidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. Category Breakdown
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Spending by category",
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (data.monthCategoryBreakdown.isEmpty()) {
                            Text(
                                text = "Add a few expenses in ${formatMonthLabel(data.selectedMonthKey)} to see where your money goes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryDonutChart(
                                    breakdown = data.monthCategoryBreakdown,
                                    modifier = Modifier.size(116.dp)
                                )
                                Spacer(modifier = Modifier.width(18.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    data.monthCategoryBreakdown.take(5).forEach { item ->
                                        val style = categoryStyleFor(item.category)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(style.color)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = item.category,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Text(
                                                text = "${(item.percentage * 100).roundToInt()}% • ${fmt(item.total)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Savings Optimizer + AI Tips
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Savings planner",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Trim spending by ${trimPercent.roundToInt()}% to save +${fmt(monthlyPotentialGain)}/mo (+${fmt(yearlyPotentialGain)}/yr)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Slider(
                            value = trimPercent,
                            onValueChange = { trimPercent = it },
                            valueRange = 5f..35f,
                            steps = 5
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        when (savingsTipsState) {
                            AiStreamState.Idle -> Unit
                            AiStreamState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Reviewing your month...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            is AiStreamState.Streaming -> {
                                Text(
                                    text = savingsTipsState.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            is AiStreamState.Success -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = savingsTipsState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is AiStreamState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = savingsTipsState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        if (savingsTipsState is AiStreamState.Success) {
                            OutlinedButton(
                                onClick = onRequestAiSavingsTips,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_ai_savings_tips_button")
                            ) {
                                Text("Refresh Savings Tips")
                            }
                        } else {
                            Button(
                                onClick = onRequestAiSavingsTips,
                                enabled = savingsTipsState !is AiStreamState.Loading &&
                                    savingsTipsState !is AiStreamState.Streaming,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_ai_savings_tips_button")
                            ) {
                                Text("Get Personalized Savings Tips")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    breakdown: List<CategoryBreakdown>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 20.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)

        var startAngle = -90f
        breakdown.forEach { item ->
            val sweep = (item.percentage * 360f).coerceAtLeast(3f)
            val color = categoryStyleFor(item.category).color
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweep - 2f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun WeeklyBarChart(
    dailyTotals: List<Pair<String, Double>>
) {
    val maxVal = (dailyTotals.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(1.0)
    val activeBarColor = MaterialTheme.colorScheme.primary
    val emptyBarColor = MaterialTheme.colorScheme.outlineVariant
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            val count = dailyTotals.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceAtMost(24.dp.toPx())
            dailyTotals.forEachIndexed { index, (_, amount) ->
                val ratio = (amount / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (amount > 0) 8.dp.toPx() else 4.dp.toPx())
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight
                drawRoundRect(
                    color = if (amount > 0) activeBarColor else emptyBarColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            dailyTotals.forEach { (day, _) ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
