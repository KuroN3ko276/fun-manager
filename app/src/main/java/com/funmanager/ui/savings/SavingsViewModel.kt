package com.funmanager.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.data.FinanceRepository
import com.funmanager.data.GoalWithSaved
import com.funmanager.data.Wallet
import com.funmanager.ui.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SavingsUiState(
    val goals: List<GoalWithSaved> = emptyList(),
    /** Tên ví liên kết theo id mục tiêu. */
    val linkedWallets: Map<Long, String> = emptyMap(),
    val loading: Boolean = true,
) {
    val totalSaved: Long get() = goals.sumOf { it.saved }
    val totalTarget: Long get() = goals.sumOf { it.goal.target }
}

class SavingsViewModel(repository: FinanceRepository) : ViewModel() {
    val state: StateFlow<SavingsUiState> = combine(repository.savingsGoals(), repository.wallets) { goals, wallets ->
        SavingsUiState(goals = goals, linkedWallets = linkedWalletNames(goals, wallets), loading = false)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavingsUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { SavingsViewModel(container.repository) }
        }
    }
}

/** Tên ví liên kết theo id mục tiêu (bỏ qua mục tiêu không liên kết hoặc ví đã xoá). */
fun linkedWalletNames(goals: List<GoalWithSaved>, wallets: List<Wallet>): Map<Long, String> {
    val names = wallets.associate { it.id to it.name }
    return goals.mapNotNull { item -> item.goal.walletId?.let(names::get)?.let { item.goal.id to it } }.toMap()
}
