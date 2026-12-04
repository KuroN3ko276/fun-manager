package com.funmanager.ui.edit

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.R
import com.funmanager.bank.BankManager
import com.funmanager.data.Category
import com.funmanager.data.FinanceRepository
import com.funmanager.data.Transaction
import com.funmanager.data.TransactionType
import com.funmanager.data.Wallet
import com.funmanager.domain.BillingCycle
import com.funmanager.domain.formatVnd
import com.funmanager.domain.groupDigits
import com.funmanager.domain.parseVnd
import com.funmanager.domain.suggestCategory
import com.funmanager.ui.AppMessage
import com.funmanager.ui.AppMessages
import com.funmanager.ui.components.formatAmountInput
import com.funmanager.ui.components.label
import com.funmanager.ui.container
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    /** Đang phân loại một giao dịch đọc từ thông báo ngân hàng. */
    val fromBank: Boolean = false,
    /** Danh mục app đoán từ lịch sử (chỉ khi phân loại giao dịch ngân hàng). */
    val suggestedCategoryId: Long? = null,
    /** Nội dung form ngay sau khi nạp xong; null khi đang nạp. */
    val loaded: EditForm? = null,
) {
    val form: EditForm get() = EditForm(type, amountText, categoryId, date, note, walletId)

    /** Người dùng đã sửa gì đó so với lúc mở form. */
    val hasChanges: Boolean get() = loaded != null && form != loaded

    val categories: List<Category> get() = allCategories.filter { it.type == type }
    val amount: Long? get() = parseVnd(amountText)?.takeIf { it > 0 }
    val amountError: Boolean get() = showErrors && amount == null
    val categoryError: Boolean get() = showErrors && categoryId == null
}

/** Các giá trị người dùng nhập, để so xem form đã bị sửa chưa. */
data class EditForm(
    val type: TransactionType,
    val amountText: String,
    val categoryId: Long?,
    val date: LocalDate,
    val note: String,
    val walletId: Long,
)

class EditTransactionViewModel(
    private val repository: FinanceRepository,
    private val bank: BankManager,
    private val messages: AppMessages,
    savedStateHandle: SavedStateHandle,
    /** Kỳ đang xem ở các tab; lưu ra ngoài kỳ này thì báo và cho chuyển tới. */
    private val selectedMonth: MutableStateFlow<YearMonth>,
    private val cycle: StateFlow<BillingCycle>,
) : ViewModel() {

    private val id: Long = savedStateHandle.get<Long>(ARG_ID) ?: NEW_ID

    /** Mục chờ ngân hàng đang được phân loại; null khi thêm/sửa bình thường. */
    private val pendingId: Long? = savedStateHandle.get<Long>(ARG_PENDING_ID)?.takeIf { it != NO_PENDING }
    private var original: Transaction? = null

    private val _state = MutableStateFlow(
        EditUiState(isNew = id == NEW_ID, fromBank = pendingId != null),
    )
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = repository.categories.first()
            val wallets = repository.wallets.first()
            val existing = if (id == NEW_ID) null else repository.transaction(id)
            original = existing
            val pending = pendingId?.let { repository.pendingBank(it) }
            if (pendingId != null && pending == null) {
                // Thông báo cũ: mục chờ đã được phân loại hoặc bỏ qua ở chỗ khác.
                messages.show(AppMessage(R.string.bank_pending_gone))
                _state.update { it.copy(done = true) }
                return@launch
            }
            _state.update { s ->
                if (pending != null) {
                    val suggested = suggestCategory(pending.content, pending.type, repository.recentTransactions())
                        ?.takeIf { cid -> categories.any { it.id == cid } }
                    val bankWallet = bank.walletId.value?.takeIf { wid -> wallets.any { it.id == wid } }
                    s.copy(
                        allCategories = categories,
                        wallets = wallets,
                        walletId = bankWallet ?: wallets.firstOrNull()?.id ?: Wallet.DEFAULT_ID,
                        type = pending.type,
                        amountText = groupDigits(pending.amount.toString()),
                        date = pending.date,
                        note = pending.content,
                        // Không đoán được thì để trống, để người dùng tự chọn thay vì lưu nhầm danh mục đầu tiên.
                        categoryId = suggested,
                        suggestedCategoryId = suggested,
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
                }.let { it.copy(loaded = it.form) }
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
            try {
                val pending = pendingId
                if (pending != null) {
                    repository.savePendingBank(transaction, pending)
                    bank.cancelNotification(pending)
                } else {
                    repository.save(transaction)
                }
            } catch (_: SQLException) {
                // Giữ nguyên form để người dùng thử lại.
                messages.show(AppMessage(R.string.save_failed))
                return@launch
            }
            val period = cycle.value.periodOf(transaction.date)
            if (period != selectedMonth.value) {
                messages.show(
                    AppMessage(R.string.saved_to_month, listOf(period.label()), R.string.view) { selectedMonth.value = period },
                )
            }
            _state.update { it.copy(done = true) }
        }
    }

    /** Xoá ngay, kèm Snackbar "Hoàn tác" để lấy lại (thay cho hộp thoại "Xoá giao dịch?"). */
    fun delete() {
        val existing = original ?: return
        viewModelScope.launch {
            repository.delete(existing)
            messages.showUndo(R.string.deleted_transaction, formatVnd(existing.amount)) { repository.save(existing) }
            _state.update { it.copy(done = true) }
        }
    }

    companion object {
        const val ARG_ID = "id"
        const val NEW_ID = -1L
        const val ARG_PENDING_ID = "pendingId"
        const val NO_PENDING = -1L

        val Factory = viewModelFactory {
            initializer {
                EditTransactionViewModel(
                    container.repository,
                    container.bank,
                    container.messages,
                    createSavedStateHandle(),
                    container.selectedMonth,
                    container.repository.cycle,
                )
            }
        }
    }
}
