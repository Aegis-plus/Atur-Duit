package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.TestData
import com.aegisplus.aturduit.TestData.amount
import com.aegisplus.aturduit.TestData.percent
import com.aegisplus.aturduit.TestData.txn
import com.aegisplus.aturduit.data.BudgetGroup
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun `sisa bulan lalu masuk ke sisa uang, bukan ke jatah`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 8_000_000, day(1)), txn(TestData.food, 500_000, day(2))),
            Allocation(),
            carryOver = 1_500_000,
        )

        assertEquals(7_500_000, summary.monthNet)
        assertEquals(9_000_000, summary.remaining)
        assertEquals(4_000_000, summary.group(BudgetGroup.NEEDS).allocated)
    }

    @Test
    fun `kekurangan bulan lalu ikut mengurangi sisa uang`() {
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 2_000_000, day(1))),
            Allocation(),
            carryOver = -2_500_000,
        )

        assertEquals(2_000_000, summary.monthNet)
        assertEquals(-500_000, summary.remaining)
    }

    @Test
    fun `bulan tanpa transaksi tetap membawa sisa bulan lalu`() {
        val summary = BudgetCalculator.summarize(month, emptyList(), Allocation(), carryOver = 750_000)

        assertTrue(summary.isEmpty)
        assertEquals(750_000, summary.remaining)
    }

    @Test
    fun `anggaran kategori dari persen jatah kelompok atau nominal`() {
        val categories = listOf(
            TestData.food.percent(40),
            TestData.rent.amount(1_500_000),
            TestData.transport,
            TestData.shopping.percent(50),
        )
        val summary = BudgetCalculator.summarize(
            month,
            listOf(
                txn(TestData.salary, 10_000_000, day(1)),
                txn(categories[0], 1_200_000, day(2)),
                txn(TestData.transport, 300_000, day(3)),
            ),
            Allocation(),
            categories,
        )

        val needs = summary.group(BudgetGroup.NEEDS)
        assertEquals(listOf("Makan & Minum", "Tempat Tinggal"), needs.categories.map { it.category.name })
        // 40% dari jatah Kebutuhan Rp5.000.000.
        assertEquals(2_000_000, needs.categories[0].allocated)
        assertEquals(1_200_000, needs.categories[0].used)
        assertEquals(800_000, needs.categories[0].remaining)
        // Nominal tidak bergantung pada pemasukan; belum dipakai tetapi tetap muncul.
        assertEquals(1_500_000, needs.categories[1].allocated)
        assertEquals(0, needs.categories[1].used)
        assertEquals(3_500_000, needs.assigned)
        assertEquals(1_500_000, needs.unassigned)
        assertEquals(300_000, needs.unlimitedUsed)

        assertEquals(1_500_000, summary.group(BudgetGroup.WANTS).categories.single().allocated)
        assertEquals(2_000_000, summary.categoryBudget(TestData.food.id)!!.allocated)
        assertNull(summary.categoryBudget(TestData.transport.id))
    }

    @Test
    fun `persen kategori ikut berubah saat persen kelompok diubah`() {
        val categories = listOf(TestData.food.percent(40))
        val income = listOf(txn(TestData.salary, 10_000_000, day(1)))

        val at50 = BudgetCalculator.summarize(month, income, Allocation(), categories)
        val at60 = BudgetCalculator.summarize(month, income, Allocation(60, 20, 20), categories)

        assertEquals(2_000_000, at50.categoryBudget(TestData.food.id)!!.allocated)
        assertEquals(2_400_000, at60.categoryBudget(TestData.food.id)!!.allocated)
    }

    @Test
    fun `rincian bisa melebihi jatah kelompok`() {
        val categories = listOf(TestData.rent.amount(4_000_000), TestData.food.percent(50))
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 6_000_000, day(1))),
            Allocation(),
            categories,
        )

        val needs = summary.group(BudgetGroup.NEEDS)
        assertEquals(5_500_000, needs.assigned)
        assertEquals(-2_500_000, needs.unassigned)
    }

    @Test
    fun `status anggaran kategori`() {
        val food = TestData.food.percent(50)
        fun status(used: Long, income: Long = 4_000_000) = BudgetCalculator.summarize(
            month,
            listOfNotNull(
                if (income > 0) txn(TestData.salary, income, day(1)) else null,
                if (used > 0) txn(food, used, day(2)) else null,
            ),
            Allocation(),
            listOf(food),
        ).categoryBudget(food.id)!!.status

        // Jatah Makan & Minum = 50% × Rp2.000.000 = Rp1.000.000.
        assertEquals(BudgetStatus.SAFE, status(799_999))
        assertEquals(BudgetStatus.NEAR_LIMIT, status(800_000))
        assertEquals(BudgetStatus.EXCEEDED, status(1_000_001))
        // Persen tanpa pemasukan belum bisa dihitung; nominal tetap bisa.
        assertEquals(BudgetStatus.NO_INCOME, status(100_000, income = 0))
        val rent = TestData.rent.amount(1_000_000)
        val nominal = BudgetCalculator.summarize(
            month, listOf(txn(rent, 1_200_000, day(2))), Allocation(), listOf(rent),
        ).categoryBudget(rent.id)!!
        assertEquals(BudgetStatus.EXCEEDED, nominal.status)
    }

    @Test
    fun `kategori tabungan memakai anggaran sebagai target dan pemasukan tidak beranggaran`() {
        val emergency = TestData.emergency.amount(500_000)
        val salary = TestData.salary.amount(1_000_000)
        val summary = BudgetCalculator.summarize(
            month,
            listOf(txn(TestData.salary, 5_000_000, day(1)), txn(emergency, 500_000, day(2))),
            Allocation(),
            listOf(emergency, salary),
        )

        assertEquals(BudgetStatus.TARGET_REACHED, summary.categoryBudget(emergency.id)!!.status)
        assertNull(summary.categoryBudget(salary.id))
    }
}
