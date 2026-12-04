package com.aegisplus.aturduit.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.SettingsRepository
import com.aegisplus.aturduit.domain.Analysis
import com.aegisplus.aturduit.domain.AnalysisCalculator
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
import kotlinx.coroutines.flow.stateIn

class AnalysisViewModel(
    repository: FinanceRepository,
    settings: SettingsRepository,
    private val selectedMonth: MutableStateFlow<YearMonth>,
) : ViewModel() {

    /** null selama data pertama belum datang. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<Analysis?> = selectedMonth
        .flatMapLatest { month ->
            combine(
                repository.transactionsBetween(AnalysisCalculator.windowStart(month), month.atEndOfMonth()),
                settings.allocation,
                repository.categories,
                repository.balanceBefore(month),
            ) { transactions, allocation, categories, carryOver ->
                AnalysisCalculator.analyze(month, transactions, allocation, LocalDate.now(), categories, carryOver)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                AnalysisViewModel(
                    container.financeRepository,
                    container.settingsRepository,
                    container.selectedMonth,
                )
            }
        }
    }
}
