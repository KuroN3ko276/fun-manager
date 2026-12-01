package com.funmanager.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * Kỳ thu chi hằng tháng bắt đầu từ ngày [startDay] (ví dụ ngày nhận lương).
 * Kỳ được gọi theo tháng bắt đầu: với [startDay] = 10, "Tháng 11" là 10/11 → 9/12.
 * [startDay] = 1 là tháng dương lịch.
 */
data class BillingCycle(val startDay: Int = 1) {
    init {
        require(startDay in 1..MAX_START_DAY) { "startDay must be in 1..$MAX_START_DAY" }
    }

    val isCalendar: Boolean get() = startDay == 1

    fun start(month: YearMonth): LocalDate = month.atDay(startDay)

    fun end(month: YearMonth): LocalDate = start(month.plusMonths(1)).minusDays(1)

    fun range(month: YearMonth): ClosedRange<LocalDate> = start(month)..end(month)

    /** Kỳ chứa ngày [date]. */
    fun periodOf(date: LocalDate): YearMonth {
        val month = YearMonth.from(date)
        return if (date.dayOfMonth >= startDay) month else month.minusMonths(1)
    }

    companion object {
        /** Giới hạn 28 để tháng nào (kể cả tháng 2) cũng có ngày bắt đầu. */
        const val MAX_START_DAY = 28
        val CALENDAR = BillingCycle(1)
    }
}
