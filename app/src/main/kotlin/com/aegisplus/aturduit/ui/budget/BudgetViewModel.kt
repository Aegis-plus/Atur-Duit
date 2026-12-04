package com.aegisplus.aturduit.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.SettingsRepository
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.ui.STOP_TIMEOUT_MILLIS
import com.aegisplus.aturduit.ui.appContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetUiState(val allocation: Allocation, val categories: List<Category>)

class BudgetViewModel(
    private val repository: FinanceRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    /** null selama data pertama belum datang. */
    val uiState: StateFlow<BudgetUiState?> =
        combine(settings.allocation, repository.categories, ::BudgetUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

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
                BudgetViewModel(container.financeRepository, container.settingsRepository)
            }
        }
    }
}
