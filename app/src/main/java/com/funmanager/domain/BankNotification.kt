package com.funmanager.domain

import com.funmanager.data.Transaction
import com.funmanager.data.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/** Giao dịch tách được từ thông báo biến động số dư của app ngân hàng. */
data class BankTransaction(
    val amount: Long,
    val type: TransactionType,
    /** Nội dung chuyển khoản (có thể rỗng). */
    val content: String,
    /** Ngày ghi trong thông báo; null nếu thông báo không ghi. */
    val date: LocalDate?,
)

/** Package các app ngân hàng được đọc thông báo. Mọi app khác bị bỏ qua. */
val BANK_PACKAGES: Set<String> = setOf("com.vietinbank.ipay")

// Số tiền có dấu: "-500,000VND", "+ 1.250.000 đ", "-20.000₫".
private val AMOUNT = Regex("""([+-])\s*(\d{1,3}(?:[.,]\d{3})+|\d+)\s*(?:VND|VNĐ|đ|₫)""", RegexOption.IGNORE_CASE)
private val CONTENT = Regex("""(?<!\p{L})(?:Nội dung|Noi dung|ND)\s*[:：]\s*(.+)""", RegexOption.IGNORE_CASE)
private val DATE = Regex("""(\d{1,2}/\d{1,2}/\d{4})""")
private val DATE_FORMAT = DateTimeFormatter.ofPattern("d/M/yyyy")

/**
 * Đọc thông báo biến động số dư của VietinBank iPay. Trả về null nếu thông báo không có
 * số tiền kèm dấu +/− (quảng cáo, OTP…).
 */
fun parseVietinBank(title: String, text: String): BankTransaction? {
    val all = "$title\n$text"
    val amount = AMOUNT.find(all) ?: return null
    val value = amount.groupValues[2].filter { it.isDigit() }.toLongOrNull()?.takeIf { it > 0 } ?: return null
    return BankTransaction(
        amount = value,
        type = if (amount.groupValues[1] == "-") TransactionType.EXPENSE else TransactionType.INCOME,
        content = CONTENT.find(all)?.groupValues?.get(1)?.trim().orEmpty(),
        date = DATE.find(all)?.let { parseDate(it.groupValues[1]) },
    )
}

private fun parseDate(text: String): LocalDate? = try {
    LocalDate.parse(text, DATE_FORMAT)
} catch (_: DateTimeParseException) {
    null
}

/**
 * Danh mục gợi ý cho khoản ngân hàng: danh mục của giao dịch gần nhất cùng loại có ghi chú
 * trùng nội dung (không phân biệt hoa thường, bỏ qua mã tham chiếu/số tài khoản/ngày, tức các
 * cụm có từ [REFERENCE_DIGITS] chữ số trở lên). [history] cần xếp mới nhất trước.
 */
fun suggestCategory(content: String, type: TransactionType, history: List<Transaction>): Long? {
    val key = normalizeBankContent(content)
    if (key.isEmpty()) return null
    return history.firstOrNull { it.type == type && normalizeBankContent(it.note) == key }?.categoryId
}

private const val REFERENCE_DIGITS = 4

private fun normalizeBankContent(text: String): String =
    text.lowercase()
        .split(Regex("""[\s:]+"""))
        .filter { token -> token.isNotEmpty() && token.count(Char::isDigit) < REFERENCE_DIGITS }
        .joinToString(" ")

/**
 * Thêm [id] vào danh sách thông báo ngân hàng đã xử lý (mới nhất trước, tối đa [max] mục).
 * Trả về null nếu [id] đã có, tức thông báo này đã được ghi rồi.
 */
fun rememberSeen(seen: List<String>, id: String, max: Int = SEEN_LIMIT): List<String>? =
    if (id in seen) null else (listOf(id) + seen).take(max)

const val SEEN_LIMIT = 100
