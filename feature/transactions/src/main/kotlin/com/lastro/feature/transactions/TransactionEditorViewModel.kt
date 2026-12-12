package com.lastro.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.FinanceRepository
import com.lastro.core.model.Account
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.model.Frequency
import com.lastro.core.model.Recurring
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import com.lastro.core.model.advance
import com.lastro.core.model.todayEpochDay
import com.lastro.feature.transactions.navigation.TransactionEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorState(
    val loaded: Boolean = false,
    val id: Long = 0,
    val type: TransactionType = TransactionType.EXPENSE,
    val cents: Long = 0,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val epochDay: Long = todayEpochDay(),
    val note: String = "",
    val repeat: Frequency? = null,
    val recurringId: Long? = null,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val finished: Boolean = false,
) {
    val isNew: Boolean get() = id == 0L

    val visibleCategories: List<Category>
        get() = when (type) {
            TransactionType.EXPENSE -> categories.filter { it.kind == CategoryKind.EXPENSE }
            TransactionType.INCOME -> categories.filter { it.kind == CategoryKind.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }

    val canSave: Boolean
        get() = cents > 0 && accountId != null &&
            (type != TransactionType.TRANSFER || (toAccountId != null && toAccountId != accountId))
}

@HiltViewModel
class TransactionEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val finance: FinanceRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<TransactionEditorRoute>()
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val accounts = finance.accounts.first().filter { !it.archived }
            val categories = finance.categories.first()
            val existing = if (route.id != 0L) finance.getTransaction(route.id) else null
            _state.value = if (existing != null) {
                EditorState(
                    loaded = true,
                    id = existing.id,
                    type = existing.type,
                    cents = existing.amount,
                    accountId = existing.accountId,
                    toAccountId = existing.toAccountId,
                    categoryId = existing.categoryId,
                    epochDay = existing.epochDay,
                    note = existing.note,
                    recurringId = existing.recurringId,
                    accounts = finance.accounts.first(),
                    categories = categories,
                )
            } else {
                val type = runCatching { TransactionType.valueOf(route.type) }.getOrDefault(TransactionType.EXPENSE)
                EditorState(
                    loaded = true,
                    type = type,
                    accountId = accounts.firstOrNull()?.id,
                    accounts = accounts,
                    categories = categories,
                )
            }
        }
    }

    fun setType(type: TransactionType) = _state.update {
        it.copy(type = type, categoryId = if (type == it.type) it.categoryId else null)
    }

    fun appendDigits(digits: String) = _state.update {
        val raw = (if (it.cents == 0L) "" else it.cents.toString()) + digits
        if (raw.length > 11) it else it.copy(cents = raw.toLongOrNull() ?: it.cents)
    }

    fun backspace() = _state.update { it.copy(cents = it.cents / 10) }

    fun setAccount(id: Long) = _state.update { it.copy(accountId = id) }
    fun setToAccount(id: Long) = _state.update { it.copy(toAccountId = id) }
    fun setCategory(id: Long) = _state.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setDate(epochDay: Long) = _state.update { it.copy(epochDay = epochDay) }
    fun setNote(note: String) = _state.update { it.copy(note = note.take(120)) }
    fun setRepeat(frequency: Frequency?) = _state.update { it.copy(repeat = frequency) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            var recurringId = s.recurringId
            val repeat = s.repeat
            if (s.isNew && repeat != null) {
                val name = s.note.ifBlank { s.categories.firstOrNull { it.id == s.categoryId }?.name ?: "Recorrente" }
                recurringId = finance.upsertRecurring(
                    Recurring(
                        name = name,
                        type = s.type,
                        amount = s.cents,
                        accountId = s.accountId!!,
                        toAccountId = if (s.type == TransactionType.TRANSFER) s.toAccountId else null,
                        categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
                        frequency = repeat,
                        nextEpochDay = repeat.advance(s.epochDay),
                    ),
                )
            }
            finance.upsertTransaction(
                Transaction(
                    id = s.id,
                    type = s.type,
                    amount = s.cents,
                    accountId = s.accountId!!,
                    toAccountId = if (s.type == TransactionType.TRANSFER) s.toAccountId else null,
                    categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
                    epochDay = s.epochDay,
                    note = s.note.trim(),
                    recurringId = recurringId,
                ),
            )
            _state.update { it.copy(finished = true) }
        }
    }

    fun delete() {
        val id = _state.value.id
        if (id == 0L) return
        viewModelScope.launch {
            finance.deleteTransaction(id)
            _state.update { it.copy(finished = true) }
        }
    }
}
