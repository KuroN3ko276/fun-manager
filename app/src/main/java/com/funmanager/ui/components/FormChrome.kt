package com.funmanager.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.funmanager.R

/**
 * Chặn rời form khi đã sửa: nút back hệ thống và `requestLeave` (cho nút ← trên thanh tiêu đề)
 * đều hỏi "Bỏ thay đổi?". Form chưa sửa thì rời ngay.
 */
@Composable
fun DiscardChangesGuard(
    hasChanges: Boolean,
    onLeave: () -> Unit,
    content: @Composable (requestLeave: () -> Unit) -> Unit,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = hasChanges) { asking = true }
    content { if (hasChanges) asking = true else onLeave() }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_message)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onLeave()
                }) { Text(stringResource(R.string.discard)) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.keep_editing)) } },
        )
    }
}

/** Nút Lưu ghim ở đáy form, luôn nằm trên bàn phím và thanh điều hướng hệ thống. */
@Composable
fun SaveBar(onSave: () -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save))
        }
    }
}
