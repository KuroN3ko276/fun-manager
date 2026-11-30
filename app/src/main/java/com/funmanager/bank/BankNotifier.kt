package com.funmanager.bank

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.funmanager.MainActivity
import com.funmanager.R
import com.funmanager.data.PendingBankTransaction
import com.funmanager.data.TransactionType
import com.funmanager.domain.formatVnd

/** Thông báo "Vừa chi / Vừa nhận …": chạm để chọn danh mục cho giao dịch ngân hàng. */
object BankNotifier {
    private const val CHANNEL_ID = "bank_transactions"
    private const val ID_BASE = 10_000

    fun notify(context: Context, pending: PendingBankTransaction) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(context)
        val title = context.getString(
            if (pending.type == TransactionType.EXPENSE) R.string.bank_notify_spent else R.string.bank_notify_received,
            formatVnd(pending.amount),
        )
        val text = pending.content.ifBlank { context.getString(R.string.bank_notify_pick_category) }
        val public = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.bank_notify_public))
            .build()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(context.getString(R.string.bank_notify_pick_category))
            .setContentIntent(openIntent(context, pending.id))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .build()
        try {
            manager.notify(notificationId(pending.id), notification)
        } catch (_: SecurityException) {
            // Quyền thông báo bị thu hồi: giao dịch vẫn nằm trong "Chờ phân loại" trên màn Giao dịch.
        }
    }

    fun cancel(context: Context, pendingId: Long) =
        NotificationManagerCompat.from(context).cancel(notificationId(pendingId))

    private fun notificationId(pendingId: Long): Int = ID_BASE + (pendingId % 100_000).toInt()

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.bank_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.bank_channel_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun openIntent(context: Context, pendingId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_PENDING_BANK_ID, pendingId)
        return PendingIntent.getActivity(
            context,
            notificationId(pendingId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
