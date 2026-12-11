package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryBreakdown
import com.example.data.model.SupportedCurrencies
import com.example.data.model.formatMonthLabel
import com.example.ui.components.categoryStyleFor
import com.example.ui.theme.WallyCoral
import com.example.ui.theme.WallyDeepGreen
import com.example.ui.theme.WallyForestGreen
import com.example.ui.theme.WallyGold
import com.example.ui.theme.WallyGoldSoft
import com.example.ui.theme.WallyMintSoft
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
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Spending & Savings Insights",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${formatMonthLabel(data.selectedMonthKey)} • Weekly & Monthly Analysis",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Weekly Statement Card
            item {
                val weekly = data.weeklyStatement
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Summarize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "7-Day Weekly Statement",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                color = if (weekly.onTrack) WallyMintSoft else MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = if (weekly.onTrack) "Within Weekly Pace" else "Above Target",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (weekly.onTrack) WallyDeepGreen else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Last 7 Days Spent",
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
                                    text = "Weekly Allowance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = fmt(weekly.weeklyAllowance),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        WeeklyBarChart(dailyTotals = weekly.dailyTotals)

                        Surface(
                            color = WallyGoldSoft,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Goal Action Step",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF4A3500)
                                )
                                Text(
                                    text = weekly.actionGuidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D4300)
                                )
                                Text(
                                    text = "Quick Tip: ${weekly.savingsTip}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF4A3500)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Category Breakdown Donut Chart
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Where Your Money Went",
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (data.monthCategoryBreakdown.isEmpty()) {
                            Text(
                                text = "Log a few expenses in ${formatMonthLabel(data.selectedMonthKey)} to see your category donut chart.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryDonutChart(
                                    breakdown = data.monthCategoryBreakdown,
                                    modifier = Modifier.size(132.dp)
                                )
                                Spacer(modifier = Modifier.width(18.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    data.monthCategoryBreakdown.take(5).forEach { item ->
                                        val style = categoryStyleFor(item.category)
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(style.color)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = item.category,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                                Text(
                                                    text = "${(item.percentage * 100).roundToInt()}% • ${fmt(item.total)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { item.percentage },
                                                color = style.color,
                                                trackColor = style.color.copy(alpha = 0.15f),
                                                strokeCap = StrokeCap.Round,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Savings Planner & Simulator
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = WallyForestGreen
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Savings Optimizer Simulator",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Text(
                            text = "If you trim this month's spending by ${trimPercent.roundToInt()}%, you unlock:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Slider(
                            value = trimPercent,
                            onValueChange = { trimPercent = it },
                            valueRange = 5f..35f,
                            steps = 5
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Extra / Month",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = fmt(monthlyPotentialGain),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = WallyDeepGreen
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Extra / Year",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = fmt(yearlyPotentialGain),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFF4A3500)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Gemini AI Savings Tips Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = WallyGold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Smart Savings Tips",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        when (savingsTipsState) {
                            AiStreamState.Idle -> {
                                Text(
                                    text = "Let Wally analyze your actual category totals and generate 3 custom ways to boost your monthly savings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AiStreamState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Reviewing your spending habits...",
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
                                    color = WallyMintSoft.copy(alpha = 0.65f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = savingsTipsState.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WallyDeepGreen,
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
                            Icon(
                                Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (savingsTipsState is AiStreamState.Success) "Refresh Tips"
                                else "Get Savings Tips"
                            )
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
        val strokeWidth = 24.dp.toPx()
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        ) {
            val count = dailyTotals.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
            dailyTotals.forEachIndexed { index, (_, amount) ->
                val ratio = (amount / maxVal).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (amount > 0) 8.dp.toPx() else 4.dp.toPx())
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight
                drawRoundRect(
                    color = if (amount > 0) WallyForestGreen else WallyCoral.copy(alpha = 0.14f),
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
