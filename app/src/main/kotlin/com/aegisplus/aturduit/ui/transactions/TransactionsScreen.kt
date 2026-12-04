package com.aegisplus.aturduit.ui.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegisplus.aturduit.ui.components.AddTransactionFab
import com.aegisplus.aturduit.ui.components.CarryOverRow
import com.aegisplus.aturduit.ui.components.EmptyState
import com.aegisplus.aturduit.ui.components.MonthSelector
import com.aegisplus.aturduit.ui.components.TransactionRow
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.fullLabel
import java.time.YearMonth

@Composable
fun TransactionsScreen(
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = viewModel(factory = TransactionsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TransactionsContent(
        state = state,
        onMonthChange = viewModel::setMonth,
        onFilterChange = viewModel::setFilter,
        onAddTransaction = onAddTransaction,
        onEditTransaction = onEditTransaction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsContent(
    state: TransactionsUiState?,
    onMonthChange: (YearMonth) -> Unit,
    onFilterChange: (TransactionFilter) -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaksi") },
                actions = { if (state != null) MonthSelector(state.month, onMonthChange) },
            )
        },
        floatingActionButton = { AddTransactionFab(onAddTransaction) },
    ) { padding ->
        if (state == null) return@Scaffold
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TransactionFilter.entries.forEach { filter ->
                    val selected = state.filter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
            if (state.sections.isEmpty() && state.carryOver == 0L) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Tidak ada transaksi",
                    message = when (state.filter) {
                        TransactionFilter.ALL -> "Belum ada yang dicatat di ${state.month.fullLabel()}."
                        TransactionFilter.EXPENSE -> "Belum ada pengeluaran di ${state.month.fullLabel()}."
                        TransactionFilter.INCOME -> "Belum ada pemasukan di ${state.month.fullLabel()}."
                    },
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    if (state.sections.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "Tidak ada transaksi",
                                message = "Belum ada yang dicatat di ${state.month.fullLabel()}.",
                            )
                        }
                    }
                    state.sections.forEach { section ->
                        item(key = "day-${section.date}") { DayHeader(section) }
                        items(section.items, key = { it.transaction.id }) { item ->
                            TransactionRow(item, onClick = { onEditTransaction(item.transaction.id) })
                        }
                    }
                    // Daftar terbaru dulu, jadi sisa bulan lalu ada di ujung bawah: awal bulan.
                    if (state.carryOver != 0L) {
                        item(key = "carry-over-header") { ListHeader("Awal ${state.month.fullLabel()}") }
                        item(key = "carry-over") { CarryOverRow(state.month, state.carryOver) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun DayHeader(section: DaySection) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            section.date.fullLabel(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            (if (section.net > 0) "+" else "") + formatRupiah(section.net),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
