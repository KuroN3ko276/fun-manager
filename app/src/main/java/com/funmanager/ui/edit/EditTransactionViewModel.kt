package com.funmanager.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.bank.BankManager
import com.funmanager.data.Category
import com.funmanager.data.FinanceRepository
import com.funmanager.data.Transaction
import com.funmanager.data.TransactionType
import com.funmanager.data.Wallet
import com.funmanager.domain.BillingCycle
import com.funmanager.domain.groupDigits
import com.funmanager.domain.parseVnd
import com.funmanager.domain.suggestCategory
import com.funmanager.ui.components.formatAmountInput
import com.funmanager.ui.container
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class EditUiState(
    val isNew: Boolean = true,
    val type: TransactionType = TransactionType.EXPENSE,
    /** Số tiền đã định dạng có dấu chấm, ví dụ `1.250.000`. */
    val amountText: String = "",
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val allCategories: List<Category> = emptyList(),
    val wallets: List<Wallet> = emptyList(),
    val walletId: Long = Wallet.DEFAULT_ID,
    val showErrors: Boolean = false,
    val done: Boolean = false,
) {
    val categories: List<Category> get() = allCategories.filter { it.type == type }
    val amount: Long? get() = parseVnd(amountText)?.takeIf { it > 0 }
    val amountError: Boolean get() = showErrors && amount == null
    val categoryError: Boolean get() = showErrors && categoryId == null
}

class EditTransactionViewModel(
    private val repository: FinanceRepository,
    private val bank: BankManager,
    savedStateHandle: SavedStateHandle,
    selectedMonth: YearMonth,
    cycle: BillingCycle,
) : ViewModel() {

    private val id: Long = savedStateHandle.get<Long>(ARG_ID) ?: NEW_ID

    /** Mục chờ ngân hàng đang được phân loại; null khi thêm/sửa bình thường. */
    private val pendingId: Long? = savedStateHandle.get<Long>(ARG_PENDING_ID)?.takeIf { it != NO_PENDING }
    private var original: Transaction? = null

    private val _state = MutableStateFlow(
        EditUiState(isNew = id == NEW_ID, date = defaultDate(selectedMonth, cycle)),
    )
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = repository.categories.first()
            val wallets = repository.wallets.first()
            val existing = if (id == NEW_ID) null else repository.transaction(id)
            original = existing
            val pending = pendingId?.let { repository.pendingBank(it) }
            _state.update { s ->
                if (pending != null) {
                    val bankWallet = bank.walletId.value?.takeIf { wid -> wallets.any { it.id == wid } }
                    s.copy(
                        allCategories = categories,
                        wallets = wallets,
                        walletId = bankWallet ?: wallets.firstOrNull()?.id ?: Wallet.DEFAULT_ID,
                        type = pending.type,
                        amountText = groupDigits(pending.amount.toString()),
                        date = pending.date,
                        note = pending.content,
                        categoryId = suggestCategory(pending.content, pending.type, repository.recentTransactions())
                            ?.takeIf { cid -> categories.any { it.id == cid } }
                            ?: categories.firstOrNull { it.type == pending.type }?.id,
                    )
                } else if (existing == null) {
                    s.copy(
                        allCategories = categories,
                        wallets = wallets,
                        walletId = wallets.firstOrNull()?.id ?: Wallet.DEFAULT_ID,
                        categoryId = categories.firstOrNull { it.type == s.type }?.id,
                    )
                } else {
                    s.copy(
                        allCategories = categories,
                        wallets = wallets,
                        walletId = existing.walletId,
                        type = existing.type,
                        amountText = groupDigits(existing.amount.toString()),
                        categoryId = existing.categoryId,
                        date = existing.date,
                        note = existing.note,
                    )
                }
            }
        }
    }

    fun onTypeChange(type: TransactionType) = _state.update { s ->
        if (s.type == type) {
            s
        } else {
            s.copy(type = type, categoryId = s.allCategories.firstOrNull { it.type == type }?.id)
        }
    }

    fun onAmountChange(text: String) = _state.update { it.copy(amountText = formatAmountInput(text)) }

    fun onCategoryChange(id: Long) = _state.update { it.copy(categoryId = id) }

    fun onWalletChange(id: Long) = _state.update { it.copy(walletId = id) }

    fun onDateChange(date: LocalDate) = _state.update { it.copy(date = date) }

    fun onNoteChange(note: String) = _state.update { it.copy(note = note) }

    fun save() {
        val s = _state.value
        val amount = s.amount
        val categoryId = s.categoryId
        if (amount == null || categoryId == null) {
            _state.update { it.copy(showErrors = true) }
            return
        }
        val transaction = Transaction(
            id = original?.id ?: 0,
            amount = amount,
            type = s.type,
            categoryId = categoryId,
            date = s.date,
            note = s.note.trim(),
            walletId = s.walletId,
        )
        viewModelScope.launch {
            val pending = pendingId
            if (pending != null) {
                repository.savePendingBank(transaction, pending)
                bank.cancelNotification(pending)
            } else {
                repository.save(transaction)
            }
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val existing = original ?: return
        viewModelScope.launch {
            repository.delete(existing)
            _state.update { it.copy(done = true) }
        }
    }

    companion object {
        const val ARG_ID = "id"
        const val NEW_ID = -1L
        const val ARG_PENDING_ID = "pendingId"
        const val NO_PENDING = -1L

        /** Hôm nay nếu đang xem kỳ hiện tại, ngược lại là ngày đầu kỳ đang xem. */
        private fun defaultDate(month: YearMonth, cycle: BillingCycle): LocalDate {
            val today = LocalDate.now()
            return if (cycle.periodOf(today) == month) today else cycle.start(month)
        }

        val Factory = viewModelFactory {
            initializer {
                EditTransactionViewModel(
                    container.repository,
                    container.bank,
                    createSavedStateHandle(),
                    container.selectedMonth.value,
                    container.repository.cycle.value,
                )
            }
        }
    }
}
