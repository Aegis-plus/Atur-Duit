package com.aegisplus.aturduit.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.domain.MonthTrend
import com.aegisplus.aturduit.ui.theme.LocalChartColors
import com.aegisplus.aturduit.util.abbrevLabel
import com.aegisplus.aturduit.util.compactNumber
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.fullLabel
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val PlotHeight = 168.dp
private val TopPadding = 8.dp
private val AxisBand = 28.dp

/**
 * Uang keluar per bulan sebagai kolom bertumpuk per kelompok, dengan pemasukan
 * sebagai garis penanda di tiap bulan. Satu sumbu rupiah; ketuk kolom untuk memilih bulan.
 *
 * @param surface warna latar kartu, untuk celah antar-segmen dan cincin garis penanda
 */
@Composable
fun TrendChart(
    trend: List<MonthTrend>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    surface: Color,
    modifier: Modifier = Modifier,
) {
    val chart = LocalChartColors.current
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val tickStyle = MaterialTheme.typography.labelSmall
    val monthStyle = MaterialTheme.typography.labelMedium

    val ticks = remember(trend) { niceTicks(trend.maxOf { max(it.income, it.totalOut) }) }
    val tickLabels = remember(ticks, tickStyle, textMeasurer) {
        ticks.map { textMeasurer.measure(compactNumber(it), tickStyle) }
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val gutter = with(density) { tickLabels.maxOf { it.size.width } + 8.dp.toPx() }
    val description = remember(trend) {
        trend.joinToString("; ") {
            "${it.month.fullLabel()}: pemasukan ${formatRupiah(it.income)}, uang keluar ${formatRupiah(it.totalOut)}"
        }
    }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(TopPadding + PlotHeight + AxisBand)
            .semantics { contentDescription = description }
            .pointerInput(trend.size, gutter) {
                detectTapGestures { tap ->
                    val band = (size.width - gutter) / trend.size
                    val index = floor((tap.x - gutter) / band).toInt()
                    if (index in trend.indices) currentOnSelect(index)
                }
            },
    ) {
        val top = TopPadding.toPx()
        val bottom = top + PlotHeight.toPx()
        val plotHeight = bottom - top
        val scaleMax = ticks.last().toFloat()
        fun y(value: Long): Float = bottom - plotHeight * (value / scaleMax)

        // Garis bantu: tipis dan utuh, garis dasar sedikit lebih tegas.
        ticks.forEachIndexed { i, tick ->
            val lineY = y(tick)
            drawLine(
                color = if (i == 0) scheme.outline else scheme.outlineVariant,
                start = Offset(gutter, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = 1.dp.toPx(),
            )
            val label = tickLabels[i]
            drawText(
                label,
                color = scheme.onSurfaceVariant,
                topLeft = Offset(gutter - 8.dp.toPx() - label.size.width, lineY - label.size.height / 2f),
            )
        }

        val band = (size.width - gutter) / trend.size
        val columnWidth = min(24.dp.toPx(), band * 0.5f)
        val gap = 2.dp.toPx()
        val cap = 4.dp.toPx()

        trend.forEachIndexed { i, month ->
            val center = gutter + band * (i + 0.5f)
            val left = center - columnWidth / 2f

            if (i == selectedIndex) {
                drawRoundRect(
                    color = scheme.onSurface.copy(alpha = 0.06f),
                    topLeft = Offset(gutter + band * i + 2.dp.toPx(), top),
                    size = Size(band - 4.dp.toPx(), plotHeight),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
            }

            // Tumpukan dari garis dasar ke atas; hanya ujung teratas yang membulat.
            val parts = BudgetGroup.entries.map { it to month.amountOf(it) }.filter { it.second > 0 }
            var cursor = bottom
            parts.forEachIndexed { k, (group, amount) ->
                val height = plotHeight * (amount / scaleMax)
                val segmentBottom = if (k == 0) cursor else cursor - gap
                val segmentTop = min(cursor - height, segmentBottom - 1f)
                val rect = Rect(left, segmentTop, left + columnWidth, segmentBottom)
                if (k == parts.lastIndex) {
                    val radius = CornerRadius(min(cap, rect.height))
                    drawPath(
                        Path().apply { addRoundRect(RoundRect(rect, topLeft = radius, topRight = radius)) },
                        chart.of(group),
                    )
                } else {
                    drawRect(chart.of(group), rect.topLeft, rect.size)
                }
                cursor -= height
            }

            if (month.income > 0) {
                val markerY = y(month.income)
                val start = Offset(left - 5.dp.toPx(), markerY)
                val end = Offset(left + columnWidth + 5.dp.toPx(), markerY)
                drawLine(surface, start, end, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(scheme.onSurface, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }

            val selected = i == selectedIndex
            val label = textMeasurer.measure(
                month.month.abbrevLabel(),
                if (selected) monthStyle.copy(fontWeight = FontWeight.Bold) else monthStyle,
            )
            drawText(
                label,
                color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                topLeft = Offset(center - label.size.width / 2f, bottom + 8.dp.toPx()),
            )
        }
    }
}

/** Titik sumbu berangka bulat (kelipatan 1, 2, atau 5), mulai dari 0 sampai melewati [maxValue]. */
internal fun niceTicks(maxValue: Long, targetIntervals: Int = 4): List<Long> {
    if (maxValue <= 0) return listOf(0L, 1L)
    val rough = maxValue.toDouble() / targetIntervals
    val magnitude = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 5.0, 10.0)
        .map { it * magnitude }
        .first { it >= rough }
        .toLong()
        .coerceAtLeast(1L)
    val count = ceil(maxValue.toDouble() / step).toInt()
    return (0..count).map { it * step }
}
