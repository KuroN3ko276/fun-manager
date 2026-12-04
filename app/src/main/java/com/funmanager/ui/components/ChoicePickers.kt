package com.funmanager.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funmanager.R

/**
 * Lưới chọn biểu tượng (một lựa chọn). Mỗi ô là một radio có tên tiếng Việt để trình đọc màn hình
 * đọc được "Ăn uống, đã chọn".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconChoices(
    icons: List<Pair<String, ImageVector>>,
    selectedKey: String,
    selectedColor: Color,
    onSelect: (String) -> Unit,
    size: Dp = 40.dp,
) {
    Column {
        Text(stringResource(R.string.icon), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            icons.forEach { (key, icon) ->
                val selected = key == selectedKey
                val label = iconLabel(key)
                IconBubble(
                    icon = icon,
                    color = if (selected) selectedColor else MaterialTheme.colorScheme.outline,
                    size = size,
                    modifier = Modifier
                        .selectable(selected = selected, onClick = { onSelect(key) }, role = Role.RadioButton)
                        .semantics { contentDescription = label }
                        .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                )
            }
        }
    }
}

/** Lưới chọn màu (một lựa chọn); màu đang chọn có dấu ✓ và được đọc tên kèm trạng thái. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorChoices(selected: Long, onSelect: (Long) -> Unit, colors: List<Long> = CATEGORY_COLORS) {
    Column {
        Text(stringResource(R.string.color), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            colors.forEachIndexed { index, color ->
                val isSelected = color == selected
                val label = colorLabel(index)
                IconBubble(
                    icon = Icons.Filled.Check,
                    color = Color(color),
                    size = 36.dp,
                    iconTint = if (isSelected) Color.White else Color.Transparent,
                    modifier = Modifier
                        .selectable(selected = isSelected, onClick = { onSelect(color) }, role = Role.RadioButton)
                        .semantics { contentDescription = label },
                )
            }
        }
    }
}

@Composable
private fun iconLabel(key: String): String = stringResource(ICON_LABELS[key] ?: R.string.icon_other)

@Composable
private fun colorLabel(index: Int): String =
    COLOR_LABELS.getOrNull(index)?.let { stringResource(it) } ?: stringResource(R.string.color_n, index + 1)

private val ICON_LABELS: Map<String, Int> = mapOf(
    "food" to R.string.icon_food,
    "cafe" to R.string.icon_cafe,
    "transport" to R.string.icon_transport,
    "fuel" to R.string.icon_fuel,
    "travel" to R.string.icon_travel,
    "home" to R.string.icon_home,
    "bill" to R.string.icon_bill,
    "electric" to R.string.icon_electric,
    "water" to R.string.icon_water,
    "internet" to R.string.icon_internet,
    "phone" to R.string.icon_phone,
    "shopping" to R.string.icon_shopping,
    "clothes" to R.string.icon_clothes,
    "entertainment" to R.string.icon_entertainment,
    "game" to R.string.icon_game,
    "sport" to R.string.icon_sport,
    "health" to R.string.icon_health,
    "beauty" to R.string.icon_beauty,
    "education" to R.string.icon_education,
    "kids" to R.string.icon_kids,
    "pets" to R.string.icon_pets,
    "gift" to R.string.icon_gift,
    "salary" to R.string.icon_salary,
    "work" to R.string.icon_work,
    "bonus" to R.string.icon_bonus,
    "invest" to R.string.icon_invest,
    "savings" to R.string.icon_savings,
    "other" to R.string.icon_other,
    "cash" to R.string.icon_cash,
    "wallet" to R.string.icon_wallet,
    "bank" to R.string.icon_bank,
    "card" to R.string.icon_card,
    "ewallet" to R.string.icon_ewallet,
)

/** Tên màu theo đúng thứ tự [CATEGORY_COLORS]. */
private val COLOR_LABELS: List<Int> = listOf(
    R.string.color_red,
    R.string.color_pink,
    R.string.color_purple,
    R.string.color_deep_purple,
    R.string.color_indigo,
    R.string.color_blue,
    R.string.color_cyan,
    R.string.color_teal,
    R.string.color_green,
    R.string.color_light_green,
    R.string.color_yellow,
    R.string.color_orange,
    R.string.color_deep_orange,
    R.string.color_brown,
    R.string.color_blue_grey,
)
