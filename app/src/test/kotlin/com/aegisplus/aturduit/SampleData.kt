package com.aegisplus.aturduit

import com.aegisplus.aturduit.TestData.txn
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.DefaultCategories
import com.aegisplus.aturduit.data.LimitMode
import com.aegisplus.aturduit.data.TransactionWithCategory
import java.time.LocalDate
import java.time.YearMonth

/** Enam bulan data contoh yang masuk akal, untuk tangkapan layar. */
object SampleData {
    val today: LocalDate = LocalDate.of(2026, 12, 20)
    val month: YearMonth = YearMonth.from(today)

    /** Anggaran contoh: persen dari jatah kelompok atau nominal per bulan. */
    private val limits = mapOf(
        "Makan & Minum" to (LimitMode.PERCENT to 25L),
        "Tempat Tinggal" to (LimitMode.AMOUNT to 1_800_000L),
        "Transportasi" to (LimitMode.PERCENT to 10L),
        "Tagihan" to (LimitMode.AMOUNT to 500_000L),
        "Belanja" to (LimitMode.PERCENT to 40L),
        "Jajan & Nongkrong" to (LimitMode.AMOUNT to 400_000L),
        "Hiburan" to (LimitMode.AMOUNT to 300_000L),
        "Dana Darurat" to (LimitMode.PERCENT to 60L),
        "Investasi" to (LimitMode.AMOUNT to 500_000L),
    )

    /** Kategori bawaan dengan id berurutan, seperti hasil seed database, ditambah anggaran contoh. */
    val categories: List<Category> =
        DefaultCategories.all.mapIndexed { index, category ->
            val (mode, value) = limits[category.name] ?: (LimitMode.NONE to 0L)
            category.copy(id = index + 1L, limitMode = mode, limitValue = value)
        }

    private fun category(name: String): Category = categories.first { it.name == name }

    /** Semua transaksi, terbaru dulu seperti dari repository. */
    val transactions: List<TransactionWithCategory> = buildList {
        // Lima bulan sebelumnya: pemasukan, Kebutuhan, Keinginan, Tabungan.
        val history = listOf(
            listOf(8_500_000L, 3_900_000L, 1_700_000L, 1_700_000L),
            listOf(8_500_000L, 4_300_000L, 2_500_000L, 1_000_000L),
            listOf(9_200_000L, 4_100_000L, 2_100_000L, 1_900_000L),
            listOf(8_500_000L, 4_600_000L, 3_300_000L, 500_000L),
            listOf(8_500_000L, 3_800_000L, 2_400_000L, 1_700_000L),
        )
        history.forEachIndexed { index, (income, needs, wants, savings) ->
            val m = month.minusMonths((history.size - index).toLong())
            add(txn(category("Gaji"), income, m.atDay(1)))
            add(txn(category("Tempat Tinggal"), needs / 2, m.atDay(2)))
            add(txn(category("Makan & Minum"), needs / 2, m.atDay(12)))
            add(txn(category("Belanja"), wants, m.atDay(15)))
            add(txn(category("Dana Darurat"), savings, m.atDay(25)))
        }

        fun dec(day: Int, name: String, amount: Long, note: String = "") =
            add(txn(category(name), amount, month.atDay(day), note))

        dec(1, "Gaji", 8_500_000, "Gaji Desember")
        dec(2, "Tempat Tinggal", 1_800_000, "Sewa kos")
        dec(2, "Dana Darurat", 1_000_000)
        dec(3, "Makan & Minum", 420_000, "Belanja mingguan")
        dec(4, "Langganan", 186_000, "Musik dan film")
        dec(5, "Tagihan", 410_000, "Listrik dan air")
        dec(6, "Belanja", 1_250_000, "Sepatu lari")
        dec(8, "Transportasi", 220_000, "Isi saldo KRL")
        dec(10, "Makan & Minum", 265_000)
        dec(11, "Jajan & Nongkrong", 180_000, "Kopi bareng tim")
        dec(13, "Hiburan", 250_000, "Bioskop")
        dec(15, "Bonus", 1_000_000, "Bonus akhir tahun")
        dec(15, "Investasi", 500_000, "Reksa dana")
        dec(16, "Belanja", 900_000, "Kado Natal")
        dec(17, "Kesehatan", 150_000, "Vitamin")
        dec(18, "Jajan & Nongkrong", 300_000)
        dec(19, "Makan & Minum", 135_000, "Makan siang")
    }.sortedWith(
        compareByDescending<TransactionWithCategory> { it.transaction.date }
            .thenByDescending { it.transaction.createdAt },
    )

    val monthTransactions: List<TransactionWithCategory> =
        transactions.filter { YearMonth.from(it.transaction.date) == month }

    /** Sisa dari bulan-bulan sebelumnya, seperti yang dihitung database. */
    val carryOver: Long = transactions
        .filter { it.transaction.date < month.atDay(1) }
        .sumOf { if (it.isIncome) it.transaction.amount else -it.transaction.amount }

    val income: Long = monthTransactions.filter { it.isIncome }.sumOf { it.transaction.amount }
}
