package com.funmanager

import android.content.Context
import com.funmanager.bank.BankManager
import com.funmanager.data.AppDatabase
import com.funmanager.data.CycleStore
import com.funmanager.data.FinanceRepository
import com.funmanager.data.LockStore
import com.funmanager.data.ThemeStore
import com.funmanager.domain.BillingCycle
import com.funmanager.lock.AppLockManager
import com.funmanager.reminder.ReminderManager
import com.funmanager.ui.AppMessages
import com.funmanager.ui.theme.Accent
import com.funmanager.widget.SummaryWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

/** DI thủ công: giữ các đối tượng dùng chung toàn app. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val cycleStore = CycleStore(appContext)

    /** Kỳ thu chi (ngày bắt đầu tháng); đổi ở màn Ngân sách. */
    private val cycleFlow = MutableStateFlow(cycleStore.cycle)

    val repository = FinanceRepository(AppDatabase.build(appContext), cycleFlow)

    val appLock = AppLockManager(LockStore(appContext))

    val reminders = ReminderManager(appContext)

    val bank = BankManager(appContext)

    private val themeStore = ThemeStore(appContext)

    /** Màu chủ đạo hiện tại; đổi ở màn Giao diện. */
    val accent = MutableStateFlow(themeStore.accent)

    fun setAccent(value: Accent) {
        themeStore.accent = value
        accent.value = value
        SummaryWidgetProvider.updateAll(appContext)
    }

    /** Phạm vi coroutine sống cùng app, cho các việc nền ngắn. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Snackbar dùng chung (hoàn tác, đã lưu vào tháng khác, lỗi lưu). */
    val messages = AppMessages(appScope)

    /** Tháng (kỳ) đang xem, dùng chung giữa các tab. */
    val selectedMonth = MutableStateFlow(repository.currentMonth())

    /** Đổi ngày bắt đầu kỳ; chuyển về kỳ hiện tại để không đứng ở một kỳ đã đổi nghĩa. */
    fun setCycle(value: BillingCycle) {
        if (value == cycleFlow.value) return
        cycleStore.cycle = value
        cycleFlow.value = value
        selectedMonth.value = repository.currentMonth()
    }

    init {
        watchForWidget()
    }

    /** Tạo các giao dịch định kỳ đã đến hạn. */
    fun runRecurring() {
        appScope.launch { repository.generateDueRecurring() }
    }

    /** Vẽ lại widget mỗi khi giao dịch, ngân sách của kỳ hiện tại, danh mục hoặc kỳ thay đổi. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun watchForWidget() {
        appScope.launch {
            cycleFlow.flatMapLatest { cycle ->
                val month = cycle.periodOf(LocalDate.now())
                combine(repository.transactionsIn(month, cycle), repository.budgetsIn(month), repository.categories) { _, _, _ -> }
            }
                .collectLatest {
                    delay(WIDGET_DEBOUNCE_MS)
                    SummaryWidgetProvider.updateAll(appContext)
                }
        }
    }

    private companion object {
        const val WIDGET_DEBOUNCE_MS = 500L
    }
}
