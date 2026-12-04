package com.aegisplus.aturduit.ui.transactions

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.Transaction
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.ui.STOP_TIMEOUT_MILLIS
import com.aegisplus.aturduit.ui.appContainer
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val isEdit: Boolean,
    val type: TransactionType = TransactionType.EXPENSE,
    /** Nominal yang sedang diketik; 0 jika kosong. */
    val amount: Long = 0L,
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    /** Kategori untuk [type] yang sedang dipilih. */
    val categories: List<Category> = emptyList(),
    /** true setelah tersimpan atau terhapus; layar menutup diri. */
    val done: Boolean = false,
) {
    val canSave: Boolean get() = amount > 0 && categories.any { it.id == categoryId }
}

class EditorViewModel(
    private val repository: FinanceRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val transactionId: Long = savedStateHandle[ARG_ID] ?: NEW_ID
    private var createdAt: Long? = null
    private val form = MutableStateFlow(EditorUiState(isEdit = transactionId != NEW_ID))

    /** Isi kolom nominal: digit saja, tanpa pemisah. */
    val amountField = TextFieldState()

    val uiState: StateFlow<EditorUiState> = combine(
        form,
        snapshotFlow { amountField.text.toString() },
        repository.categories,
    ) { form, amountDigits, categories ->
        form.copy(
            amount = amountDigits.toLongOrNull() ?: 0L,
            categories = categories.filter { it.type == form.type },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), form.value)

    init {
        if (transactionId != NEW_ID) {
            viewModelScope.launch {
                val existing = repository.getTransaction(transactionId) ?: return@launch
                createdAt = existing.createdAt
                amountField.setTextAndPlaceCursorAtEnd(existing.amount.toString())
                form.update {
                    it.copy(
                        type = existing.type,
                        categoryId = existing.categoryId,
                        date = existing.date,
                        note = existing.note,
                    )
                }
            }
        }
    }

    fun setType(type: TransactionType) = form.update {
        if (it.type == type) it else it.copy(type = type, categoryId = null)
    }

    fun setCategory(id: Long) = form.update { it.copy(categoryId = id) }

    fun setDate(date: LocalDate) = form.update { it.copy(date = date) }

    fun setNote(note: String) = form.update { it.copy(note = note.take(MAX_NOTE_LENGTH)) }

    fun save() {
        val state = uiState.value
        val categoryId = state.categoryId
        if (!state.canSave || categoryId == null) return
        viewModelScope.launch {
            repository.saveTransaction(
                Transaction(
                    id = transactionId,
                    type = state.type,
                    amount = state.amount,
                    categoryId = categoryId,
                    note = state.note.trim(),
                    date = state.date,
                    createdAt = createdAt ?: System.currentTimeMillis(),
                ),
            )
            form.update { it.copy(done = true) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
            form.update { it.copy(done = true) }
        }
    }

    companion object {
        const val ARG_ID = "id"
        const val NEW_ID = 0L
        private const val MAX_NOTE_LENGTH = 80

        val Factory = viewModelFactory {
            initializer { EditorViewModel(appContainer.financeRepository, createSavedStateHandle()) }
        }
    }
}
