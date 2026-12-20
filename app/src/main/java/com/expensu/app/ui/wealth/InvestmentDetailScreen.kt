package com.expensu.app.ui.wealth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expensu.app.data.local.entity.InvestmentEntity
import com.expensu.app.ui.theme.expenseColor
import com.expensu.app.ui.theme.incomeColor
import com.expensu.app.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentDetailScreen(
    onBack: () -> Unit,
    viewModel: InvestmentDetailViewModel = hiltViewModel()
) {
    val inv by viewModel.investment.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val selectedRange by viewModel.selectedRange.collectAsStateWithLifecycle()
    val loadingHistory by viewModel.loadingHistory.collectAsStateWithLifecycle()
    val currency by viewModel.currencyCode.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        viewModel.startLiveUpdates()
        onDispose { viewModel.stopLiveUpdates() }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.dismissMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Holding", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }, enabled = !refreshing) {
                        if (refreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh price")
                        }
                    }
                    IconButton(onClick = { showEdit = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit holding")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        val item = inv ?: return@Scaffold
        val marketOpen = isNseMarketOpen()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(item.assetType, item.institution).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = CurrencyFormatter.format(item.currentValue, currency),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 46.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-1.4).sp
                    ),
                    fontWeight = FontWeight.Black
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val pnl = item.profitLoss
                    Text(
                        text = "${if (pnl >= 0) "+" else ""}${CurrencyFormatter.format(pnl, currency)} (${String.format(Locale.US, "%.1f%%", item.returnPct)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (pnl >= 0) incomeColor() else expenseColor()
                    )
                    item.dayPnl?.let { day ->
                        val pct = item.dayChangePct?.let { " (${String.format(Locale.US, "%.2f%%", it)})" } ?: ""
                        val prefix = if (marketOpen) "Today" else "Last session"
                        Text(
                            text = "$prefix ${if (day >= 0) "+" else ""}${CurrencyFormatter.format(day, currency)} $pct",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (day >= 0) incomeColor() else expenseColor()
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Price · ${selectedRange.label}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.ticker.ifBlank { "no ticker" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.ticker.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (marketOpen) incomeColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(6.dp)
                                ) {}
                                Text(
                                    text = if (marketOpen) "LIVE" else "MARKET CLOSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (marketOpen) incomeColor() else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        viewModel.chartRanges.forEach { r ->
                            FilterChip(
                                selected = r == selectedRange,
                                onClick = { viewModel.selectRange(r) },
                                label = { Text(r.label) }
                            )
                        }
                    }
                    if (loadingHistory) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    } else {
                        PriceLineChart(
                            points = history,
                            currencyCode = currency,
                            rangeLabel = selectedRange.label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }
                    if (history.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val pattern = if (selectedRange.label == "Today") "h:mm a" else "d MMM yy"
                            val fmt = remember(pattern) { SimpleDateFormat(pattern, Locale.US) }
                            Text(fmt.format(Date(history.first().first * 1000)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(fmt.format(Date(history.last().first * 1000)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DetailRow("Invested", CurrencyFormatter.format(item.investedAmount, currency))
                    DetailRow("Current value", CurrencyFormatter.format(item.currentValue, currency))
                    if (item.units > 0.0) {
                        DetailRow("Units", String.format(Locale.US, "%.4f", item.units).trimEnd('0').trimEnd('.'))
                        DetailRow("Price / unit", CurrencyFormatter.format(item.currentValue / item.units, currency))
                    }
                    item.interestRate?.let { DetailRow("Interest rate", String.format(Locale.US, "%.2f%%", it)) }
                    item.maturityDate?.let {
                        DetailRow("Maturity", SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(it)))
                    }
                    DetailRow("Updated", SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(Date(item.updatedAt)))
                    if (item.note.isNotBlank()) DetailRow("Note", item.note)
                }
            }

            Box(modifier = Modifier.height(12.dp))
        }
    }

    if (showEdit && inv != null) {
        InvestmentEditorSheet(
            initial = inv,
            suggestions = emptyList(),
            onQueryChange = {},
            currencyCode = currency,
            onDismiss = { showEdit = false },
            onSave = {
                viewModel.save(it)
                showEdit = false
            },
            onDelete = {
                viewModel.delete(onBack)
                showEdit = false
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

/** NSE cash-market hours: Mon–Fri, 09:15–15:30 IST. */
private fun isNseMarketOpen(
    now: java.time.ZonedDateTime = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Kolkata"))
): Boolean {
    val day = now.dayOfWeek
    if (day == java.time.DayOfWeek.SATURDAY || day == java.time.DayOfWeek.SUNDAY) return false
    val minutes = now.hour * 60 + now.minute
    return minutes in (9 * 60 + 15)..(15 * 60 + 30)
}

/** Interactive sparkline: press or drag to see the price and date at that point. */
@Composable
private fun PriceLineChart(
    points: List<Pair<Long, Double>>,
    currencyCode: String,
    rangeLabel: String,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "No price history yet – add a ticker and refresh.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val values = points.map { it.second }
    val min = values.min()
    val max = values.max()
    val span = (max - min).takeIf { it > 0.0 } ?: 1.0
    val line = MaterialTheme.colorScheme.primary
    val crosshair = MaterialTheme.colorScheme.onSurfaceVariant
    val dotCore = MaterialTheme.colorScheme.surface
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(points) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun pick(x: Float) {
                            selectedIndex = ((x / size.width) * (points.size - 1))
                                .roundToInt().coerceIn(0, points.size - 1)
                        }
                        pick(down.position.x)
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null) {
                                pick(change.position.x)
                                pressed = change.pressed
                            } else {
                                pressed = false
                            }
                        }
                        selectedIndex = null
                    }
                }
        ) {
            val step = size.width / (points.size - 1)
            val top = size.height * 0.06f
            val usable = size.height * 0.88f
            fun yFor(v: Double) = top + usable * (1f - ((v - min) / span).toFloat())
            val offsets = values.mapIndexed { i, v -> Offset(i * step, yFor(v)) }
            val path = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val fill = Path().apply {
                addPath(path)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(listOf(line.copy(alpha = 0.22f), Color.Transparent))
            )
            drawPath(
                path = path,
                color = line,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val sel = selectedIndex
            if (sel != null) {
                val p = offsets[sel]
                drawLine(
                    color = crosshair.copy(alpha = 0.5f),
                    start = Offset(p.x, 0f),
                    end = Offset(p.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(color = line, radius = 5.dp.toPx(), center = p)
                drawCircle(color = dotCore, radius = 2.dp.toPx(), center = p)
            } else {
                drawCircle(color = line, radius = 4.dp.toPx(), center = offsets.last())
            }
        }

        selectedIndex?.let { idx ->
            val point = points[idx]
            val pattern = if (rangeLabel == "1D") "h:mm a" else "d MMM yy"
            val fmt = remember(pattern) { SimpleDateFormat(pattern, Locale.US) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier
                    .align(if (idx < points.size / 2) Alignment.TopEnd else Alignment.TopStart)
                    .padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(
                        text = CurrencyFormatter.format(point.second, currencyCode),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.inverseOnSurface
                    )
                    Text(
                        text = fmt.format(Date(point.first * 1000)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
