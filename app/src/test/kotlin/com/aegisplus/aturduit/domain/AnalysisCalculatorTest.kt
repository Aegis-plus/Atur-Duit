package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.TestData
import com.aegisplus.aturduit.TestData.amount
import com.aegisplus.aturduit.TestData.percent
import com.aegisplus.aturduit.TestData.txn
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.TransactionWithCategory
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisCalculatorTest {
    private val month = YearMonth.of(2026, 12)
    private val previous = month.minusMonths(1)
    private fun day(d: Int): LocalDate = month.atDay(d)

    private fun analyze(
        transactions: List<TransactionWithCategory>,
        today: LocalDate = day(10),
        allocation: Allocation = Allocation(),
        categories: List<Category> = emptyList(),
        carryOver: Long = 0,
    ) = AnalysisCalculator.analyze(month, transactions, allocation, today, categories, carryOver)

    private fun Analysis.insight(kind: InsightKind): Insight? = insights.firstOrNull { it.kind == kind }

    @Test
    fun `kategori diurutkan dari yang terbesar dengan bagiannya`() {
        val analysis = analyze(
            listOf(
                txn(TestData.food, 300_000, day(1)),
                txn(TestData.food, 200_000, day(2)),
                txn(TestData.shopping, 1_000_000, day(3)),
                txn(TestData.emergency, 500_000, day(4)),
                txn(TestData.salary, 9_000_000, day(1)),
            ),
        )

        assertEquals(listOf("Belanja", "Dana Darurat", "Makan & Minum"), analysis.categories.map { it.category.name })
        assertEquals(listOf(1_000_000L, 500_000L, 500_000L), analysis.categories.map { it.amount })
        assertEquals(0.5f, analysis.categories[0].share, 0.0001f)
        assertEquals(2, analysis.categories[2].count)
    }

    @Test
    fun `tren memuat enam bulan berurutan termasuk yang kosong`() {
        val analysis = analyze(
            listOf(
                txn(TestData.salary, 7_000_000, day(1)),
                txn(TestData.food, 900_000, day(5)),
                txn(TestData.fun_, 250_000, day(6)),
                txn(TestData.invest, 400_000, day(7)),
                txn(TestData.salary, 6_500_000, month.minusMonths(3).atDay(1)),
                txn(TestData.rent, 2_000_000, month.minusMonths(3).atDay(2)),
                // Di luar jendela enam bulan.
                txn(TestData.rent, 2_000_000, month.minusMonths(6).atDay(2)),
            ),
        )

        assertEquals(6, analysis.trend.size)
        assertEquals(month.minusMonths(5), analysis.trend.first().month)
        assertEquals(month, analysis.trend.last().month)
        assertEquals(0, analysis.trend.first().totalOut)
        with(analysis.trend[2]) {
            assertEquals(6_500_000, income)
            assertEquals(2_000_000, needs)
        }
        with(analysis.trend.last()) {
            assertEquals(7_000_000, income)
            assertEquals(900_000, needs)
            assertEquals(250_000, wants)
            assertEquals(400_000, savings)
            assertEquals(1_550_000, totalOut)
        }
    }

    @Test
    fun `bulan tanpa data tidak menghasilkan insight`() {
        val analysis = analyze(emptyList())

        assertTrue(analysis.insights.isEmpty())
        assertTrue(analysis.categories.isEmpty())
        assertTrue(analysis.summary.isEmpty)
    }

    @Test
    fun `defisit dan kelompok yang melebihi jatah ditandai kritis`() {
        val analysis = analyze(
            listOf(
                txn(TestData.salary, 2_000_000, day(1)),
                txn(TestData.rent, 1_500_000, day(2)),
                txn(TestData.shopping, 900_000, day(3)),
            ),
        )

        val deficit = analysis.insight(InsightKind.DEFICIT)!!
        assertEquals(InsightTone.CRITICAL, deficit.tone)
        assertTrue(deficit.message, deficit.message.contains("Rp400.000"))

        val exceeded = analysis.insights.filter { it.kind == InsightKind.GROUP_EXCEEDED }
        assertEquals(listOf("Kebutuhan melebihi jatah", "Keinginan melebihi jatah"), exceeded.map { it.title })
        assertTrue(exceeded[0].message, exceeded[0].message.contains("lebih Rp500.000"))
    }

    @Test
    fun `jatah hampir habis memberi peringatan`() {
        val analysis = analyze(
            listOf(
                txn(TestData.salary, 4_000_000, day(1)),
                txn(TestData.rent, 1_700_000, day(2)),
            ),
        )

        val near = analysis.insight(InsightKind.GROUP_NEAR_LIMIT)!!
        assertEquals(InsightTone.WARNING, near.tone)
        assertEquals("Jatah Kebutuhan hampir habis", near.title)
        assertTrue(near.message, near.message.contains("85%") && near.message.contains("Rp300.000"))
    }

    @Test
    fun `pengeluaran dibandingkan dengan bulan lalu`() {
        fun vsLastMonth(now: Long): Insight = analyze(
            listOf(
                txn(TestData.food, 1_000_000, previous.atDay(10)),
                txn(TestData.food, now, day(5)),
            ),
        ).insight(InsightKind.VS_LAST_MONTH)!!

        with(vsLastMonth(1_250_000)) {
            assertEquals(InsightTone.WARNING, tone)
            assertEquals("Pengeluaran naik 25% dari November", title)
        }
        with(vsLastMonth(600_000)) {
            assertEquals(InsightTone.GOOD, tone)
            assertEquals("Pengeluaran turun 40% dari November", title)
        }
        with(vsLastMonth(1_020_000)) {
            assertEquals(InsightTone.INFO, tone)
            assertEquals("Pengeluaran setara dengan November", title)
        }
    }

    @Test
    fun `tanpa pengeluaran bulan lalu tidak ada perbandingan`() {
        val analysis = analyze(listOf(txn(TestData.food, 500_000, day(5))))

        assertNull(analysis.insight(InsightKind.VS_LAST_MONTH))
    }

    @Test
    fun `tabungan tidak dihitung sebagai pengeluaran saat dibandingkan`() {
        val analysis = analyze(
            listOf(
                txn(TestData.food, 1_000_000, previous.atDay(10)),
                txn(TestData.food, 1_000_000, day(5)),
                txn(TestData.invest, 3_000_000, day(6)),
            ),
        )

        assertEquals(InsightTone.INFO, analysis.insight(InsightKind.VS_LAST_MONTH)!!.tone)
    }

    @Test
    fun `bulan berjalan diproyeksikan dari rata-rata harian`() {
        // 10 hari berjalan, Rp1.000.000 → Rp100.000/hari → Rp3.100.000 di akhir Desember.
        val transactions = listOf(
            txn(TestData.salary, 10_000_000, day(1)),
            txn(TestData.food, 1_000_000, day(4)),
        )

        val insight = analyze(transactions, today = day(10)).insight(InsightKind.DAILY_AVERAGE)!!

        assertEquals(InsightTone.INFO, insight.tone)
        assertEquals("Rata-rata pengeluaran Rp100.000 per hari", insight.title)
        assertTrue(insight.message, insight.message.contains("Rp3.100.000"))
        assertTrue(insight.message, insight.message.contains("masih dalam jatah Rp8.000.000"))
    }

    @Test
    fun `proyeksi yang melewati jatah menjadi peringatan`() {
        // Jatah Kebutuhan + Keinginan = 80% × 3.000.000 = 2.400.000; proyeksi 3.100.000.
        val transactions = listOf(
            txn(TestData.salary, 3_000_000, day(1)),
            txn(TestData.food, 1_000_000, day(4)),
        )

        val insight = analyze(transactions, today = day(10)).insight(InsightKind.DAILY_AVERAGE)!!

        assertEquals(InsightTone.WARNING, insight.tone)
        assertEquals("Proyeksi pengeluaran melewati jatah", insight.title)
        assertTrue(insight.message, insight.message.contains("lebih Rp700.000"))
    }

    @Test
    fun `bulan yang sudah lewat memakai jumlah hari penuh tanpa proyeksi`() {
        val transactions = listOf(txn(TestData.food, 3_100_000, day(4)))

        val insight = analyze(transactions, today = month.plusMonths(2).atDay(3))
            .insight(InsightKind.DAILY_AVERAGE)!!

        assertEquals("Rata-rata pengeluaran Rp100.000 per hari", insight.title)
        assertEquals("Total Rp3.100.000 dalam 31 hari.", insight.message)
    }

    @Test
    fun `kategori terbesar tidak memilih tabungan`() {
        val analysis = analyze(
            listOf(
                txn(TestData.salary, 10_000_000, day(1)),
                txn(TestData.invest, 2_000_000, day(2)),
                txn(TestData.food, 600_000, day(3)),
                txn(TestData.snacks, 200_000, day(3)),
            ),
        )

        val top = analysis.insight(InsightKind.TOP_CATEGORY)!!
        assertEquals("Pengeluaran terbesar: Makan & Minum", top.title)
        assertTrue(top.message, top.message.contains("75%"))
    }

    @Test
    fun `tabungan dilaporkan terhadap target`() {
        fun savings(saved: Long): Insight = analyze(
            listOf(
                txn(TestData.salary, 5_000_000, day(1)),
                txn(TestData.emergency, saved, day(2)),
            ),
        ).insight(InsightKind.SAVINGS)!!

        with(savings(250_000)) {
            assertEquals(InsightTone.INFO, tone)
            assertEquals("Tabungan baru 25% dari target", title)
            assertTrue(message, message.contains("Sisihkan Rp750.000 lagi"))
        }
        with(savings(1_000_000)) {
            assertEquals(InsightTone.GOOD, tone)
            assertEquals("Target tabungan tercapai", title)
        }
    }

    @Test
    fun `tanpa pemasukan diminta mencatat pemasukan`() {
        val analysis = analyze(listOf(txn(TestData.food, 50_000, day(2))))

        assertEquals(InsightTone.INFO, analysis.insight(InsightKind.NO_INCOME)!!.tone)
        assertNull(analysis.insight(InsightKind.DEFICIT))
        assertNull(analysis.insight(InsightKind.SAVINGS))
    }

    @Test
    fun `hari paling boros butuh lebih dari satu hari belanja`() {
        val oneDay = analyze(listOf(txn(TestData.food, 50_000, day(2))))
        assertNull(oneDay.insight(InsightKind.BIGGEST_DAY))

        val twoDays = analyze(
            listOf(
                txn(TestData.food, 50_000, day(2)),
                txn(TestData.shopping, 400_000, day(7)),
                txn(TestData.snacks, 30_000, day(7)),
                txn(TestData.invest, 5_000_000, day(8)),
            ),
        )
        val biggest = twoDays.insight(InsightKind.BIGGEST_DAY)!!
        assertEquals("Hari paling boros: 7 Desember", biggest.title)
        assertEquals("Rp430.000 dalam 2 transaksi.", biggest.message)
    }

    @Test
    fun `defisit yang tertutup sisa bulan lalu hanya peringatan`() {
        val transactions = listOf(txn(TestData.salary, 2_000_000, day(1)), txn(TestData.rent, 2_500_000, day(2)))

        val covered = analyze(transactions, carryOver = 1_000_000).insight(InsightKind.DEFICIT)!!
        assertEquals(InsightTone.WARNING, covered.tone)
        assertTrue(covered.message, covered.message.contains("tertutup sisa dari November"))
        assertTrue(covered.message, covered.message.contains("Sisa uang masih Rp500.000"))

        val notCovered = analyze(transactions, carryOver = 200_000).insight(InsightKind.DEFICIT)!!
        assertEquals(InsightTone.CRITICAL, notCovered.tone)
        assertTrue(notCovered.message, notCovered.message.startsWith("Defisit Rp300.000"))
        assertTrue(notCovered.message, notCovered.message.contains("sisa dari November Rp200.000"))
    }

    @Test
    fun `kekurangan bulan lalu yang belum tertutup diingatkan`() {
        val analysis = analyze(listOf(txn(TestData.salary, 2_000_000, day(1))), carryOver = -2_500_000)

        val insight = analysis.insight(InsightKind.DEFICIT)!!
        assertEquals(InsightTone.WARNING, insight.tone)
        assertEquals("Kekurangan dari November belum tertutup", insight.title)
        assertTrue(insight.message, insight.message.contains("minus Rp500.000"))
    }

    @Test
    fun `tanpa pemasukan menyebut sisa bulan lalu yang dipakai`() {
        val analysis = analyze(listOf(txn(TestData.food, 50_000, day(2))), carryOver = 1_000_000)

        val insight = analysis.insight(InsightKind.NO_INCOME)!!
        assertTrue(insight.message, insight.message.contains("memakai sisa dari November (Rp1.000.000)"))
        assertNull(analysis.insight(InsightKind.DEFICIT))
    }

    @Test
    fun `kategori yang melebihi atau hampir habis anggarannya digabung`() {
        val food = TestData.food.percent(20)
        val rent = TestData.rent.amount(1_000_000)
        val shopping = TestData.shopping.amount(500_000)
        val snacks = TestData.snacks.amount(100_000)
        val emergency = TestData.emergency.amount(100_000)
        val analysis = analyze(
            listOf(
                txn(TestData.salary, 10_000_000, day(1)),
                txn(food, 1_100_000, day(2)),
                txn(rent, 900_000, day(2)),
                txn(shopping, 600_000, day(3)),
                txn(snacks, 50_000, day(3)),
                txn(emergency, 50_000, day(4)),
                txn(TestData.bills, 10_000, day(4)),
            ),
            categories = listOf(food, rent, shopping, snacks, emergency, TestData.bills),
        )

        // Makan & Minum: 20% × Rp5.000.000 = Rp1.000.000.
        val exceeded = analysis.insight(InsightKind.CATEGORY_EXCEEDED)!!
        assertEquals(InsightTone.CRITICAL, exceeded.tone)
        assertEquals("2 kategori melebihi anggaran", exceeded.title)
        assertEquals("Makan & Minum (lebih Rp100.000), Belanja (lebih Rp100.000).", exceeded.message)

        val near = analysis.insight(InsightKind.CATEGORY_NEAR_LIMIT)!!
        assertEquals("Anggaran Tempat Tinggal hampir habis", near.title)
        assertEquals("Sudah terpakai 90%. Sisa Rp100.000.", near.message)

        // Anggaran ikut menempel di peringkat kategori.
        assertEquals(1_000_000L, analysis.categories.first { it.category.id == food.id }.budget!!.allocated)
        assertNull(analysis.categories.first { it.category.id == TestData.bills.id }.budget)
    }
}
