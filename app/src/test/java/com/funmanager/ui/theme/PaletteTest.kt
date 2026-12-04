package com.funmanager.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    @Test
    fun accentFromNameFallsBackToDefault() {
        assertEquals(Accent.SKY, Accent.fromName("SKY"))
        assertEquals(Accent.DEFAULT, Accent.fromName("không có"))
        assertEquals(Accent.DEFAULT, Accent.fromName(null))
        // Tên màu của bộ giao diện cũ (trước neo-brutalism) chuyển về mặc định.
        assertEquals(Accent.DEFAULT, Accent.fromName("EMERALD"))
    }

    /** Chữ trên nền app và trên thẻ phải đạt WCAG AA 4.5:1; số tiền thu/chi/cảnh báo ít nhất 3:1. */
    @Test
    fun textIsReadableOnBackdropAndCards() {
        val failures = mutableListOf<String>()
        for (accent in Accent.entries) for (dark in listOf(false, true)) {
            val p = paletteFor(accent, dark)
            listOf("backdrop" to p.backdrop, "card" to p.card, "cardStrong" to p.cardStrong, "dialog" to p.dialog).forEach { (where, bg) ->
                check(failures, "$accent dark=$dark onSurface/$where", p.onSurface, bg, 4.5)
                check(failures, "$accent dark=$dark onSurfaceVariant/$where", p.onSurfaceVariant, bg, 4.5)
                check(failures, "$accent dark=$dark income/$where", p.income, bg, 3.0)
                check(failures, "$accent dark=$dark expense/$where", p.expense, bg, 3.0)
                check(failures, "$accent dark=$dark warning/$where", p.warning, bg, 3.0)
            }
        }
        assertTrue(failures.joinToString("; "), failures.isEmpty())
    }

    /** Khối màu, nút và chip đang chọn đọc được; viền/bóng mực nổi rõ trên nền (3:1 cho thành phần không phải chữ). */
    @Test
    fun blocksAndButtonsAreReadable() {
        val failures = mutableListOf<String>()
        for (accent in Accent.entries) for (dark in listOf(false, true)) {
            val p = paletteFor(accent, dark)
            check(failures, "$accent dark=$dark onAccent", p.onAccent, p.accent, 4.5)
            check(failures, "$accent dark=$dark onAccent/inset", p.onAccent, p.accentInset, 4.5)
            check(failures, "$accent dark=$dark accentEdge", p.accentEdge, p.accent, 3.0)
            check(failures, "$accent dark=$dark onPrimary", p.onPrimary, p.primary, 4.5)
            check(failures, "$accent dark=$dark onSecondaryContainer", p.onSecondaryContainer, p.secondaryContainer, 4.5)
            check(failures, "$accent dark=$dark ink/backdrop", p.ink, p.backdrop, 3.0)
            check(failures, "$accent dark=$dark ink/card", p.ink, p.card, 3.0)
            // Khối màu phải tách khỏi thứ bao quanh nó: viền mực ở chế độ sáng, nền tối ở chế độ tối.
            check(failures, "$accent dark=$dark accent/edge", p.accent, if (dark) p.backdrop else p.ink, 3.0)
        }
        assertTrue(failures.joinToString("; "), failures.isEmpty())
    }

    private fun check(failures: MutableList<String>, name: String, fg: Long, bg: Long, min: Double) {
        val ratio = contrastRatio(fg, bg)
        if (ratio < min) failures += "$name=%.2f".format(ratio)
    }
}
