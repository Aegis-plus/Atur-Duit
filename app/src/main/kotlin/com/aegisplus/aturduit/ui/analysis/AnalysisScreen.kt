package com.aegisplus.aturduit.ui.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.domain.Analysis
import com.aegisplus.aturduit.domain.CategorySpend
import com.aegisplus.aturduit.domain.Insight
import com.aegisplus.aturduit.domain.MonthSummary
import com.aegisplus.aturduit.domain.MonthTrend
import com.aegisplus.aturduit.ui.charts.BarSegment
import com.aegisplus.aturduit.ui.charts.SegmentedBar
import com.aegisplus.aturduit.ui.charts.TrendChart
import com.aegisplus.aturduit.ui.charts.budgetStatusLabel
import com.aegisplus.aturduit.ui.components.CategoryAvatar
import com.aegisplus.aturduit.ui.components.EmptyState
import com.aegisplus.aturduit.ui.components.IconAvatar
import com.aegisplus.aturduit.ui.components.LegendItem
import com.aegisplus.aturduit.ui.components.MonthSelector
import com.aegisplus.aturduit.ui.components.SectionCard
import com.aegisplus.aturduit.ui.components.StatusLabel
import com.aegisplus.aturduit.ui.components.Swatch
import com.aegisplus.aturduit.ui.components.color
import com.aegisplus.aturduit.ui.components.icon
import com.aegisplus.aturduit.ui.home.screenPadding
import com.aegisplus.aturduit.ui.theme.LocalChartColors
import com.aegisplus.aturduit.util.abbrevLabel
import com.aegisplus.aturduit.util.compactNumber
import com.aegisplus.aturduit.util.formatPercent
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.fullLabel
import com.aegisplus.aturduit.util.nameLabel
import java.time.YearMonth

@Composable
fun AnalysisScreen(viewModel: AnalysisViewModel = viewModel(factory = AnalysisViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AnalysisContent(state, onMonthChange = viewModel::setMonth)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisContent(state: Analysis?, onMonthChange: (YearMonth) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analisis") },
                actions = { if (state != null) MonthSelector(state.summary.month, onMonthChange) },
            )
        },
    ) { padding ->
        if (state == null) return@Scaffold
        LazyColumn(
            contentPadding = screenPadding(padding, hasFab = false),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.summary.isEmpty) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Insights,
                        title = "Belum ada yang bisa dianalisis",
                        message = "Catat transaksi di ${state.summary.month.fullLabel()} untuk melihat " +
                            "ke mana uang pergi.",
                    )
                }
            } else {
                item { InsightsCard(state.insights) }
                item { SplitCard(state.summary) }
                if (state.categories.isNotEmpty()) {
                    item { CategoriesCard(state.categories) }
                }
            }
            if (state.trend.any { it.income > 0 || it.totalOut > 0 }) {
                item { TrendCard(state.trend) }
            }
        }
    }
}

@Composable
private fun InsightsCard(insights: List<Insight>) {
    SectionCard(title = "Ringkasan") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            insights.forEach { insight ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconAvatar(insight.tone.icon, insight.tone.color(), size = 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(insight.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            insight.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private data class SplitPart(val label: String, val amount: Long, val color: Color)

/**
 * Satu batang untuk seluruh pemasukan bulan itu: bagian tiap kelompok dan yang belum terpakai.
 * Sisa bulan lalu tidak ikut dibagi; ia dicatat terpisah di bawahnya.
 */
@Composable
private fun SplitCard(summary: MonthSummary) {
    val chart = LocalChartColors.current
    val overspent = summary.monthNet < 0
    val whole = if (overspent) summary.totalOut else summary.income
    val parts = buildList {
        BudgetGroup.entries.forEach { group ->
            add(SplitPart(group.label, summary.group(group).used, chart.of(group)))
        }
        if (!overspent) {
            add(SplitPart("Belum terpakai", summary.monthNet, MaterialTheme.colorScheme.outlineVariant))
        }
    }
    SectionCard(
        title = "Ke mana uang pergi",
        subtitle = if (overspent) {
            "Uang keluar ${formatRupiah(summary.totalOut)}, melebihi pemasukan ${formatRupiah(summary.income)}"
        } else {
            "Dari pemasukan ${formatRupiah(summary.income)}"
        },
    ) {
        SegmentedBar(
            segments = parts.mapIndexed { i, part ->
                BarSegment(
                    value = part.amount,
                    color = part.color,
                    // Bagian abu-abu tidak diberi label: teks putih tidak terbaca di atasnya.
                    label = if (i < BudgetGroup.entries.size) formatPercent(part.amount.toFloat() / whole) else null,
                    labelColor = chart.onFill,
                )
            },
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = parts.joinToString(", ") { "${it.label} ${formatRupiah(it.amount)}" }
            },
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            parts.forEach { part ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Swatch(part.color)
                    Spacer(Modifier.width(8.dp))
                    Text(part.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        formatPercent(part.amount.toFloat() / whole),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        formatRupiah(part.amount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }
        val carry = summary.carryOver
        if (carry != 0L) {
            val from = summary.month.minusMonths(1).nameLabel()
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Text(
                if (carry > 0) {
                    "Ditambah sisa dari $from ${formatRupiah(carry)}, sisa uang sekarang ${formatRupiah(summary.remaining)}."
                } else {
                    "Dikurangi kekurangan dari $from ${formatRupiah(-carry)}, " +
                        "sisa uang sekarang ${formatRupiah(summary.remaining)}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val COLLAPSED_CATEGORY_COUNT = 6

/** Batang berperingkat: semua dari garis dasar yang sama, terbesar di atas, warna = kelompoknya. */
@Composable
private fun CategoriesCard(categories: List<CategorySpend>) {
    val chart = LocalChartColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) categories else categories.take(COLLAPSED_CATEGORY_COUNT)
    val largest = categories.first().amount

    SectionCard(title = "Uang keluar per kategori") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BudgetGroup.entries.forEach { LegendItem(it.label, chart.of(it)) }
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            shown.forEach { spend ->
                val group = spend.category.group ?: BudgetGroup.NEEDS
                val budget = spend.budget?.takeIf { it.allocated > 0 }
                val budgetText = budget?.let {
                    val target = if (it.group == BudgetGroup.SAVINGS) "target" else "anggaran"
                    "dari $target ${formatRupiah(it.allocated)}"
                }
                val budgetStatus = budget?.let { budgetStatusLabel(it.status, it.remaining, limitWord = "anggaran") }
                Row(
                    Modifier.clearAndSetSemantics {
                        contentDescription = listOfNotNull(
                            spend.category.name,
                            group.label,
                            formatRupiah(spend.amount),
                            "${formatPercent(spend.share)} dari uang keluar",
                            budgetText,
                            budgetStatus?.second,
                        ).joinToString(", ")
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryAvatar(spend.category, size = 36.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row {
                            Text(
                                spend.category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                formatRupiah(spend.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth(spend.amount.toFloat() / largest)
                                .height(8.dp)
                                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                .background(chart.of(group)),
                        )
                        if (budgetText != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    budgetText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                if (budgetStatus != null) StatusLabel(budgetStatus.first, budgetStatus.second)
                            }
                        }
                    }
                }
            }
        }
        if (categories.size > COLLAPSED_CATEGORY_COUNT) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.End)) {
                Text(if (expanded) "Tampilkan lebih sedikit" else "Tampilkan semua (${categories.size})")
            }
        }
    }
}

@Composable
private fun TrendCard(trend: List<MonthTrend>) {
    val chart = LocalChartColors.current
    var showTable by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable(trend.last().month.toString()) { mutableIntStateOf(trend.lastIndex) }

    SectionCard(
        title = "Tren ${trend.size} bulan",
        subtitle = "Uang keluar per kelompok dibanding pemasukan",
        action = {
            IconButton(onClick = { showTable = !showTable }) {
                if (showTable) {
                    Icon(Icons.Rounded.BarChart, contentDescription = "Tampilkan grafik")
                } else {
                    Icon(Icons.Rounded.TableRows, contentDescription = "Tampilkan tabel")
                }
            }
        },
    ) {
        if (showTable) {
            TrendTable(trend)
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BudgetGroup.entries.forEach { LegendItem(it.label, chart.of(it)) }
                LegendItem("Pemasukan", MaterialTheme.colorScheme.onSurface, isLine = true)
            }
            Spacer(Modifier.height(8.dp))
            TrendChart(
                trend = trend,
                selectedIndex = selected,
                onSelect = { selected = it },
                surface = MaterialTheme.colorScheme.surfaceContainerLow,
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            TrendReadout(trend[selected])
        }
    }
}

/** Rincian bulan yang dipilih di grafik: angkanya dulu, baru nama serinya. */
@Composable
private fun TrendReadout(month: MonthTrend) {
    val chart = LocalChartColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(month.month.fullLabel(), style = MaterialTheme.typography.titleSmall)
        ReadoutRow("Pemasukan", month.income, MaterialTheme.colorScheme.onSurface, isLine = true)
        BudgetGroup.entries.forEach { group ->
            ReadoutRow(group.label, month.amountOf(group), chart.of(group), isLine = false)
        }
    }
}

@Composable
private fun ReadoutRow(label: String, amount: Long, color: Color, isLine: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LegendItem(label, color, Modifier.weight(1f), isLine = isLine)
        Text(formatRupiah(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

/** Padanan tabel untuk grafik tren, agar semua angka terbaca tanpa bergantung pada warna. */
@Composable
private fun TrendTable(trend: List<MonthTrend>) {
    val headers = listOf("Bulan", "Masuk") + BudgetGroup.entries.map { it.label }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row {
            headers.forEachIndexed { i, header ->
                Text(
                    header,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.weight(if (i == 0) 0.8f else 1f),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        trend.asReversed().forEach { month ->
            Row {
                Text(
                    month.month.abbrevLabel(),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(0.8f),
                )
                (listOf(month.income) + BudgetGroup.entries.map(month::amountOf)).forEach { amount ->
                    Text(
                        compactNumber(amount),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Text(
            "Dalam rupiah; rb = ribu, jt = juta.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
