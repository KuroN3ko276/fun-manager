package com.funmanager.ui.savings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.funmanager.data.FinanceRepository
import com.funmanager.data.SavingsGoal
import com.funmanager.data.Wallet
import com.funmanager.domain.groupDigits
import com.funmanager.domain.linkableWallets
import com.funmanager.domain.parseVnd
import com.funmanager.ui.components.CATEGORY_COLORS
import com.funmanager.ui.components.formatAmountInput
import com.funmanager.ui.container
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EditGoalResult { SAVED, DELETED }

data class EditGoalUiState(
    val isNew: Boolean = true,
    val name: String = "",
    val targetText: String = "",
    val deadline: LocalDate? = null,
    val icon: String = "savings",
    val color: Long = CATEGORY_COLORS[8],
    /** Ví liên kết, null = không liên kết. */
    val walletId: Long? = null,
    /** Ví có thể chọn (bỏ ví đã liên kết với mục tiêu khác). */
    val wallets: List<Wallet> = emptyList(),
    val showErrors: Boolean = false,
    val result: EditGoalResult? = null,
    /** Giá trị form ngay sau khi nạp xong; null khi đang nạp. */
    val loaded: List<Any?>? = null,
) {
    val form: List<Any?> get() = listOf(name, targetText, deadline, icon, color, walletId)

    /** Người dùng đã sửa gì đó so với lúc mở form. */
    val hasChanges: Boolean get() = loaded != null && form != loaded

    val target: Long? get() = parseVnd(targetText)?.takeIf { it > 0 }
    val nameError: Boolean get() = showErrors && name.isBlank()
    val targetError: Boolean get() = showErrors && target == null
}

class EditGoalViewModel(
    private val repository: FinanceRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val id: Long = savedStateHandle.get<Long>(ARG_ID) ?: NEW_ID

    private val _state = MutableStateFlow(EditGoalUiState(isNew = id == NEW_ID))
    val state: StateFlow<EditGoalUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val wallets = linkableWallets(repository.wallets.first(), repository.allSavingsGoals(), id.takeIf { it != NEW_ID })
            val goal = if (id == NEW_ID) null else repository.getSavingsGoal(id)
            _state.update { s ->
                val withWallets = s.copy(wallets = wallets)
                val filled = if (goal == null) {
                    withWallets
                } else {
                    withWallets.copy(
                        name = goal.name,
                        targetText = groupDigits(goal.target.toString()),
                        deadline = goal.deadline,
                        icon = goal.icon,
                        color = goal.color,
                        walletId = goal.walletId?.takeIf { w -> wallets.any { it.id == w } },
                    )
                }
                filled.copy(loaded = filled.form)
            }
        }
    }

    fun onNameChange(name: String) = _state.update { it.copy(name = name) }

    fun onTargetChange(text: String) = _state.update { it.copy(targetText = formatAmountInput(text)) }

    fun onDeadlineChange(date: LocalDate?) = _state.update { it.copy(deadline = date) }

    fun onIconChange(icon: String) = _state.update { it.copy(icon = icon) }

    fun onColorChange(color: Long) = _state.update { it.copy(color = color) }

    fun onWalletChange(walletId: Long?) = _state.update { it.copy(walletId = walletId) }

    fun save() {
        val s = _state.value
        val target = s.target
        if (s.name.isBlank() || target == null) {
            _state.update { it.copy(showErrors = true) }
            return
        }
        viewModelScope.launch {
            repository.saveSavingsGoal(
                SavingsGoal(
                    id = if (id == NEW_ID) 0 else id,
                    name = s.name.trim(),
                    target = target,
                    icon = s.icon,
                    color = s.color,
                    deadline = s.deadline,
                    walletId = s.walletId,
                ),
            )
            _state.update { it.copy(result = EditGoalResult.SAVED) }
        }
    }

    fun delete() {
        if (id == NEW_ID) return
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
            _state.update { it.copy(result = EditGoalResult.DELETED) }
        }
    }

    companion object {
        const val ARG_ID = "id"
        const val NEW_ID = -1L

        val Factory = viewModelFactory {
            initializer { EditGoalViewModel(container.repository, createSavedStateHandle()) }
        }
    }
}
