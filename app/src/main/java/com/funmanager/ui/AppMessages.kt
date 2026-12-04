package com.funmanager.ui

import androidx.annotation.StringRes
import com.funmanager.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Một thông báo ngắn (Snackbar) hiện ở đáy app, có thể kèm một nút như "Hoàn tác".
 * [action] chạy trong phạm vi của app, nên vẫn chạy được khi màn gửi thông báo đã đóng.
 */
class AppMessage(
    @StringRes val text: Int,
    val args: List<Any> = emptyList(),
    @StringRes val actionLabel: Int? = null,
    val action: (suspend () -> Unit)? = null,
)

/** Hàng đợi Snackbar dùng chung: ViewModel gửi, `FunManagerNavHost` hiển thị. */
class AppMessages(private val scope: CoroutineScope) {
    private val channel = Channel<AppMessage>(Channel.BUFFERED)

    val messages: Flow<AppMessage> = channel.receiveAsFlow()

    fun show(message: AppMessage) {
        channel.trySend(message)
    }

    /** Thông báo có nút "Hoàn tác". */
    fun showUndo(@StringRes text: Int, vararg args: Any, undo: suspend () -> Unit) =
        show(AppMessage(text, args.toList(), R.string.undo, undo))

    fun perform(message: AppMessage) {
        val action = message.action ?: return
        scope.launch { action() }
    }
}
