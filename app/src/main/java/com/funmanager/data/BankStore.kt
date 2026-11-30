package com.funmanager.data

import android.content.Context
import com.funmanager.domain.rememberSeen

/** Cài đặt tự ghi từ thông báo ngân hàng, lưu trong SharedPreferences. */
class BankStore(context: Context) {
    private val prefs = context.getSharedPreferences("bank", Context.MODE_PRIVATE)

    /** Ví ghi các giao dịch VietinBank; null = chưa chọn (dùng ví đầu tiên). */
    var walletId: Long?
        get() = prefs.getLong(KEY_WALLET, NO_WALLET).takeIf { it != NO_WALLET }
        set(value) = prefs.edit().putLong(KEY_WALLET, value ?: NO_WALLET).apply()

    /**
     * Đánh dấu thông báo [id] đã xử lý; trả về false nếu đã xử lý trước đó (thông báo được
     * đăng lại, hoặc được quét lại khi listener kết nối).
     */
    @Synchronized
    fun markSeen(id: String): Boolean {
        val seen = prefs.getString(KEY_SEEN, null)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty()
        val updated = rememberSeen(seen, id) ?: return false
        prefs.edit().putString(KEY_SEEN, updated.joinToString("\n")).apply()
        return true
    }

    private companion object {
        const val KEY_SEEN = "seen_notifications"
        const val KEY_WALLET = "wallet_id"
        const val NO_WALLET = -1L
    }
}
