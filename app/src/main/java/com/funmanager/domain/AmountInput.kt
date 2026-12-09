package com.funmanager.domain

/** Nội dung ô nhập tiền sau khi định dạng, kèm vị trí con trỏ. */
data class AmountEdit(val text: String, val cursor: Int)

/**
 * Định dạng lại ô nhập tiền vừa bị sửa (`previous` → `text`, con trỏ ở `cursor`) thành dạng `1.250.000`,
 * giữ con trỏ đứng sau đúng chữ số nó đứng sau trước khi định dạng. Xoá lùi trúng dấu chấm thì xoá luôn
 * chữ số đứng trước dấu chấm đó (nếu không, dấu chấm sẽ được chèn lại và phím xoá như không có tác dụng).
 */
fun reformatAmountInput(previous: String, text: String, cursor: Int, maxDigits: Int = 13): AmountEdit {
    var raw = text
    var pos = cursor.coerceIn(0, text.length)
    val removedOnlySeparator = raw.length == previous.length - 1 &&
        raw.filter(Char::isDigit) == previous.filter(Char::isDigit)
    if (removedOnlySeparator) {
        val digitBefore = raw.substring(0, pos).indexOfLast(Char::isDigit)
        if (digitBefore >= 0) {
            raw = raw.removeRange(digitBefore, digitBefore + 1)
            pos = digitBefore
        }
    }

    val allDigits = raw.filter(Char::isDigit)
    val leadingZeros = allDigits.length - allDigits.trimStart('0').length
    val digits = allDigits.drop(leadingZeros).take(maxDigits)
    if (digits.isEmpty()) return AmountEdit("", 0)
    val digitsBeforeCursor = (raw.substring(0, pos).count(Char::isDigit) - leadingZeros).coerceIn(0, digits.length)

    val formatted = groupDigits(digits)
    var seen = 0
    var newCursor = 0
    while (seen < digitsBeforeCursor) {
        if (formatted[newCursor].isDigit()) seen++
        newCursor++
    }
    return AmountEdit(formatted, newCursor)
}
