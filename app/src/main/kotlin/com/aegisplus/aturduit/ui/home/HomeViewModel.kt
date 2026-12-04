package com.aegisplus.aturduit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.SettingsRepository
import com.aegisplus.aturduit.data.TransactionWithCategory
import com.aegisplus.aturduit.domain.BudgetCalculator
import com.aegisplus.aturduit.domain.MonthSummary
import com.aegisplus.aturduit.ui.STOP_TIMEOUT_MILLIS
import com.aegisplus.aturduit.ui.appContainer
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val month: YearMonth,
    val summary: MonthSummary,
    val recent: List<TransactionWithCategory>,
)

class HomeViewModel(
    repository: FinanceRepository,
    settings: SettingsRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {

    /** null selama data pertama belum datang. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState?> = selectedMonth
        .flatMapLatest { month ->
            combine(
                repository.transactionsIn(month),
                settings.allocation,
                repository.categories,
                repository.balanceBefore(month),
            ) { transactions, allocation, categories, carryOver ->
                HomeUiState(
                    month = month,
                    summary = BudgetCalculator.summarize(month, transactions, allocation, categories, carryOver),
                    recent = transactions.take(RECENT_COUNT),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    companion object {
        private const val RECENT_COUNT = 5

        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                HomeViewModel(container.financeRepository, container.settingsRepository, container.selectedMonth)
            }
        }
    }
}
