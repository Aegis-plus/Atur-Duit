package com.aegisplus.aturduit.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegisplus.aturduit.domain.MonthSummary
import com.aegisplus.aturduit.ui.charts.GroupMeterRow
import com.aegisplus.aturduit.ui.components.AddTransactionFab
import com.aegisplus.aturduit.ui.components.EmptyState
import com.aegisplus.aturduit.ui.components.MonthSelector
import com.aegisplus.aturduit.ui.components.SectionCard
import com.aegisplus.aturduit.ui.components.TransactionRow
import com.aegisplus.aturduit.util.formatRupiah
import java.time.YearMonth

@Composable
fun HomeScreen(
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onMonthChange = viewModel::setMonth,
        onAddTransaction = onAddTransaction,
        onEditTransaction = onEditTransaction,
        onSeeAllTransactions = onSeeAllTransactions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState?,
    onMonthChange: (YearMonth) -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Atur Duit") },
                actions = { if (state != null) MonthSelector(state.month, onMonthChange) },
            )
        },
        floatingActionButton = { AddTransactionFab(onAddTransaction) },
    ) { padding ->
        if (state == null) return@Scaffold
        LazyColumn(
            contentPadding = screenPadding(padding, hasFab = true),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { BalanceCard(state.summary) }
            item {
                val groups = state.summary.groups
                SectionCard(
                    title = "Jatah per kelompok",
                    subtitle = "Pemasukan dibagi " + groups.joinToString(" · ") { "${it.percent}%" },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        groups.forEach { GroupMeterRow(it) }
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Transaksi terbaru",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.recent.isNotEmpty()) {
                            TextButton(onClick = onSeeAllTransactions) { Text("Lihat semua") }
                        }
                    }
                    if (state.recent.isEmpty()) {
                        EmptyState(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = "Belum ada transaksi",
                            message = "Ketuk Tambah untuk mencatat pemasukan atau pengeluaran bulan ini.",
                        )
                    } else {
                        state.recent.forEach { item ->
                            TransactionRow(
                                item = item,
                                onClick = { onEditTransaction(item.transaction.id) },
                                showDate = true,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

/** Jarak tepi isi layar; ruang ekstra di bawah supaya baris terakhir tidak tertutup FAB. */
@Composable
internal fun screenPadding(scaffoldPadding: PaddingValues, hasFab: Boolean): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = scaffoldPadding.calculateStartPadding(direction) + 16.dp,
        end = scaffoldPadding.calculateEndPadding(direction) + 16.dp,
        top = scaffoldPadding.calculateTopPadding() + 8.dp,
        bottom = scaffoldPadding.calculateBottomPadding() + if (hasFab) 88.dp else 16.dp,
    )
}

@Composable
private fun BalanceCard(summary: MonthSummary) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("Sisa uang bulan ini", style = MaterialTheme.typography.labelLarge)
            Text(
                text = formatRupiah(summary.remaining),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 48.sp, stepSize = 2.sp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.16f))
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BalanceRow(Icons.Rounded.ArrowDownward, "Pemasukan", summary.income)
                BalanceRow(Icons.Rounded.ArrowUpward, "Pengeluaran", summary.spending)
                BalanceRow(Icons.Rounded.Savings, "Ditabung", summary.saved)
            }
        }
    }
}

@Composable
private fun BalanceRow(icon: ImageVector, label: String, amount: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(formatRupiah(amount), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}
