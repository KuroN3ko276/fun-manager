package com.funmanager.ui.theme

import kotlin.math.pow

/**
 * Màu khối người dùng chọn (phong cách neo-brutalism). [color] là màu ARGB của khối:
 * thẻ nổi bật, nút ＋, chip đang chọn. Chữ trên khối luôn là mực đen.
 */
enum class Accent(val label: String, val color: Long) {
    YELLOW("Vàng", 0xFFFFD23F),
    LIME("Chanh", 0xFFB8F35A),
    PINK("Hồng", 0xFFFF8FB1),
    SKY("Trời", 0xFF7CC6FE),
    ORANGE("Cam", 0xFFFF9F43),
    VIOLET("Tím", 0xFFB79CFF),
    ;

    companion object {
        val DEFAULT = YELLOW
        fun fromName(name: String?): Accent = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/** Bộ màu (ARGB) cho một chế độ sáng/tối. */
data class Palette(
    /** Khối màu chủ đạo và chữ trên nó. */
    val accent: Long,
    val onAccent: Long,
    /** Mực: viền và bóng lệch của thẻ, chữ chính. */
    val ink: Long,
    val primary: Long,
    val onPrimary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
    /** Nền trơn của app. */
    val backdrop: Long,
    /** Nền thẻ thường và thẻ cần chú ý (ngả theo màu khối). */
    val card: Long,
    val cardStrong: Long,
    /** Nền hộp thoại / menu. */
    val dialog: Long,
    val track: Long,
    val income: Long,
    val expense: Long,
    val warning: Long,
)

private const val INK = 0xFF111111
private const val CREAM = 0xFFF3EBDD

fun paletteFor(accent: Accent, dark: Boolean): Palette = if (!dark) {
    Palette(
        accent = accent.color,
        onAccent = INK,
        ink = INK,
        // Nút đặc màu mực, chữ màu khối.
        primary = INK,
        onPrimary = accent.color,
        secondaryContainer = accent.color,
        onSecondaryContainer = INK,
        onSurface = INK,
        onSurfaceVariant = 0xFF5A5245,
        backdrop = 0xFFFFF4DE,
        card = 0xFFFFFFFF,
        cardStrong = composite(0x40000000L or (accent.color and 0xFFFFFF), 0xFFFFFFFF),
        dialog = 0xFFFFFBF2,
        track = 0xFFE9DFCC,
        income = 0xFF12733A,
        expense = 0xFFC62828,
        warning = 0xFFA35200,
    )
} else {
    Palette(
        accent = accent.color,
        onAccent = INK,
        ink = CREAM,
        // Chế độ tối: nút đặc màu khối, chữ mực.
        primary = accent.color,
        onPrimary = INK,
        secondaryContainer = accent.color,
        onSecondaryContainer = INK,
        onSurface = CREAM,
        onSurfaceVariant = 0xFFBDB5A6,
        backdrop = 0xFF141414,
        card = 0xFF222222,
        cardStrong = composite(0x2E000000L or (accent.color and 0xFFFFFF), 0xFF222222),
        dialog = 0xFF262626,
        track = 0xFF3A3A3A,
        income = 0xFF8FE3A0,
        expense = 0xFFFF8A8A,
        warning = 0xFFFFC46B,
    )
}

/** Độ sáng tương đối theo WCAG (bỏ qua alpha). */
fun relativeLuminance(argb: Long): Double {
    fun lin(c: Long): Double {
        val v = c / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * lin((argb shr 16) and 0xFF) + 0.7152 * lin((argb shr 8) and 0xFF) + 0.0722 * lin(argb and 0xFF)
}

fun contrastRatio(a: Long, b: Long): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** Trộn màu [top] có alpha lên nền đục [bottom]. */
fun composite(top: Long, bottom: Long): Long {
    val a = ((top shr 24) and 0xFF) / 255.0
    fun mix(shift: Int): Long {
        val t = (top shr shift) and 0xFF
        val b = (bottom shr shift) and 0xFF
        return (t * a + b * (1 - a)).toLong().coerceIn(0, 255)
    }
    return (0xFFL shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
}
