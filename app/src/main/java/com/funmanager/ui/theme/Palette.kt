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
    /** Mực: viền thẻ, chữ chính. */
    val ink: Long,
    /** Bóng lệch của thẻ (chế độ tối dùng đen để tạo chiều sâu thay vì viền sáng loá). */
    val shadow: Long,
    /** Viền khối màu chủ đạo và nền viên nhỏ đặt trên khối (khối luôn sáng nên giữ nguyên ở hai chế độ). */
    val accentEdge: Long,
    val accentInset: Long,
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
        shadow = INK,
        accentEdge = INK,
        accentInset = 0xFFFFFFFF,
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
        shadow = 0xFF000000,
        accentEdge = INK,
        accentInset = 0xFFFFFFFF,
        // Chế độ tối: nút đặc màu khối, chữ mực.
        primary = accent.color,
        onPrimary = INK,
        secondaryContainer = accent.color,
        onSecondaryContainer = INK,
        onSurface = CREAM,
        onSurfaceVariant = 0xFFBDB5A6,
        // Nền than ấm hơi sáng để bóng đen còn thấy được; thẻ cần chú ý chỉ sáng hơn, không pha màu khối
        // (pha vàng vào nền tối ra màu ô liu đục).
        backdrop = 0xFF1F1E24,
        card = 0xFF2C2B32,
        cardStrong = 0xFF3A3941,
        dialog = 0xFF302F37,
        track = 0xFF45444D,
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
