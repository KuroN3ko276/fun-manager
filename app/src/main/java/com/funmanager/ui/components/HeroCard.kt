package com.funmanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funmanager.domain.formatVnd
import com.funmanager.ui.theme.LocalAppColors

/** Thẻ nổi bật: khối màu chủ đạo, viền & bóng mực (số dư, tổng tài sản…). */
@Composable
fun HeroCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    BrutalBox(
        color = LocalAppColors.current.accent,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = LocalAppColors.current.accentEdge,
        onClick = onClick,
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

/** Thẻ số dư tháng: số dư lớn + hai viên thu / chi. */
@Composable
fun BalanceHero(label: String, balance: Long, income: Long, expense: Long, incomeLabel: String, expenseLabel: String) {
    val on = onAccentBlock()
    HeroCard {
        Text(label, style = MaterialTheme.typography.titleSmall, color = on)
        Text(
            formatVnd(balance),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            color = on,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.size(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroPill(Icons.AutoMirrored.Filled.TrendingUp, incomeLabel, income)
            HeroPill(Icons.AutoMirrored.Filled.TrendingDown, expenseLabel, expense)
        }
    }
}

@Composable
fun RowScope.HeroPill(icon: ImageVector, label: String, amount: Long) {
    // Viên nằm trên khối màu: nền trắng viền mực ở cả hai chế độ, như một miếng dán.
    val colors = LocalAppColors.current
    val on = colors.onAccent
    Row(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.accentInset)
            .border(BlockBorder, colors.accentEdge, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = on, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = on)
            Text(
                formatVnd(amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = on,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
