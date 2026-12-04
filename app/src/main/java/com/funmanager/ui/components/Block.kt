package com.funmanager.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funmanager.ui.theme.LocalAppColors

/** Độ dày viền mực và độ lệch bóng của mọi khối (phong cách neo-brutalism). */
val BlockBorder = 2.dp
val BlockShadow = 4.dp

/** Nền phẳng màu kem/than của app (đặt phía sau toàn bộ app, đục nên che được nội dung phía sau). */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(LocalAppColors.current.backdrop), content = content)
}

/**
 * Khung khối dùng chung: viền dày + bóng đặc lệch xuống phải. Khối bấm được thì "lún" vào bóng
 * khi nhấn, để người dùng thấy ngay mình đã chạm.
 */
@Composable
fun BrutalBox(
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    shadow: Dp = BlockShadow,
    border: Color = LocalAppColors.current.ink,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shadowColor = LocalAppColors.current.shadow
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) shadow else 0.dp, label = "sink")
    Box(
        modifier
            .padding(end = shadow, bottom = shadow)
            .drawBehind {
                val outline = shape.createOutline(size, layoutDirection, this)
                val d = shadow.toPx()
                translate(d, d) { drawOutline(outline, shadowColor) }
            },
        // Khối bên trong nhận đúng kích thước của khung (fillMaxWidth, weight… đặt ở [modifier]).
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                .offset(sink, sink)
                .clip(shape)
                .background(color)
                .border(BlockBorder, border, shape)
                .then(if (onClick != null) Modifier.clickable(interaction, indication = null, role = Role.Button, onClick = onClick) else Modifier),
            content = content,
        )
    }
}

/** Thẻ khối: nền trắng (hoặc tô nhạt màu chủ đạo khi [strong]), viền & bóng mực. */
@Composable
fun BlockCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    strong: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalAppColors.current
    BrutalBox(
        color = if (strong) colors.cardStrong else colors.card,
        modifier = modifier,
        shape = shape,
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(content = content)
        }
    }
}

/** Màu chữ trên khối màu chủ đạo ([HeroCard]). */
@Composable
fun onAccentBlock(): Color = LocalAppColors.current.onAccent

