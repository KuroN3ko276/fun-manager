package com.funmanager.domain

import com.funmanager.data.GoalWithSaved
import com.funmanager.data.SavingsGoal
import com.funmanager.data.Wallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SavingsTest {
    private val today = LocalDate.of(2026, 11, 25)

    @Test
    fun progressRatioAndRemaining() {
        val p = GoalProgress(saved = 3_000_000, target = 10_000_000)
        assertEquals(0.3f, p.ratio, 0.0001f)
        assertEquals(7_000_000L, p.remaining)
        assertFalse(p.reached)
        assertTrue(GoalProgress(saved = 12_000_000, target = 10_000_000).reached)
        assertEquals(1f, GoalProgress(saved = 12_000_000, target = 10_000_000).ratio, 0f)
        assertEquals(0L, GoalProgress(saved = 12_000_000, target = 10_000_000).remaining)
    }

    @Test
    fun monthlyNeededCountsCurrentMonthAndRoundsUp() {
        val p = GoalProgress(saved = 0, target = 10_000_000)
        // Tháng 11, 12, 1 → 3 tháng.
        assertEquals(3_333_334L, monthlyNeeded(p, today, LocalDate.of(2027, 1, 31)))
        // Hạn ngay trong tháng này.
        assertEquals(10_000_000L, monthlyNeeded(p, today, LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun monthlyNeededEdgeCases() {
        val p = GoalProgress(saved = 4_000_000, target = 10_000_000)
        assertNull(monthlyNeeded(p, today, null))
        assertNull(monthlyNeeded(GoalProgress(10_000_000, 10_000_000), today, LocalDate.of(2027, 1, 1)))
        // Quá hạn → cần toàn bộ phần còn thiếu.
        assertEquals(6_000_000L, monthlyNeeded(p, today, LocalDate.of(2026, 6, 1)))
    }

    @Test
    fun withdrawLimits() {
        assertTrue(canWithdraw(500_000, 1_000_000))
        assertTrue(canWithdraw(1_000_000, 1_000_000))
        assertFalse(canWithdraw(1_000_001, 1_000_000))
        assertFalse(canWithdraw(0, 1_000_000))
    }

    private fun goal(id: Long, saved: Long, walletId: Long? = null) =
        GoalWithSaved(SavingsGoal(id, "Mục tiêu $id", 10_000_000, "savings", 0, walletId = walletId), saved)

    @Test
    fun linkedGoalShowsWalletBalanceInsteadOfDeposits() {
        val goals = listOf(goal(1, saved = 2_000_000), goal(2, saved = 500_000, walletId = 7))
        val result = applyLinkedWallets(goals, mapOf(7L to 25_000_000L))
        assertEquals(listOf(2_000_000L, 25_000_000L), result.map { it.saved })
    }

    @Test
    fun linkToMissingWalletFallsBackToDeposits() {
        val result = applyLinkedWallets(listOf(goal(1, saved = 500_000, walletId = 9)), emptyMap())
        assertEquals(500_000L, result.single().saved)
    }

    @Test
    fun walletAlreadyLinkedToAnotherGoalIsNotOffered() {
        val wallets = listOf(Wallet(1, "Tiền mặt", "cash", 0), Wallet(2, "MBbank", "bank", 0), Wallet(3, "VCB", "bank", 0))
        val goals = listOf(goal(10, 0, walletId = 2), goal(11, 0, walletId = 3))
        // Mục tiêu 11 vẫn thấy ví của chính nó, không thấy ví của mục tiêu 10.
        assertEquals(listOf(1L, 3L), linkableWallets(wallets, goals.map { it.goal }, editingGoalId = 11).map { it.id })
        assertEquals(listOf(1L), linkableWallets(wallets, goals.map { it.goal }, editingGoalId = null).map { it.id })
    }
}
