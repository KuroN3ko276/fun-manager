package com.funmanager.bank

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.funmanager.FunManagerApp
import com.funmanager.data.PendingBankTransaction
import com.funmanager.domain.BANK_PACKAGES
import com.funmanager.domain.parseVietinBank
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/**
 * Đọc thông báo biến động số dư của app ngân hàng ([BANK_PACKAGES]); mọi thông báo khác bị bỏ qua
 * ngay lập tức. Không lưu nguyên văn thông báo, chỉ lưu số tiền, chiều tiền, nội dung và ngày.
 */
class BankNotificationListener : NotificationListenerService() {

    /**
     * Quét lại thông báo đang hiện khi vừa kết nối: thông báo đến lúc listener chưa được gắn
     * (vừa cấp quyền, app bị hệ thống đóng băng hoặc khởi động lại) vẫn được ghi.
     */
    override fun onListenerConnected() {
        val active = try {
            activeNotifications
        } catch (_: SecurityException) {
            null
        }
        active?.forEach(::handle)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn)

    private fun handle(sbn: StatusBarNotification) {
        if (sbn.packageName !in BANK_PACKAGES) return
        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
            extras.getCharSequence(Notification.EXTRA_TEXT),
        ).firstOrNull()?.toString()
            ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n").orEmpty()
        val parsed = parseVietinBank(title, text) ?: return
        val app = applicationContext as FunManagerApp
        if (!app.container.bank.markSeen("${sbn.key}@${sbn.postTime}")) return

        val received = sbn.postTime
        val pending = PendingBankTransaction(
            amount = parsed.amount,
            type = parsed.type,
            content = parsed.content,
            date = parsed.date ?: Instant.ofEpochMilli(received).atZone(ZoneId.systemDefault()).toLocalDate(),
            receivedAt = received,
        )
        scope.launch {
            val id = app.container.repository.addPendingBank(pending) ?: return@launch
            BankNotifier.notify(applicationContext, pending.copy(id = id))
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
