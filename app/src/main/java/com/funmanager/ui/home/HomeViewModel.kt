package com.funmanager.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.R
import com.funmanager.bank.BankManager
import com.funmanager.data.Budget
import com.funmanager.data.Category
import com.funmanager.data.FinanceRepository
import com.funmanager.data.PendingBankTransaction
import com.funmanager.data.RecurringRule
import com.funmanager.data.Transaction
import com.funmanager.data.Wallet
import com.funmanager.domain.BillingCycle
import com.funmanager.domain.BudgetOverview
import com.funmanager.domain.DailyAllowance
import com.funmanager.domain.MonthlySummary
import com.funmanager.domain.budgetOverview
import com.funmanager.domain.dailyAllowance
import com.funmanager.domain.formatVnd
import com.funmanager.domain.summarize
import com.funmanager.ui.AppMessages
import com.funmanager.ui.components.TransactionItem
import com.funmanager.ui.components.walletNames
import com.funmanager.ui.container
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val cycle: BillingCycle = BillingCycle.CALENDAR,
    val summary: MonthlySummary = MonthlySummary.EMPTY,
    val days: Map<LocalDate, List<TransactionItem>> = emptyMap(),
    val budget: BudgetOverview = BudgetOverview.EMPTY,
    /** Chỉ có khi đang xem tháng hiện tại và đã đặt ngân sách. */
    val allowance: DailyAllowance? = null,
    /** Tên ví theo id; rỗng khi chỉ có một ví (không cần hiển thị). */
    val walletNames: Map<Long, String> = emptyMap(),
    /** Giao dịch ngân hàng chờ chọn danh mục (luôn hiện, không phụ thuộc tháng đang xem). */
    val pendingBank: List<PendingBankTransaction> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: FinanceRepository,
    private val bank: BankManager,
    private val selectedMonth: MutableStateFlow<YearMonth>,
    private val messages: AppMessages,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(selectedMonth, repository.cycle, ::Pair).flatMapLatest { (month, cycle) ->
        combine(
            repository.transactionsIn(month, cycle),
            repository.budgetsIn(month),
            repository.categories,
            repository.wallets,
            repository.recurringRules,
        ) { transactions, budgets, categories, wallets, rules ->
            buildState(month, cycle, transactions, budgets, categories, wallets, rules)
        }
    }.combine(repository.pendingBank) { state, pending -> state.copy(pendingBank = pending) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun buildState(
        month: YearMonth,
        cycle: BillingCycle,
        transactions: List<Transaction>,
        budgets: List<Budget>,
        categories: List<Category>,
        wallets: List<Wallet>,
        rules: List<RecurringRule>,
    ): HomeUiState {
        val today = LocalDate.now()
        val byId = categories.associateBy { it.id }
        val summary = summarize(transactions, categories)
        return HomeUiState(
            month = month,
            cycle = cycle,
            summary = summary,
            budget = budgetOverview(summary, budgets, categories),
            allowance = if (month == cycle.periodOf(today)) dailyAllowance(today, budgets, transactions, rules, cycle) else null,
            days = transactions
                .mapNotNull { t -> byId[t.categoryId]?.let { TransactionItem(t, it) } }
                .groupBy { it.transaction.date },
            walletNames = walletNames(wallets),
            loading = false,
        )
    }

    fun onMonthChange(month: YearMonth) {
        selectedMonth.value = month
    }

    /** Bỏ qua một giao dịch ngân hàng (ví dụ chuyển tiền giữa các tài khoản của chính mình). */
    /** Bỏ qua ngay, kèm Snackbar "Hoàn tác" đưa mục chờ trở lại thẻ "Chờ phân loại". */
    fun dismissPendingBank(id: Long) {
        viewModelScope.launch {
            val pending = repository.pendingBank(id) ?: return@launch
            repository.dismissPendingBank(id)
            bank.cancelNotification(id)
            messages.showUndo(R.string.bank_dismissed, formatVnd(pending.amount)) { repository.restorePendingBank(pending) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { HomeViewModel(container.repository, container.bank, container.selectedMonth, container.messages) }
        }
    }
}
