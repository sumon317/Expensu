package com.expensu.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.expensu.app.ui.theme.ExpensuChartColors
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.ui.theme.warningColor
import com.expensu.app.util.BudgetPeriodCalc
import com.expensu.app.util.CategoryCatalog
import com.expensu.app.util.CurrencyFormatter
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CategoryAvatar(
    categoryName: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val info = CategoryCatalog.find(categoryName)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(info.color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = info.icon,
            contentDescription = info.name,
            tint = info.color,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun PaceHealthPill(health: BudgetPeriodCalc.PaceHealth, modifier: Modifier = Modifier) {
    val (bg, fg) = when (health) {
        BudgetPeriodCalc.PaceHealth.THRIVING -> incomeColor().copy(alpha = 0.16f) to incomeColor()
        BudgetPeriodCalc.PaceHealth.ON_TRACK -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) to MaterialTheme.colorScheme.primary
        BudgetPeriodCalc.PaceHealth.TIGHT -> warningColor().copy(alpha = 0.18f) to warningColor()
        BudgetPeriodCalc.PaceHealth.OVER_BUDGET -> expenseColor().copy(alpha = 0.18f) to expenseColor()
        BudgetPeriodCalc.PaceHealth.NO_BUDGET -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = health.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
    }
}

/**
 * Animated dual-wave progress card showing remaining budget & daily safe-to-spend.
 * Original design inspired by organic paper/liquid meters.
 */
@Composable
fun LiquidBudgetHeroCard(
    periodTitle: String,
    currencyCode: String,
    summary: BudgetPeriodCalc.PeriodSummary,
    onEditPeriodClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fillTarget = if (summary.totalBudget > 0.0) {
        (1f - summary.usedFraction).coerceIn(0.04f, 1f)
    } else {
        0.35f
    }
    val animatedFill by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = tween(700),
        label = "budgetFill"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val baseBg = MaterialTheme.colorScheme.surfaceContainerLow
    val waveTint = when (summary.paceHealth) {
        BudgetPeriodCalc.PaceHealth.OVER_BUDGET -> expenseColor().copy(alpha = 0.20f)
        BudgetPeriodCalc.PaceHealth.TIGHT -> warningColor().copy(alpha = 0.22f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    }
    val waveTintBack = waveTint.copy(alpha = waveTint.alpha * 0.5f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onEditPeriodClick),
        shape = RoundedCornerShape(28.dp),
        color = baseBg,
        tonalElevation = 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val w = size.width
                val h = size.height
                val levelY = h * (1f - animatedFill)

                fun buildWave(amplitude: Float, freq: Float, phaseShift: Float): Path {
                    val p = Path()
                    p.moveTo(0f, h)
                    p.lineTo(0f, levelY)
                    val step = 18f
                    var x = 0f
                    while (x <= w + step) {
                        val y = levelY + amplitude * sin((x / w) * freq * (2f * PI).toFloat() + phaseShift)
                        p.lineTo(x, y)
                        x += step
                    }
                    p.lineTo(w, h)
                    p.close()
                    return p
                }

                drawPath(buildWave(8.dp.toPx(), 1.3f, phase + 1.4f), color = waveTintBack)
                drawPath(buildWave(6.dp.toPx(), 1.6f, phase), color = waveTint)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = periodTitle.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${summary.daysRemaining}d left in period",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PaceHealthPill(health = summary.paceHealth)
                }

                if (summary.totalBudget > 0.0) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = CurrencyFormatter.format(summary.remainingBudget, currencyCode),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 50.sp,
                                lineHeight = 54.sp,
                                letterSpacing = (-1.6).sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = if (summary.remainingBudget < 0.0) expenseColor() else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "left of ${CurrencyFormatter.format(summary.totalBudget, currencyCode)} budget",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatPill(
                            label = "Safe",
                            value = CurrencyFormatter.format(summary.todayRemaining, currencyCode),
                            accent = if (summary.todayRemaining < 0) expenseColor() else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatPill(
                            label = "Daily",
                            value = CurrencyFormatter.format(summary.dailySafeToSpend, currencyCode),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatPill(
                            label = "Spent",
                            value = CurrencyFormatter.format(summary.spentToday, currencyCode),
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = CurrencyFormatter.format(summary.totalSpent, currencyCode),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 50.sp,
                                lineHeight = 54.sp,
                                letterSpacing = (-1.6).sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Spent this period · Tap to set a budget limit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class CategorySlice(
    val category: String,
    val amount: Double,
    val color: Color
)

@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    currencyCode: String,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.amount }.coerceAtLeast(0.01)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f
                val gap = if (slices.size > 1) 3f else 0f
                slices.forEachIndexed { idx, slice ->
                    val sweep = ((slice.amount / total) * 360f).toFloat()
                    val color = ExpensuChartColors[idx % ExpensuChartColors.size]
                    drawArc(
                        color = color,
                        startAngle = startAngle + gap / 2f,
                        sweepAngle = (sweep - gap).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slices.take(5).forEachIndexed { idx, slice ->
                val color = ExpensuChartColors[idx % ExpensuChartColors.size]
                val pct = ((slice.amount / total) * 100).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = slice.category,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$pct% · ${CurrencyFormatter.formatCompact(slice.amount, currencyCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

data class DailyBarPoint(
    val label: String,
    val amount: Double
)

@Composable
fun DailySpendBarChart(
    points: List<DailyBarPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val maxVal = (points.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val count = points.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(8.dp.toPx(), 26.dp.toPx())
            points.forEachIndexed { i, p ->
                val left = i * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
                val barH = ((p.amount / maxVal).toFloat() * size.height).coerceAtLeast(
                    if (p.amount > 0) 8.dp.toPx() else 0f
                )
                if (barH > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = p.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (p.amount > 0.0) {
                        Text(
                            text = CurrencyFormatter.formatCompact(p.amount, currencyCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared empty-state card so every module speaks the same visual language:
 * icon, title, explanation and optional actions, centered in a soft container.
 */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    primaryAction: (@Composable () -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (primaryAction != null || secondaryAction != null) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    secondaryAction?.invoke()
                    primaryAction?.invoke()
                }
            }
        }
    }
}

data class FlowTarget(val label: String, val amount: Double, val color: Color)

/**
 * Sankey-style money flow: one source on the left splitting into categories
 * (and kept savings) on the right, with a compact legend below.
 */
@Composable
fun MoneyFlowChart(
    income: Double,
    categories: List<CategorySlice>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty()) return
    val totalSpent = categories.sumOf { it.amount }
    val kept = (income - totalSpent).coerceAtLeast(0.0)
    val sourceAmount = if (income > 0.0) maxOf(income, totalSpent) else totalSpent
    if (sourceAmount <= 0.0) return
    val sourceLabel = if (income > 0.0) "Income" else "Spent"
    val sourceColor = if (income > 0.0) incomeColor() else MaterialTheme.colorScheme.primary
    val targets = buildList {
        categories.sortedByDescending { it.amount }.forEach { add(FlowTarget(it.category, it.amount, it.color)) }
        if (kept > 0.01) add(FlowTarget("Kept", kept, MaterialTheme.colorScheme.primary))
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val gap = 4.dp.toPx()
            val nodeW = 10.dp.toPx()
            val pad = 2.dp.toPx()
            val h = size.height - pad * 2
            val x1 = size.width - nodeW
            val available = h - gap * (targets.size - 1)
            val raw = targets.map { ((it.amount / sourceAmount) * available).toFloat() }
            val sumRaw = raw.sum().takeIf { it > 0f } ?: 1f
            val scale = if (sumRaw > available) available / sumRaw else 1f
            var y = pad
            targets.forEachIndexed { i, t ->
                val hh = (raw[i] * scale).coerceAtLeast(2.dp.toPx())
                val top = y
                val bottom = y + hh
                val srcTop = pad
                val srcBottom = pad + h
                val path = Path().apply {
                    moveTo(nodeW, srcTop)
                    val cx = (nodeW + x1) / 2
                    cubicTo(cx, srcTop, cx, top, x1, top)
                    lineTo(x1, bottom)
                    cubicTo(cx, bottom, cx, srcBottom, nodeW, srcBottom)
                    close()
                }
                drawPath(path, color = t.color.copy(alpha = 0.22f))
                drawRoundRect(
                    color = t.color,
                    topLeft = Offset(x1, top),
                    size = Size(nodeW, hh),
                    cornerRadius = CornerRadius(nodeW / 2)
                )
                y += hh + gap
            }
            drawRoundRect(
                color = sourceColor,
                topLeft = Offset(0f, pad),
                size = Size(nodeW, h),
                cornerRadius = CornerRadius(nodeW / 2)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = sourceLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = CurrencyFormatter.format(if (income > 0.0) income else totalSpent, currencyCode),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        targets.take(5).forEach { t ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = CircleShape, color = t.color, modifier = Modifier.size(8.dp)) {}
                    Text(t.label, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    CurrencyFormatter.formatCompact(t.amount, currencyCode),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
