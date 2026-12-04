package com.funmanager.domain

import com.funmanager.data.Transaction
import com.funmanager.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class BankNotificationTest {

    @Test
    fun parsesOutgoingTransfer() {
        val result = parseVietinBank(
            "Biến động số dư",
            "Thời gian: 26/11/2026 13:45\nTài khoản: 1000xxxx789\nGiao dịch: -500,000VND\nSố dư hiện tại: 1,234,000VND\nNội dung: Tien nha thang 11",
        )
        assertEquals(BankTransaction(500_000, TransactionType.EXPENSE, "Tien nha thang 11", LocalDate.of(2026, 11, 26)), result)
    }

    @Test
    fun parsesRealIpayPushFormat() {
        val result = parseVietinBank(
            "Tin biến động số dư",
            "VietinBank:30/11/2026 00:14\nTK:100000001234\nGD:-10,000 VND\nSDC:232,337 VND\nND:CT DI:123456789 NGUYEN VAN A Chuyen tien; tai iPay",
        )
        assertEquals(
            BankTransaction(10_000, TransactionType.EXPENSE, "CT DI:123456789 NGUYEN VAN A Chuyen tien; tai iPay", LocalDate.of(2026, 11, 30)),
            result,
        )
    }

    @Test
    fun parsesIncomingWithDotGroupingAndShortContentLabel() {
        val result = parseVietinBank("VietinBank", "TK 1000xxxx789 +15.000.000 đ luc 25/11/2026. ND: LUONG T11")
        assertEquals(BankTransaction(15_000_000, TransactionType.INCOME, "LUONG T11", LocalDate.of(2026, 11, 25)), result)
    }

    @Test
    fun balanceWithoutSignIsNotTheAmount() {
        val result = parseVietinBank("Biến động số dư", "Số dư: 2,000,000VND\nGiao dịch: -45,000VND")
        assertEquals(45_000L, result?.amount)
    }

    @Test
    fun missingContentAndDate() {
        assertEquals(BankTransaction(20_000, TransactionType.EXPENSE, "", null), parseVietinBank("", "GD: -20.000₫"))
    }

    @Test
    fun ignoresNotificationsWithoutSignedAmount() {
        assertNull(parseVietinBank("Ưu đãi", "Giảm 50% phí chuyển tiền trong tháng 12"))
        assertNull(parseVietinBank("OTP", "Ma OTP cua quy khach la 123456"))
        assertNull(parseVietinBank("Số dư", "Số dư hiện tại: 1,000,000VND"))
        // Mẫu OTP chuyển khoản thật của VietinBank: có "So tien" nhưng không có dấu +/−.
        assertNull(
            parseVietinBank(
                "VietinBank",
                "QK nhap ma OTP: 123456 ung voi ma GD: ABC123XYZ0 de thuc hien CK nhanh 24/7, So tien: 1,085,000 VND tai VietinBank iPay",
            ),
        )
    }

    @Test
    fun suggestsCategoryFromLatestMatchingNote() {
        val history = listOf(
            Transaction(id = 3, amount = 1, type = TransactionType.EXPENSE, categoryId = 7, date = LocalDate.of(2026, 11, 20), note = "tien nha thang 11"),
            Transaction(id = 2, amount = 1, type = TransactionType.EXPENSE, categoryId = 5, date = LocalDate.of(2026, 10, 20), note = "Tien nha thang 11"),
            Transaction(id = 1, amount = 1, type = TransactionType.INCOME, categoryId = 9, date = LocalDate.of(2026, 11, 21), note = "Tien nha thang 11"),
        )
        assertEquals(7L, suggestCategory(" Tien nha thang 11 ", TransactionType.EXPENSE, history))
        assertEquals(9L, suggestCategory("Tien nha thang 11", TransactionType.INCOME, history))
        assertNull(suggestCategory("Khac", TransactionType.EXPENSE, history))
        assertNull(suggestCategory("", TransactionType.EXPENSE, history))
    }

    @Test
    fun suggestsCategoryIgnoringReferenceNumbers() {
        val history = listOf(
            Transaction(id = 1, amount = 1, type = TransactionType.EXPENSE, categoryId = 4, date = LocalDate.of(2026, 11, 20), note = "CT DEN:0123456789 GRAB thanh toan 25/11/2026"),
        )
        assertEquals(4L, suggestCategory("CT DEN:9876543210 Grab thanh toan 04/12/2026", TransactionType.EXPENSE, history))
        // Số ngắn (tháng, số phòng) vẫn là một phần của nội dung.
        assertNull(suggestCategory("CT DEN:9876543210 Grab thanh toan 12", TransactionType.EXPENSE, history))
        // Chỉ còn mã số thì không đủ để đoán.
        assertNull(suggestCategory("0123456789", TransactionType.EXPENSE, history))
    }

    @Test
    fun remembersSeenNotificationsNewestFirstWithLimit() {
        assertEquals(listOf("b", "a"), rememberSeen(listOf("a"), "b"))
        assertNull(rememberSeen(listOf("a", "b"), "b"))
        assertEquals(listOf("d", "c", "b"), rememberSeen(listOf("c", "b", "a"), "d", max = 3))
    }
}
