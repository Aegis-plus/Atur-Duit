package com.aegisplus.aturduit.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.data.TransactionWithCategory
import com.aegisplus.aturduit.ui.STOP_TIMEOUT_MILLIS
import com.aegisplus.aturduit.ui.appContainer
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class TransactionFilter(val label: String, val type: TransactionType?) {
    ALL("Semua", null),
    EXPENSE("Pengeluaran", TransactionType.EXPENSE),
    INCOME("Pemasukan", TransactionType.INCOME),
}

data class DaySection(val date: LocalDate, val items: List<TransactionWithCategory>) {
    /** Pemasukan dikurangi uang keluar hari itu. */
    val net: Long = items.sumOf { if (it.isIncome) it.transaction.amount else -it.transaction.amount }
}

data class TransactionsUiState(
    val month: YearMonth,
    val filter: TransactionFilter,
    /** Hari terbaru dulu. */
    val sections: List<DaySection>,
)

class TransactionsViewModel(
    repository: FinanceRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {
    private val filter = MutableStateFlow(TransactionFilter.ALL)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TransactionsUiState?> = selectedMonth
        .flatMapLatest { month -> repository.transactionsIn(month).map { month to it } }
        .combine(filter) { (month, transactions), filter ->
            val shown = transactions.filter { filter.type == null || it.transaction.type == filter.type }
            TransactionsUiState(
                month = month,
                filter = filter,
                sections = shown.groupBy { it.transaction.date }.map { (date, items) -> DaySection(date, items) },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun setFilter(value: TransactionFilter) {
        filter.value = value
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                TransactionsViewModel(container.financeRepository, container.selectedMonth)
            }
        }
    }
}
