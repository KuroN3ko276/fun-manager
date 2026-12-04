package com.funmanager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Màu riêng của app ngoài ColorScheme của Material (nền, thẻ, mực, khối màu, thu/chi). */
@Immutable
data class AppColors(
    val dark: Boolean,
    val backdrop: Color,
    val card: Color,
    val cardStrong: Color,
    /** Viền thẻ; bóng lệch dùng [shadow]. */
    val ink: Color,
    val shadow: Color,
    val accentEdge: Color,
    val accentInset: Color,
    /** Khối màu chủ đạo (thẻ nổi bật, chip đang chọn) và chữ trên nó. */
    val accent: Color,
    val onAccent: Color,
    val track: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
)

val LocalAppColors = staticCompositionLocalOf { appColors(paletteFor(Accent.DEFAULT, dark = false), dark = false) }

private fun appColors(p: Palette, dark: Boolean) = AppColors(
    dark = dark,
    backdrop = Color(p.backdrop),
    card = Color(p.card),
    cardStrong = Color(p.cardStrong),
    ink = Color(p.ink),
    shadow = Color(p.shadow),
    accentEdge = Color(p.accentEdge),
    accentInset = Color(p.accentInset),
    accent = Color(p.accent),
    onAccent = Color(p.onAccent),
    track = Color(p.track),
    income = Color(p.income),
    expense = Color(p.expense),
    warning = Color(p.warning),
)

/** Màu tiền vào / tiền ra / cảnh báo theo theme hiện tại. */
val IncomeColor: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.income
val ExpenseColor: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.expense
val WarningColor: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.warning

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Chữ đậm, khít: số tiền và tiêu đề dùng nét Black/ExtraBold cho chất "poster". */
private val AppTypography = Typography().run {
    fun TextStyle.punchy(weight: FontWeight, spacing: Float) = copy(fontWeight = weight, letterSpacing = spacing.sp)
    copy(
        displayLarge = displayLarge.punchy(FontWeight.Black, -1.5f),
        displayMedium = displayMedium.punchy(FontWeight.Black, -1f),
        displaySmall = displaySmall.punchy(FontWeight.Black, -1f),
        headlineLarge = headlineLarge.punchy(FontWeight.Black, -1f),
        headlineMedium = headlineMedium.punchy(FontWeight.Black, -0.5f),
        headlineSmall = headlineSmall.punchy(FontWeight.ExtraBold, -0.5f),
        titleLarge = titleLarge.punchy(FontWeight.ExtraBold, -0.3f),
        titleMedium = titleMedium.punchy(FontWeight.Bold, 0f),
        titleSmall = titleSmall.punchy(FontWeight.Bold, 0f),
        labelLarge = labelLarge.punchy(FontWeight.Bold, 0.1f),
    )
}

private fun colorScheme(p: Palette, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = Color(p.primary),
        onPrimary = Color(p.onPrimary),
        primaryContainer = Color(p.accent),
        onPrimaryContainer = Color(p.onAccent),
        secondary = Color(p.ink),
        onSecondary = Color(p.backdrop),
        secondaryContainer = Color(p.secondaryContainer),
        onSecondaryContainer = Color(p.onSecondaryContainer),
        tertiary = Color(p.ink),
        // Nền & surface trong suốt để thấy nền app (AppBackground) phía sau Scaffold, TopAppBar.
        background = Color.Transparent,
        surface = Color.Transparent,
        onBackground = Color(p.onSurface),
        onSurface = Color(p.onSurface),
        onSurfaceVariant = Color(p.onSurfaceVariant),
        surfaceVariant = Color(p.track),
        surfaceContainerHighest = Color(p.card),
        surfaceContainerHigh = Color(p.dialog),
        surfaceContainer = Color(p.dialog),
        surfaceContainerLow = Color(p.dialog),
        surfaceContainerLowest = Color(p.dialog),
        // Viền ô nhập, nút viền: màu mực cho nét đậm.
        outline = Color(p.ink),
        outlineVariant = Color(p.track),
        error = Color(p.expense),
    )
}

@Composable
fun FunManagerTheme(accent: Accent = Accent.DEFAULT, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = remember(accent, dark) { paletteFor(accent, dark) }
    val scheme = remember(palette, dark) { colorScheme(palette, dark) }
    val colors = remember(palette, dark) { appColors(palette, dark) }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, shapes = AppShapes, typography = AppTypography, content = content)
    }
}
