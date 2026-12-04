package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.TestData
import com.aegisplus.aturduit.TestData.txn
import com.aegisplus.aturduit.data.BudgetGroup
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetCalculatorTest {
    private val month = YearMonth.of(2026, 12)
    private fun day(d: Int): LocalDate = month.atDay(d)

    @Test
    fun `pemasukan dibagi 50-30-20 secara bawaan`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 8_000_000, day(1))),
            Allocation(),
        )

        assertEquals(8_000_000, summary.income)
        assertEquals(4_000_000, summary.group(BudgetGroup.NEEDS).allocated)
        assertEquals(2_400_000, summary.group(BudgetGroup.WANTS).allocated)
        assertEquals(1_600_000, summary.group(BudgetGroup.SAVINGS).allocated)
        assertEquals(8_000_000, summary.remaining)
    }

    @Test
    fun `pengeluaran dijumlahkan ke kelompok kategorinya`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(
                txn(TestData.salary, 10_000_000, day(1)),
                txn(TestData.food, 1_200_000, day(2)),
                txn(TestData.rent, 2_000_000, day(3)),
                txn(TestData.shopping, 700_000, day(4)),
                txn(TestData.emergency, 1_000_000, day(5)),
            ),
            Allocation(),
        )

        assertEquals(3_200_000, summary.group(BudgetGroup.NEEDS).used)
        assertEquals(700_000, summary.group(BudgetGroup.WANTS).used)
        assertEquals(1_000_000, summary.group(BudgetGroup.SAVINGS).used)
        assertEquals(3_900_000, summary.spending)
        assertEquals(1_000_000, summary.saved)
        assertEquals(4_900_000, summary.totalOut)
        assertEquals(5_100_000, summary.remaining)
    }

    @Test
    fun `persentase kustom mengubah jatah`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 5_000_000, day(1))),
            Allocation(needs = 60, wants = 15, savings = 25),
        )

        assertEquals(3_000_000, summary.group(BudgetGroup.NEEDS).allocated)
        assertEquals(750_000, summary.group(BudgetGroup.WANTS).allocated)
        assertEquals(1_250_000, summary.group(BudgetGroup.SAVINGS).allocated)
    }

    @Test
    fun `transaksi di luar bulan diabaikan`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(
                txn(TestData.salary, 5_000_000, day(1)),
                txn(TestData.salary, 9_000_000, month.minusMonths(1).atDay(28)),
                txn(TestData.food, 400_000, month.plusMonths(1).atDay(1)),
            ),
            Allocation(),
        )

        assertEquals(5_000_000, summary.income)
        assertEquals(0, summary.totalOut)
    }

    @Test
    fun `status aman, hampir habis, lalu melebihi`() {
        fun needsStatus(used: Long) = GroupBudget(BudgetGroup.NEEDS, 50, 1_000_000, used).status

        assertEquals(BudgetStatus.SAFE, needsStatus(0))
        assertEquals(BudgetStatus.SAFE, needsStatus(799_999))
        assertEquals(BudgetStatus.NEAR_LIMIT, needsStatus(800_000))
        assertEquals(BudgetStatus.NEAR_LIMIT, needsStatus(1_000_000))
        assertEquals(BudgetStatus.EXCEEDED, needsStatus(1_000_001))
    }

    @Test
    fun `tabungan memakai jatah sebagai target`() {
        fun savingsStatus(used: Long) = GroupBudget(BudgetGroup.SAVINGS, 20, 1_000_000, used).status

        assertEquals(BudgetStatus.TARGET_PENDING, savingsStatus(999_999))
        assertEquals(BudgetStatus.TARGET_REACHED, savingsStatus(1_000_000))
        assertEquals(BudgetStatus.TARGET_REACHED, savingsStatus(2_500_000))
    }

    @Test
    fun `tanpa pemasukan jatah tidak bisa dihitung`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.food, 50_000, day(2))),
            Allocation(),
        )

        assertEquals(BudgetStatus.NO_INCOME, summary.group(BudgetGroup.NEEDS).status)
        assertEquals(0f, summary.group(BudgetGroup.NEEDS).ratio)
        assertEquals(-50_000, summary.remaining)
        assertFalse(summary.isEmpty)
    }

    @Test
    fun `bulan tanpa transaksi kosong`() {
        val summary = BudgetCalculator.summarize(month, emptyList(), Allocation())

        assertTrue(summary.isEmpty)
        assertEquals(3, summary.groups.size)
    }

    @Test
    fun `alokasi sah hanya jika berjumlah 100`() {
        assertTrue(Allocation().isValid)
        assertTrue(Allocation(100, 0, 0).isValid)
        assertFalse(Allocation(50, 30, 30).isValid)
        assertFalse(Allocation(120, -20, 0).isValid)
        assertEquals(Allocation(50, 40, 20), Allocation().with(BudgetGroup.WANTS, 40))
    }
}
