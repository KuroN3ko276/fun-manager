package com.funmanager.data

import android.content.Context
import com.funmanager.domain.BillingCycle

/** Lưu ngày bắt đầu kỳ thu chi hằng tháng. */
class CycleStore(context: Context) {
    private val prefs = context.getSharedPreferences("cycle", Context.MODE_PRIVATE)

    var cycle: BillingCycle
        get() = BillingCycle(prefs.getInt(KEY_START_DAY, 1).coerceIn(1, BillingCycle.MAX_START_DAY))
        set(value) = prefs.edit().putInt(KEY_START_DAY, value.startDay).apply()

    private companion object {
        const val KEY_START_DAY = "start_day"
    }
}
