package com.funmanager.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.funmanager.FunManagerApp
import com.funmanager.MainActivity
import com.funmanager.R
import com.funmanager.data.ThemeStore
import com.funmanager.data.WidgetData
import com.funmanager.domain.BudgetLevel
import com.funmanager.domain.DailyAllowance
import com.funmanager.domain.WidgetCategoryLine
import com.funmanager.domain.formatVnd
import com.funmanager.ui.components.label
import com.funmanager.ui.theme.paletteFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget màn hình chính (kiểu khối neo-brutalism): tổng chi tháng, số còn tiêu được hôm nay và
 * số tiền còn lại của các danh mục đã chọn.
 * Không hiển thị thu nhập.
 */
class SummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                appWidgetIds.forEach { render(context, manager, it) }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = WidgetConfigStore(context)
        appWidgetIds.forEach(store::delete)
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val ROWS = listOf(
            Row(R.id.cat_row_1, R.id.cat_dot_1, R.id.cat_name_1, R.id.cat_amount_1, R.id.cat_progress_1),
            Row(R.id.cat_row_2, R.id.cat_dot_2, R.id.cat_name_2, R.id.cat_amount_2, R.id.cat_progress_2),
            Row(R.id.cat_row_3, R.id.cat_dot_3, R.id.cat_name_3, R.id.cat_amount_3, R.id.cat_progress_3),
            Row(R.id.cat_row_4, R.id.cat_dot_4, R.id.cat_name_4, R.id.cat_amount_4, R.id.cat_progress_4),
        )

        /** Vẽ lại mọi widget đang đặt trên màn hình chính. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SummaryWidgetProvider::class.java))
            if (ids.isEmpty()) return
            scope.launch { ids.forEach { render(context, manager, it) } }
        }

        /** Vẽ lại một widget (sau khi lưu cấu hình). */
        fun update(context: Context, widgetId: Int) {
            scope.launch { render(context, AppWidgetManager.getInstance(context), widgetId) }
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val app = context.applicationContext as FunManagerApp
            val config = WidgetConfigStore(context).get(widgetId)
            val data = app.container.repository.widgetData(app.container.repository.currentMonth(), config.categoryIds)
            manager.updateAppWidget(widgetId, buildViews(context, widgetId, config, data))
        }

        /**
         * Android 12+ chọn bố cục theo kích thước đang đặt: 2×2 chỉ một khối số chính, 4×2 thêm "hôm nay",
         * cao hơn thì thêm các danh mục. Bản cũ hơn luôn dùng bố cục đầy đủ.
         */
        private fun buildViews(context: Context, widgetId: Int, config: WidgetConfig, data: WidgetData): RemoteViews {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return buildViews(context, widgetId, config, data, WidgetSize.LARGE)
            return RemoteViews(
                WidgetSize.entries.associate { size ->
                    SizeF(size.minWidthDp, size.minHeightDp) to buildViews(context, widgetId, config, data, size)
                },
            )
        }

        private fun buildViews(context: Context, widgetId: Int, config: WidgetConfig, data: WidgetData, size: WidgetSize): RemoteViews {
            val views = RemoteViews(context.packageName, size.layout)
            val s = data.snapshot
            val budget = s.budget
            val accent = accentColor(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(R.id.widget_add, "setBackgroundTintList", ColorStateList.valueOf(accent))
                // Khối chính đổi màu khi gần chạm / vượt ngân sách tổng.
                val block = when (budget?.level) {
                    BudgetLevel.WARNING -> context.getColor(R.color.widget_block_warning)
                    BudgetLevel.EXCEEDED -> context.getColor(R.color.widget_block_over)
                    else -> accent
                }
                views.setColorStateList(R.id.widget_hero, "setBackgroundTintList", ColorStateList.valueOf(block))
            }
            views.setTextViewText(R.id.widget_month, s.month.label())

            // Ô nhỏ ưu tiên "hôm nay còn tiêu được" vì đó là con số cần nhất khi liếc nhanh.
            val allowance = data.allowance?.takeIf { it.perDay != 0L }
            if (size == WidgetSize.SMALL && allowance != null) {
                val over = allowance.leftToday < 0
                views.setTextViewText(
                    R.id.widget_hero_label,
                    context.getString(if (over) R.string.widget_today_over_label else R.string.widget_today_label),
                )
                views.setTextViewText(R.id.widget_expense, formatVnd(if (over) -allowance.leftToday else allowance.leftToday))
            } else {
                views.setTextViewText(R.id.widget_hero_label, context.getString(R.string.widget_spent))
                views.setTextViewText(R.id.widget_expense, formatVnd(s.expense))
            }
            if (budget == null) {
                views.setViewVisibility(R.id.widget_progress, View.GONE)
                if (size != WidgetSize.SMALL) views.setViewVisibility(R.id.widget_detail, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
                views.setProgressBar(R.id.widget_progress, 100, s.budgetPercent, false)
                if (size != WidgetSize.SMALL) {
                    views.setViewVisibility(R.id.widget_detail, View.VISIBLE)
                    val text = if (budget.level == BudgetLevel.EXCEEDED) {
                        context.getString(R.string.widget_over_budget, formatVnd(-budget.remaining), formatVnd(budget.limit))
                    } else {
                        context.getString(R.string.widget_left_budget, formatVnd(budget.remaining), formatVnd(budget.limit))
                    }
                    views.setTextViewText(R.id.widget_detail, text)
                }
            }
            if (size != WidgetSize.SMALL) bindAllowance(context, views, allowance)

            if (size == WidgetSize.LARGE) {
                // Chỉ bố cục lớn có danh mục; tuỳ chọn "ẩn tổng" chỉ áp dụng ở đây để ô nhỏ không trống.
                views.setViewVisibility(R.id.widget_total, if (config.showTotal) View.VISIBLE else View.GONE)
                ROWS.forEachIndexed { i, row ->
                    val line = data.lines.getOrNull(i)
                    if (line == null) views.setViewVisibility(row.root, View.GONE) else bindRow(context, views, row, line)
                }
                views.setViewVisibility(R.id.widget_empty, if (data.lines.isEmpty()) View.VISIBLE else View.GONE)
            }

            views.setOnClickPendingIntent(R.id.widget_root, activityIntent(context, add = false))
            views.setOnClickPendingIntent(R.id.widget_add, activityIntent(context, add = true))
            if (size != WidgetSize.SMALL) views.setOnClickPendingIntent(R.id.widget_settings, configIntent(context, widgetId))
            return views
        }

        /** Viên "Hôm nay còn được tiêu" dưới khối chính (chỉ khi đã đặt ngân sách và chưa vượt cả tháng). */
        private fun bindAllowance(context: Context, views: RemoteViews, allowance: DailyAllowance?) {
            if (allowance == null) {
                views.setViewVisibility(R.id.widget_today, View.GONE)
                return
            }
            views.setViewVisibility(R.id.widget_today, View.VISIBLE)
            val over = allowance.leftToday < 0
            views.setTextViewText(
                R.id.widget_today,
                if (over) {
                    context.getString(R.string.widget_today_over, formatVnd(-allowance.leftToday))
                } else {
                    context.getString(R.string.widget_today_left, formatVnd(allowance.leftToday))
                },
            )
            views.setTextColor(R.id.widget_today, context.getColor(if (over) R.color.widget_expense else R.color.widget_text))
        }

        private fun bindRow(context: Context, views: RemoteViews, row: Row, line: WidgetCategoryLine) {
            views.setViewVisibility(row.root, View.VISIBLE)
            views.setInt(row.dot, "setColorFilter", line.category.color.toInt())
            views.setTextViewText(row.name, line.category.name)
            val budget = line.budget
            if (budget == null) {
                views.setTextViewText(row.amount, context.getString(R.string.widget_cat_spent, formatVnd(line.spent)))
                views.setTextColor(row.amount, context.getColor(R.color.widget_text_secondary))
                views.setViewVisibility(row.progress, View.GONE)
            } else {
                val text = if (budget.level == BudgetLevel.EXCEEDED) {
                    context.getString(R.string.widget_cat_over, formatVnd(-budget.remaining))
                } else {
                    context.getString(R.string.widget_cat_left, formatVnd(budget.remaining))
                }
                views.setTextViewText(row.amount, text)
                views.setTextColor(row.amount, levelColorInt(context, budget.level))
                views.setViewVisibility(row.progress, View.VISIBLE)
                views.setProgressBar(row.progress, 100, (budget.ratio * 100).toInt().coerceIn(0, 100), false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(row.progress, "setProgressTintList", ColorStateList.valueOf(levelColorInt(context, budget.level)))
                }
            }
        }

        /** Màu khối chủ đạo hiện tại theo chế độ sáng/tối của hệ thống. */
        private fun accentColor(context: Context): Int {
            val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            return paletteFor(ThemeStore(context).accent, night).accent.toInt()
        }

        /** Chữ & thanh của danh mục: mực khi ổn, cam/đỏ khi gần chạm / vượt (màu chủ đạo chỉ dùng cho khối). */
        private fun levelColorInt(context: Context, level: BudgetLevel): Int = context.getColor(
            when (level) {
                BudgetLevel.OK -> R.color.widget_ink
                BudgetLevel.WARNING -> R.color.widget_warning
                BudgetLevel.EXCEEDED -> R.color.widget_expense
            },
        )

        private fun activityIntent(context: Context, add: Boolean): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_ADD_TRANSACTION, add)
            return PendingIntent.getActivity(
                context,
                if (add) 1 else 0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun configIntent(context: Context, widgetId: Int): PendingIntent {
            val intent = Intent(context, WidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .putExtra(WidgetConfigActivity.EXTRA_RECONFIGURE, true)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            return PendingIntent.getActivity(
                context,
                CONFIG_REQUEST_BASE + widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private const val CONFIG_REQUEST_BASE = 1000

        private enum class WidgetSize(val layout: Int, val minWidthDp: Float, val minHeightDp: Float) {
            SMALL(R.layout.widget_small, 110f, 110f),
            MEDIUM(R.layout.widget_medium, 180f, 110f),
            LARGE(R.layout.widget_summary, 180f, 260f),
        }

        private data class Row(val root: Int, val dot: Int, val name: Int, val amount: Int, val progress: Int)
    }
}
