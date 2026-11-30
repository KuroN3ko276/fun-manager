package com.funmanager.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.bank.BankManager
import com.funmanager.data.FinanceRepository
import com.funmanager.data.Wallet
import com.funmanager.ui.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BankSettingsUiState(
    val wallets: List<Wallet> = emptyList(),
    /** Ví ghi giao dịch VietinBank (mặc định ví đầu tiên). */
    val walletId: Long? = null,
)

class BankSettingsViewModel(repository: FinanceRepository, private val bank: BankManager) : ViewModel() {

    val state: StateFlow<BankSettingsUiState> = combine(repository.wallets, bank.walletId) { wallets, walletId ->
        BankSettingsUiState(
            wallets = wallets,
            walletId = walletId?.takeIf { id -> wallets.any { it.id == id } } ?: wallets.firstOrNull()?.id,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BankSettingsUiState())

    fun listenerEnabled(): Boolean = bank.listenerEnabled()

    fun setWallet(id: Long) = bank.setWallet(id)

    companion object {
        val Factory = viewModelFactory {
            initializer { BankSettingsViewModel(container.repository, container.bank) }
        }
    }
}
