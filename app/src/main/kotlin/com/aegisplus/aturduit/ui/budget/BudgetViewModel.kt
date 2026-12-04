package com.aegisplus.aturduit.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.LimitMode
import com.aegisplus.aturduit.data.SettingsRepository
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.domain.BudgetCalculator
import com.aegisplus.aturduit.ui.STOP_TIMEOUT_MILLIS
import com.aegisplus.aturduit.ui.appContainer
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetUiState(
    val allocation: Allocation,
    val categories: List<Category>,
    /** Bulan acuan untuk menampilkan anggaran persen dalam Rupiah. */
    val month: YearMonth,
    /** Pemasukan [month]. */
    val income: Long,
) {
    /** Jatah [group] di [month] menurut pembagian yang tersimpan. */
    fun groupAllocated(group: BudgetGroup): Long = income * allocation.percentOf(group) / 100

    private fun limitedIn(group: BudgetGroup, excludeId: Long) =
        categories.filter { it.hasLimit && it.group == group && it.id != excludeId }

    /** Total persen yang sudah dipakai kategori lain di [group]. */
    fun percentAssigned(group: BudgetGroup, excludeId: Long = NO_ID): Long =
        limitedIn(group, excludeId).filter { it.limitMode == LimitMode.PERCENT }.sumOf { it.limitValue }

    /** Total nominal yang sudah dipakai kategori lain di [group]. */
    fun amountAssigned(group: BudgetGroup, excludeId: Long = NO_ID): Long =
        limitedIn(group, excludeId).filter { it.limitMode == LimitMode.AMOUNT }.sumOf { it.limitValue }

    /** Jatah [group] yang sudah dirinci ke kategori di [month]. */
    fun assigned(group: BudgetGroup, excludeId: Long = NO_ID): Long {
        val allocated = groupAllocated(group)
        return limitedIn(group, excludeId).sumOf { BudgetCalculator.categoryAllocation(it, allocated) }
    }

    private companion object {
        const val NO_ID = -1L
    }
}

class BudgetViewModel(
    private val repository: FinanceRepository,
    private val settings: SettingsRepository,
    selectedMonth: StateFlow<YearMonth>,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthIncome: Flow<Pair<YearMonth, Long>> = selectedMonth.flatMapLatest { month ->
        repository.transactionsIn(month).map { items ->
            month to items.filter { it.isIncome }.sumOf { it.transaction.amount }
        }
    }

    /** null selama data pertama belum datang. */
    val uiState: StateFlow<BudgetUiState?> =
        combine(settings.allocation, repository.categories, monthIncome) { allocation, categories, (month, income) ->
            BudgetUiState(allocation, categories, month, income)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val messageChannel = Channel<String>(Channel.BUFFERED)

    /** Pesan singkat hasil aksi, ditampilkan sekali sebagai snackbar. */
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun saveAllocation(allocation: Allocation) {
        viewModelScope.launch {
            settings.setAllocation(allocation)
            messageChannel.send("Pembagian pemasukan disimpan")
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch { repository.saveCategory(category) }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            val inUse = repository.deleteCategory(category)
            messageChannel.send(
                if (inUse == 0) {
                    "Kategori “${category.name}” dihapus"
                } else {
                    "“${category.name}” masih dipakai $inUse transaksi, jadi tidak bisa dihapus"
                },
            )
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                BudgetViewModel(container.financeRepository, container.settingsRepository, container.selectedMonth)
            }
        }
    }
}
