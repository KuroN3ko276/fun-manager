package com.funmanager.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountInputTest {
    /** `|` đánh dấu con trỏ. */
    private fun edit(previous: String, typed: String): String {
        val cursor = typed.indexOf('|')
        val result = reformatAmountInput(previous, typed.replace("|", ""), cursor)
        return result.text.substring(0, result.cursor) + "|" + result.text.substring(result.cursor)
    }

    @Test
    fun typingAtEndKeepsCursorAtEnd() {
        assertEquals("1.250|", edit("125", "1250|"))
        assertEquals("12.500|", edit("1.250", "1.2500|"))
    }

    @Test
    fun typingInMiddleKeepsCursorAfterTypedDigit() {
        assertEquals("19|.250", edit("1.250", "19|.250"))
        assertEquals("12.9|50", edit("1.250", "1.29|50"))
    }

    @Test
    fun deletingInMiddleKeepsCursorInPlace() {
        assertEquals("1|50", edit("1.250", "1.|50"))
        assertEquals("125.0|00", edit("1.250.000", "1.250.|00"))
    }

    @Test
    fun deletingBeforeFirstDigitKeepsCursorAtStart() {
        assertEquals("|250", edit("1.250", "|.250"))
    }

    @Test
    fun backspaceOnSeparatorDeletesDigitBeforeIt() {
        assertEquals("|250", edit("1.250", "1|250"))
        assertEquals("125|.000", edit("1.250.000", "1.250|000"))
    }

    @Test
    fun leadingZerosAreDroppedAndCursorStaysOnSameDigit() {
        assertEquals("|250", edit("1.250", "0|250"))
        assertEquals("5|", edit("", "05|"))
    }

    @Test
    fun clearingGivesEmptyText() {
        assertEquals("|", edit("1", "|"))
    }

    @Test
    fun cursorOutsideTextIsClamped() {
        val result = reformatAmountInput("", "1250", cursor = 99)
        assertEquals(AmountEdit("1.250", 5), result)
    }

    @Test
    fun digitsBeyondLimitAreCut() {
        val result = reformatAmountInput("", "12345", cursor = 5, maxDigits = 3)
        assertEquals(AmountEdit("123", 3), result)
    }
}
