package com.funmanager.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.funmanager.R
import com.funmanager.data.Budget
import com.funmanager.data.BudgetAdjustment
import com.funmanager.data.Category
import com.funmanager.data.Transaction
import com.funmanager.data.TransactionType
import com.funmanager.domain.BillingCycle
import com.funmanager.domain.BudgetLevel
import com.funmanager.domain.BudgetProgress
import com.funmanager.domain.BudgetSuggestion
import com.funmanager.domain.CategoryBudget
import com.funmanager.domain.ReallocationError
import com.funmanager.domain.applyAdjustments
import com.funmanager.domain.budgetOverview
import com.funmanager.domain.formatVnd
import com.funmanager.domain.groupDigits
import com.funmanager.domain.maxReallocatable
import com.funmanager.domain.netAdjustments
import com.funmanager.domain.parseVnd
import com.funmanager.domain.reduceSuggestion
import com.funmanager.domain.summarize
import com.funmanager.domain.validateReallocation
import com.funmanager.ui.components.BlockBorder
import com.funmanager.ui.components.BlockCard
import com.funmanager.ui.components.BudgetBar
import com.funmanager.ui.components.CategoryIcon
import com.funmanager.ui.components.CategoryPicker
import com.funmanager.ui.components.DayOfMonthPicker
import com.funmanager.ui.components.HeroCard
import com.funmanager.ui.components.MoneyText
import com.funmanager.ui.components.MonthSelector
import com.funmanager.ui.components.color
import com.funmanager.ui.components.formatAmountInput
import com.funmanager.ui.components.label
import com.funmanager.ui.components.onAccentBlock
import com.funmanager.ui.theme.ExpenseColor
import com.funmanager.ui.theme.FunManagerTheme
import com.funmanager.ui.theme.LocalAppColors
import com.funmanager.ui.theme.WarningColor
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun BudgetRoute(viewModel: BudgetViewModel = viewModel(factory = BudgetViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BudgetScreen(
        state,
        viewModel::onMonthChange,
        viewModel::setLimit,
        viewModel::reallocate,
        viewModel::undoAdjustment,
        viewModel::applyLimits,
        viewModel::setCycleStartDay,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    state: BudgetUiState,
    onMonthChange: (YearMonth) -> Unit,
    onSetLimit: (categoryId: Long, text: String) -> Unit,
    onReallocate: (fromId: Long, toId: Long, amountText: String) -> Unit,
    onUndoAdjustment: (id: Long) -> Unit,
    onApplyLimits: (Map<Long, Long>) -> Unit,
    onSetCycleStartDay: (Int) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var reallocating by rememberSaveable { mutableStateOf(false) }
    var suggesting by rememberSaveable { mutableStateOf(false) }
    var choosingCycle by rememberSaveable { mutableStateOf(false) }
    val canReallocate = state.overview.categories.any { maxReallocatable(it.progress) > 0 }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_budget)) }) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { MonthSelector(state.month, onMonthChange, cycle = state.cycle) }
            item { TotalBudgetCard(state, onClick = { editing = Budget.TOTAL_CATEGORY_ID }) }
            item {
                Text(
                    stringResource(R.string.budget_carry_over_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { CycleRow(state.cycle, onClick = { choosingCycle = true }) }
            state.suggestion?.let { suggestion ->
                item {
                    OutlinedButton(onClick = { suggesting = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.suggest_budget_button, suggestion.months))
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.budget_by_category),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { reallocating = true }, enabled = canReallocate) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reallocate_short))
                    }
                }
            }
            if (state.adjustments.isNotEmpty()) {
                item { AdjustmentsCard(state, onUndoAdjustment) }
            }
            items(state.overview.categories, key = { it.category.id }) { row ->
                CategoryBudgetCard(
                    row,
                    inheritedSince(state, row.category.id),
                    state.netAdjustment[row.category.id] ?: 0L,
                    onClick = { editing = row.category.id },
                )
            }
        }
    }

    editing?.let { categoryId ->
        val name = if (categoryId == Budget.TOTAL_CATEGORY_ID) {
            stringResource(R.string.total_budget)
        } else {
            state.overview.categories.firstOrNull { it.category.id == categoryId }?.category?.name.orEmpty()
        }
        LimitDialog(
            title = name,
            month = state.month,
            initial = state.baseLimits[categoryId],
            suggested = state.suggestion?.let { if (categoryId == Budget.TOTAL_CATEGORY_ID) it.total else it.byCategory[categoryId] },
            suggestionMonths = state.suggestion?.months ?: 0,
            onDismiss = { editing = null },
            onSave = { text ->
                onSetLimit(categoryId, text)
                editing = null
            },
        )
    }

    val suggestion = state.suggestion
    if (suggesting && suggestion != null) {
        SuggestDialog(
            month = state.month,
            suggestion = suggestion,
            rows = state.overview.categories,
            currentTotal = state.baseLimits[Budget.TOTAL_CATEGORY_ID],
            currentLimits = state.baseLimits,
            onDismiss = { suggesting = false },
            onApply = { limits ->
                onApplyLimits(limits)
                suggesting = false
            },
        )
    }

    if (choosingCycle) {
        CycleDialog(
            initial = state.cycle.startDay,
            onDismiss = { choosingCycle = false },
            onSave = { day ->
                onSetCycleStartDay(day)
                choosingCycle = false
            },
        )
    }

    if (reallocating) {
        ReallocateDialog(
            month = state.month,
            rows = state.overview.categories,
            onDismiss = { reallocating = false },
            onSave = { from, to, text ->
                onReallocate(from, to, text)
                reallocating = false
            },
        )
    }
}

/**
 * Đặt hạn mức hàng loạt theo mức chi trung bình các tháng trước. Mặc định chọn sẵn danh mục chưa có
 * hạn mức; có tuỳ chọn giảm 10% để tiết kiệm.
 */
@Composable
private fun SuggestDialog(
    month: YearMonth,
    suggestion: BudgetSuggestion,
    rows: List<CategoryBudget>,
    currentTotal: Long?,
    currentLimits: Map<Long, Long>,
    onDismiss: () -> Unit,
    onApply: (Map<Long, Long>) -> Unit,
) {
    val suggestedRows = rows.filter { it.category.id in suggestion.byCategory }
    var selected by rememberSaveable {
        mutableStateOf(
            (suggestedRows.map { it.category.id }.filter { it !in currentLimits } +
                listOfNotNull(Budget.TOTAL_CATEGORY_ID.takeIf { currentTotal == null })).toSet().toList(),
        )
    }
    var reduce by rememberSaveable { mutableStateOf(false) }
    val percent = if (reduce) SAVING_PERCENT else 0
    fun value(id: Long): Long {
        val base = if (id == Budget.TOTAL_CATEGORY_ID) suggestion.total else suggestion.byCategory.getValue(id)
        return reduceSuggestion(base, percent)
    }
    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
        title = { Text(stringResource(R.string.suggest_budget_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.suggest_budget_note, suggestion.months, month.label()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    Modifier.fillMaxWidth().clickable { reduce = !reduce }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.suggest_reduce, SAVING_PERCENT),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = reduce, onCheckedChange = { reduce = it })
                }
                HorizontalDivider()
                SuggestRow(
                    name = stringResource(R.string.total_budget),
                    current = currentTotal,
                    suggested = value(Budget.TOTAL_CATEGORY_ID),
                    checked = Budget.TOTAL_CATEGORY_ID in selected,
                    onToggle = { toggle(Budget.TOTAL_CATEGORY_ID) },
                )
                suggestedRows.forEach { row ->
                    SuggestRow(
                        name = row.category.name,
                        current = currentLimits[row.category.id],
                        suggested = value(row.category.id),
                        checked = row.category.id in selected,
                        onToggle = { toggle(row.category.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(selected.associateWith(::value)) },
                enabled = selected.isNotEmpty(),
            ) { Text(stringResource(R.string.suggest_apply, selected.size)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun SuggestRow(name: String, current: Long?, suggested: Long, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                current?.let { stringResource(R.string.suggest_current, formatVnd(it)) } ?: stringResource(R.string.not_set),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MoneyText(suggested, style = MaterialTheme.typography.bodyMedium)
    }
}

private const val SAVING_PERCENT = 10

/** Danh sách các lần chuyển hạn mức trong tháng, mỗi dòng có nút hoàn tác. */
@Composable
private fun AdjustmentsCard(state: BudgetUiState, onUndo: (Long) -> Unit) {
    val names = state.overview.categories.associate { it.category.id to it.category.name }
    BlockCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp, end = 4.dp)) {
            Text(stringResource(R.string.adjustments_title), style = MaterialTheme.typography.titleSmall)
            state.adjustments.forEach { a ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.adjustment_line, names[a.fromCategoryId].orEmpty(), names[a.toCategoryId].orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    MoneyText(a.amount, style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { onUndo(a.id) }) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.undo_adjustment))
                    }
                }
            }
        }
    }
}

/** Chọn danh mục nguồn (còn hạn mức chưa tiêu), danh mục đích và số tiền; chỉ tác động tháng [month]. */
@Composable
private fun ReallocateDialog(
    month: YearMonth,
    rows: List<CategoryBudget>,
    onDismiss: () -> Unit,
    onSave: (fromId: Long, toId: Long, text: String) -> Unit,
) {
    val sources = rows.filter { maxReallocatable(it.progress) > 0 }
    var fromId by rememberSaveable { mutableStateOf(sources.singleOrNull()?.category?.id) }
    var toId by rememberSaveable { mutableStateOf<Long?>(null) }
    var text by rememberSaveable { mutableStateOf("") }
    val max = maxReallocatable(rows.firstOrNull { it.category.id == fromId }?.progress)
    val error = validateReallocation(fromId, toId, parseVnd(text), max)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
        title = { Text(stringResource(R.string.reallocate)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.reallocate_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CategoryPicker(
                    categories = sources.map { it.category },
                    selectedId = fromId,
                    onSelect = { id ->
                        fromId = id
                        if (toId == id) toId = null
                    },
                    isError = false,
                    title = stringResource(R.string.reallocate_from),
                )
                CategoryPicker(
                    categories = rows.map { it.category }.filter { it.id != fromId },
                    selectedId = toId,
                    onSelect = { toId = it },
                    isError = false,
                    title = stringResource(R.string.reallocate_to),
                )
                OutlinedTextField(
                    value = TextFieldValue(text, selection = TextRange(text.length)),
                    onValueChange = { v -> text = formatAmountInput(v.text) },
                    label = { Text(stringResource(R.string.reallocate_amount)) },
                    suffix = { Text("₫") },
                    isError = error == ReallocationError.EXCEEDS_REMAINING,
                    supportingText = {
                        Text(
                            when {
                                fromId == null -> stringResource(R.string.reallocate_pick_source)
                                error == ReallocationError.EXCEEDS_REMAINING ->
                                    stringResource(R.string.reallocate_exceeds, formatVnd(max))
                                else -> stringResource(R.string.reallocate_hint, formatVnd(max), month.label())
                            },
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val from = fromId
                    val to = toId
                    if (from != null && to != null) onSave(from, to, text)
                },
                enabled = error == null,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Ngân sách tổng: thẻ nổi bật khối màu chủ đạo, số còn lại cỡ lớn — tách biệt hẳn với thẻ danh mục. */
@Composable
private fun TotalBudgetCard(state: BudgetUiState, onClick: () -> Unit) {
    val total = state.overview.total
    val since = inheritedSince(state, Budget.TOTAL_CATEGORY_ID)
    val on = onAccentBlock()
    HeroCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = on, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.total_budget),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = on,
                modifier = Modifier.weight(1f),
            )
            if (total != null) {
                Text(
                    "${(total.ratio * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = on,
                    modifier = Modifier
                        .background(on.copy(alpha = 0.18f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (total == null) {
            Text(
                stringResource(R.string.spent_amount, formatVnd(state.overview.totalSpent)),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = on,
            )
            Text(stringResource(R.string.tap_to_set_budget), style = MaterialTheme.typography.bodyMedium, color = on.copy(alpha = 0.85f))
            return@HeroCard
        }
        val exceeded = total.level == BudgetLevel.EXCEEDED
        Text(
            stringResource(if (exceeded) R.string.over_by else R.string.remaining),
            style = MaterialTheme.typography.labelLarge,
            color = on.copy(alpha = 0.85f),
        )
        Text(
            formatVnd(if (exceeded) -total.remaining else total.remaining),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = on,
        )
        LinearProgressIndicator(
            progress = { total.ratio.coerceIn(0f, 1f) },
            color = on,
            trackColor = on.copy(alpha = 0.22f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
        )
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.spent), style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.85f))
                Text(formatVnd(total.spent), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = on)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.limit), style = MaterialTheme.typography.labelMedium, color = on.copy(alpha = 0.85f))
                Text(formatVnd(total.limit), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = on)
            }
        }
        if (total.level != BudgetLevel.OK) {
            // Cảnh báo nổi trên khối màu: viên trắng viền mực như miếng dán (chữ nói rõ gần chạm hay đã vượt).
            val pill = RoundedCornerShape(50)
            Text(
                stringResource(if (exceeded) R.string.total_over_warning else R.string.total_near_warning),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = LocalAppColors.current.onAccent,
                modifier = Modifier
                    .background(LocalAppColors.current.accentInset, pill)
                    .border(BlockBorder, LocalAppColors.current.accentEdge, pill)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (since != null) {
            Text(
                stringResource(R.string.budget_since, "%02d/%d".format(since.monthValue, since.year)),
                style = MaterialTheme.typography.labelSmall,
                color = on.copy(alpha = 0.75f),
            )
        }
    }
}

/** Tháng bắt đầu áp dụng nếu hạn mức được kế thừa từ tháng trước; null nếu đặt ngay trong tháng đang xem. */
private fun inheritedSince(state: BudgetUiState, categoryId: Long): YearMonth? =
    state.since[categoryId]?.takeIf { it < state.month }

@Composable
private fun CategoryBudgetCard(row: CategoryBudget, since: YearMonth?, adjustment: Long, onClick: () -> Unit) {
    BudgetCard(
        icon = { CategoryIcon(row.category, size = 44.dp) },
        title = row.category.name,
        since = since,
        adjustment = adjustment,
        progress = row.progress,
        spent = row.spent,
        emptyHint = stringResource(R.string.tap_to_set_limit),
        onClick = onClick,
    )
}

/** Thẻ ngân sách: tiêu đề + % đã dùng, đã chi / hạn mức, thanh tiến độ, số còn lại (hoặc gợi ý đặt hạn mức). */
@Composable
private fun BudgetCard(
    icon: @Composable () -> Unit,
    title: String,
    since: YearMonth?,
    adjustment: Long,
    progress: BudgetProgress?,
    spent: Long,
    emptyHint: String,
    onClick: () -> Unit,
) {
    BlockCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (since != null) {
                        Text(
                            stringResource(R.string.budget_since, "%02d/%d".format(since.monthValue, since.year)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (adjustment != 0L) {
                        val signed = if (adjustment > 0) "+${formatVnd(adjustment)}" else formatVnd(adjustment)
                        Text(
                            stringResource(R.string.adjustment_in_month, signed),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                StatusPill(progress)
            }
            if (progress == null) {
                Text(stringResource(R.string.spent_amount, formatVnd(spent)), style = MaterialTheme.typography.bodyMedium)
                Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth()) {
                    LabeledAmount(stringResource(R.string.spent), progress.spent, progress.level.color(), Modifier.weight(1f))
                    LabeledAmount(stringResource(R.string.limit), progress.limit, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), end = true)
                }
                BudgetBar(progress)
                val message = when (progress.level) {
                    BudgetLevel.EXCEEDED -> stringResource(R.string.budget_exceeded, formatVnd(-progress.remaining))
                    BudgetLevel.WARNING -> stringResource(R.string.budget_warning, formatVnd(progress.remaining))
                    BudgetLevel.OK -> stringResource(R.string.budget_remaining, formatVnd(progress.remaining))
                }
                Text(message, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = progress.level.color())
            }
        }
    }
}

/** Viên nhỏ góc phải: % đã dùng (màu theo mức) hoặc "Chưa đặt". */
@Composable
private fun StatusPill(progress: BudgetProgress?) {
    val color = progress?.level?.color() ?: MaterialTheme.colorScheme.onSurfaceVariant
    val text = progress?.let { "${(it.ratio * 100).roundToInt()}%" } ?: stringResource(R.string.not_set)
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun LabeledAmount(label: String, amount: Long, color: Color, modifier: Modifier = Modifier, end: Boolean = false) {
    Column(modifier, horizontalAlignment = if (end) Alignment.End else Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(amount, color = color, style = MaterialTheme.typography.titleSmall)
    }
}

/** Dòng "Mỗi tháng bắt đầu từ ngày N  [Đổi]". */
@Composable
private fun CycleRow(cycle: BillingCycle, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Event,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.cycle_start_day, cycle.startDay),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClick) { Text(stringResource(R.string.cycle_change)) }
    }
}

/** Chọn ngày bắt đầu kỳ (1..28) cho toàn app. */
@Composable
private fun CycleDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var day by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Event, contentDescription = null) },
        title = { Text(stringResource(R.string.cycle_dialog_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.cycle_dialog_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DayOfMonthPicker(day, onSelect = { day = it }, maxDay = BillingCycle.MAX_START_DAY)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(day) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LimitDialog(
    title: String,
    month: YearMonth,
    initial: Long?,
    suggested: Long?,
    suggestionMonths: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val initialText = initial?.let { groupDigits(it.toString()) }.orEmpty()
    var value by remember { mutableStateOf(TextFieldValue(initialText, selection = TextRange(initialText.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Savings, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { v ->
                        val formatted = formatAmountInput(v.text)
                        value = TextFieldValue(formatted, selection = TextRange(formatted.length))
                    },
                    label = { Text(stringResource(R.string.monthly_limit)) },
                    suffix = { Text("₫") },
                    supportingText = { Text(stringResource(R.string.limit_hint_from, month.label())) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.focusRequester(focus),
                )
                if (suggested != null) {
                    TextButton(onClick = {
                        val text = groupDigits(suggested.toString())
                        value = TextFieldValue(text, selection = TextRange(text.length))
                    }) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.suggest_use_average, suggestionMonths, formatVnd(suggested)))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value.text) }) { Text(stringResource(R.string.save)) } },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onSave("") }) {
                        Text(stringResource(R.string.remove_limit), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun BudgetScreenPreview() {
    val month = YearMonth.of(2026, 11)
    val food = Category(1, "Ăn uống", "food", 0xFFEF5350, TransactionType.EXPENSE)
    val entertainment = Category(2, "Giải trí", "entertainment", 0xFFEC407A, TransactionType.EXPENSE)
    val cats = listOf(food, entertainment)
    val txs = listOf(
        Transaction(1, 2_700_000, TransactionType.EXPENSE, 1, month.atDay(3)),
        Transaction(2, 400_000, TransactionType.EXPENSE, 2, month.atDay(4)),
    )
    val budgets = listOf(Budget(month, 0, 5_000_000), Budget(month, 1, 3_000_000))
    FunManagerTheme {
        BudgetScreen(
            BudgetUiState(
                month = month,
                cycle = BillingCycle(10),
                overview = budgetOverview(summarize(txs, cats), budgets, cats),
                limits = budgets.associate { it.categoryId to it.limit },
            ),
            onMonthChange = {},
            onSetLimit = { _, _ -> },
            onReallocate = { _, _, _ -> },
            onUndoAdjustment = {},
            onApplyLimits = {},
            onSetCycleStartDay = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BudgetScreenReallocatedPreview() {
    val month = YearMonth.of(2026, 11)
    val food = Category(1, "Ăn uống", "food", 0xFFEF5350, TransactionType.EXPENSE)
    val entertainment = Category(2, "Giải trí", "entertainment", 0xFFEC407A, TransactionType.EXPENSE)
    val cats = listOf(food, entertainment)
    val txs = listOf(Transaction(1, 3_200_000, TransactionType.EXPENSE, 1, month.atDay(3)))
    val base = listOf(Budget(month, 1, 3_000_000), Budget(month, 2, 1_000_000))
    val adjustments = listOf(BudgetAdjustment(1, month, fromCategoryId = 2, toCategoryId = 1, amount = 500_000))
    val budgets = applyAdjustments(base, adjustments, month)
    FunManagerTheme {
        BudgetScreen(
            BudgetUiState(
                month = month,
                overview = budgetOverview(summarize(txs, cats), budgets, cats),
                limits = budgets.associate { it.categoryId to it.limit },
                baseLimits = base.associate { it.categoryId to it.limit },
                adjustments = adjustments,
                netAdjustment = netAdjustments(adjustments),
            ),
            onMonthChange = {},
            onSetLimit = { _, _ -> },
            onReallocate = { _, _, _ -> },
            onUndoAdjustment = {},
            onApplyLimits = {},
            onSetCycleStartDay = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CycleDialogPreview() {
    FunManagerTheme { CycleDialog(initial = 10, onDismiss = {}, onSave = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ReallocateDialogPreview() {
    val month = YearMonth.of(2026, 11)
    val food = Category(1, "Ăn uống", "food", 0xFFEF5350, TransactionType.EXPENSE)
    val entertainment = Category(2, "Giải trí", "entertainment", 0xFFEC407A, TransactionType.EXPENSE)
    val rows = listOf(
        CategoryBudget(food, 2_700_000, BudgetProgress(2_700_000, 3_000_000)),
        CategoryBudget(entertainment, 200_000, BudgetProgress(200_000, 1_000_000)),
    )
    FunManagerTheme { ReallocateDialog(month, rows, onDismiss = {}, onSave = { _, _, _ -> }) }
}

@Preview(showBackground = true)
@Composable
private fun SuggestDialogPreview() {
    val month = YearMonth.of(2026, 12)
    val food = Category(1, "Ăn uống", "food", 0xFFEF5350, TransactionType.EXPENSE)
    val entertainment = Category(2, "Giải trí", "entertainment", 0xFFEC407A, TransactionType.EXPENSE)
    val rows = listOf(CategoryBudget(food, 0, null), CategoryBudget(entertainment, 0, BudgetProgress(0, 1_000_000)))
    FunManagerTheme {
        SuggestDialog(
            month = month,
            suggestion = BudgetSuggestion(3, mapOf(1L to 3_010_000L, 2L to 820_000L)),
            rows = rows,
            currentTotal = null,
            currentLimits = mapOf(2L to 1_000_000L),
            onDismiss = {},
            onApply = {},
        )
    }
}
