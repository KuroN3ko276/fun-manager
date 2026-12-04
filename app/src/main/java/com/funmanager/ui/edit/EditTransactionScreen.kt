package com.funmanager.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.funmanager.R
import com.funmanager.data.DefaultCategories
import com.funmanager.data.TransactionType
import com.funmanager.ui.components.AmountField
import com.funmanager.ui.components.CategoryPicker
import com.funmanager.ui.components.DiscardChangesGuard
import com.funmanager.ui.components.BlockCard
import com.funmanager.ui.components.SaveBar
import com.funmanager.ui.components.TypeSegmented
import com.funmanager.ui.components.WalletPicker
import com.funmanager.ui.components.shortDate
import com.funmanager.ui.theme.FunManagerTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun EditTransactionRoute(
    onDone: () -> Unit,
    viewModel: EditTransactionViewModel = viewModel(factory = EditTransactionViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    EditTransactionScreen(
        state = state,
        onBack = onDone,
        onTypeChange = viewModel::onTypeChange,
        onAmountChange = viewModel::onAmountChange,
        onCategoryChange = viewModel::onCategoryChange,
        onWalletChange = viewModel::onWalletChange,
        onDateChange = viewModel::onDateChange,
        onNoteChange = viewModel::onNoteChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionScreen(
    state: EditUiState,
    onBack: () -> Unit,
    onTypeChange: (TransactionType) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (Long) -> Unit,
    onWalletChange: (Long) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val amountFocus = remember { FocusRequester() }
    // Thêm tay thì gõ số tiền ngay; sửa hoặc phân loại ngân hàng thì số tiền đã có sẵn.
    LaunchedEffect(state.loaded != null) {
        if (state.loaded != null && state.isNew && !state.fromBank) amountFocus.requestFocus()
    }

    DiscardChangesGuard(state.hasChanges, onLeave = onBack) { requestLeave ->
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                when {
                                    state.fromBank -> R.string.classify_bank_title
                                    state.isNew -> R.string.add_transaction
                                    else -> R.string.edit_transaction
                                },
                            ),
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = requestLeave) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        // Xoá ngay; Snackbar "Hoàn tác" thay cho hộp thoại xác nhận.
                        if (!state.isNew) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                            }
                        }
                    },
                )
            },
            bottomBar = { SaveBar(onSave) },
            contentWindowInsets = WindowInsets(0),
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.fromBank) BankSource(state)
                TypeSegmented(state.type, onTypeChange)
                AmountField(state.amountText, onAmountChange, state.amountError, Modifier.focusRequester(amountFocus))
                CategoryPicker(
                    state.categories,
                    state.categoryId,
                    onCategoryChange,
                    state.categoryError,
                    suggestedId = state.suggestedCategoryId,
                )
                if (state.wallets.size > 1) {
                    WalletPicker(state.wallets, state.walletId, onWalletChange, stringResource(R.string.wallet))
                }

                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.date_value, state.date.shortDate()))
                }

                OutlinedTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    label = { Text(stringResource(R.string.note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.pick_date)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(pickerState) }
    }
}

/** Nguồn của giao dịch đang phân loại: ngày trong thông báo VietinBank và ví sẽ ghi vào. */
@Composable
private fun BankSource(state: EditUiState) {
    BlockCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.bank_source, state.date.shortDate()), style = MaterialTheme.typography.titleSmall)
            state.wallets.firstOrNull { it.id == state.walletId }?.let { wallet ->
                Text(
                    stringResource(R.string.bank_source_wallet, wallet.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditTransactionScreenPreview() {
    val categories = DefaultCategories.all.mapIndexed { i, c -> c.copy(id = i + 1L) }
    FunManagerTheme {
        EditTransactionScreen(
            state = remember {
                EditUiState(amountText = "45.000", categoryId = 1, note = "Phở", allCategories = categories)
            },
            onBack = {},
            onTypeChange = {},
            onAmountChange = {},
            onCategoryChange = {},
            onWalletChange = {},
            onDateChange = {},
            onNoteChange = {},
            onSave = {},
            onDelete = {},
        )
    }
}
