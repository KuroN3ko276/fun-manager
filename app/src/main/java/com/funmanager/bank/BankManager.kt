package com.funmanager.bank

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.funmanager.data.BankStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Cài đặt tự ghi từ ngân hàng và các thao tác cần Context (quyền, huỷ thông báo). */
class BankManager(context: Context, private val store: BankStore = BankStore(context)) {
    private val context = context.applicationContext

    private val _walletId = MutableStateFlow(store.walletId)

    /** Ví ghi giao dịch VietinBank; null = dùng ví đầu tiên. */
    val walletId: StateFlow<Long?> = _walletId.asStateFlow()

    fun setWallet(id: Long) {
        store.walletId = id
        _walletId.value = id
    }

    /** true nếu đã cấp quyền "Truy cập thông báo" cho app. */
    fun listenerEnabled(): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    /** false nếu thông báo ngân hàng [id] đã được xử lý trước đó. */
    fun markSeen(id: String): Boolean = store.markSeen(id)

    /** Gỡ thông báo "Vừa chi…" khi mục chờ đã được phân loại hoặc bỏ qua. */
    fun cancelNotification(pendingId: Long) = BankNotifier.cancel(context, pendingId)
}
