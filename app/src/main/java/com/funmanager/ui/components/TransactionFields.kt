package com.funmanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.funmanager.R
import com.funmanager.data.Category
import com.funmanager.data.TransactionType
import com.funmanager.domain.groupDigits
import com.funmanager.domain.reformatAmountInput

/** Chuẩn hoá chuỗi người dùng gõ thành số có dấu chấm ngăn cách, ví dụ `1250000` → `1.250.000`. */
fun formatAmountInput(text: String, maxDigits: Int = 13): String {
    val digits = text.filter(Char::isDigit).trimStart('0').take(maxDigits)
    return if (digits.isEmpty()) "" else groupDigits(digits)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypeSegmented(type: TransactionType, onChange: (TransactionType) -> Unit, modifier: Modifier = Modifier) {
    val types = listOf(TransactionType.EXPENSE to R.string.expense, TransactionType.INCOME to R.string.income)
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        types.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = type == value,
                onClick = { onChange(value) },
                shape = SegmentedButtonDefaults.itemShape(index, types.size),
            ) { Text(stringResource(label)) }
        }
    }
}

/**
 * Ô nhập số tiền, tự chèn dấu chấm ngăn cách mà không làm con trỏ nhảy: con trỏ luôn đứng sau đúng chữ số
 * người dùng vừa gõ/xoá. `text` từ bên ngoài đổi (nạp dữ liệu, bấm gợi ý) thì con trỏ về cuối.
 */
@Composable
fun AmountField(
    text: String,
    onChange: (String) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.amount),
    supportingText: (@Composable () -> Unit)? = if (isError) {
        { Text(stringResource(R.string.amount_error)) }
    } else {
        null
    },
    showCurrency: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.headlineSmall,
) {
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var synced by remember { mutableStateOf(text) }
    if (text != synced) {
        synced = text
        field = TextFieldValue(text, TextRange(text.length))
    }
    OutlinedTextField(
        value = field,
        onValueChange = { v ->
            if (v.text == field.text) {
                field = v
            } else {
                val edit = reformatAmountInput(field.text, v.text, v.selection.end)
                field = TextFieldValue(edit.text, TextRange(edit.cursor))
                if (edit.text != synced) {
                    synced = edit.text
                    onChange(edit.text)
                }
            }
        },
        label = { Text(label) },
        suffix = if (showCurrency) {
            { Text("₫") }
        } else {
            null
        },
        isError = isError,
        supportingText = supportingText,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = textStyle,
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    isError: Boolean,
    title: String = stringResource(R.string.category),
    /** Danh mục app tự đoán; chip của nó ghi thêm "gợi ý" để không bị nhầm là người dùng đã chọn. */
    suggestedId: Long? = null,
) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (isError) {
            Text(
                stringResource(R.string.category_error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                FilterChip(
                    selected = selectedId == category.id,
                    onClick = { onSelect(category.id) },
                    label = {
                        Text(
                            if (category.id == suggestedId) {
                                stringResource(R.string.category_suggested, category.name)
                            } else {
                                category.name
                            },
                        )
                    },
                    leadingIcon = { CategoryIcon(category, size = 20.dp) },
                )
            }
        }
    }
}
