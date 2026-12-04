package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.TransactionWithCategory
import com.aegisplus.aturduit.util.dayMonthLabel
import com.aegisplus.aturduit.util.formatPercent
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.nameLabel
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

data class CategorySpend(
    val category: Category,
    val amount: Long,
    /** Bagian dari seluruh uang keluar bulan itu (0..1). */
    val share: Float,
    val count: Int,
    /** Anggaran kategori ini bulan itu, jika ia punya anggaran sendiri. */
    val budget: CategoryBudget? = null,
)

data class MonthTrend(
    val month: YearMonth,
    val income: Long,
    val needs: Long,
    val wants: Long,
    val savings: Long,
) {
    val spending: Long get() = needs + wants
    val totalOut: Long get() = needs + wants + savings

    fun amountOf(group: BudgetGroup): Long = when (group) {
        BudgetGroup.NEEDS -> needs
        BudgetGroup.WANTS -> wants
        BudgetGroup.SAVINGS -> savings
    }
}

enum class InsightTone { CRITICAL, WARNING, GOOD, INFO }

enum class InsightKind {
    NO_INCOME,
    DEFICIT,
    GROUP_EXCEEDED,
    GROUP_NEAR_LIMIT,
    CATEGORY_EXCEEDED,
    CATEGORY_NEAR_LIMIT,
    VS_LAST_MONTH,
    DAILY_AVERAGE,
    TOP_CATEGORY,
    SAVINGS,
    BIGGEST_DAY,
}

data class Insight(
    val kind: InsightKind,
    val tone: InsightTone,
    val title: String,
    val message: String,
)

data class Analysis(
    val summary: MonthSummary,
    /** Uang keluar per kategori, terbesar dulu. */
    val categories: List<CategorySpend>,
    /** [AnalysisCalculator.TREND_MONTHS] bulan terakhir, terlama dulu; yang terakhir adalah bulan ini. */
    val trend: List<MonthTrend>,
    val insights: List<Insight>,
)

object AnalysisCalculator {
    const val TREND_MONTHS = 6

    /** Perubahan di bawah ini dibanding bulan lalu dianggap setara. */
    private const val FLAT_CHANGE_PERCENT = 5

    /** Tanggal pertama yang datanya dibutuhkan [analyze] untuk [month]. */
    fun windowStart(month: YearMonth): LocalDate = month.minusMonths(TREND_MONTHS - 1L).atDay(1)

    /**
     * @param transactions semua transaksi dari [windowStart] sampai akhir [month]
     * @param today dipakai untuk rata-rata harian dan proyeksi bulan berjalan
     * @param categories semua kategori, untuk anggaran per kategori
     * @param carryOver sisa uang dari bulan-bulan sebelum [month]
     */
    fun analyze(
        month: YearMonth,
        transactions: List<TransactionWithCategory>,
        allocation: Allocation,
        today: LocalDate,
        categories: List<Category> = emptyList(),
        carryOver: Long = 0,
    ): Analysis {
        val inMonth = transactions.filter { YearMonth.from(it.transaction.date) == month }
        val summary = BudgetCalculator.summarize(month, inMonth, allocation, categories, carryOver)
        val spends = categoryBreakdown(inMonth).map { it.copy(budget = summary.categoryBudget(it.category.id)) }
        val trend = trend(month, transactions)
        val previous = trend.getOrNull(trend.lastIndex - 1)
        return Analysis(
            summary = summary,
            categories = spends,
            trend = trend,
            insights = insights(summary, previous, spends, inMonth, today),
        )
    }

    fun categoryBreakdown(monthTransactions: List<TransactionWithCategory>): List<CategorySpend> {
        val expenses = monthTransactions.filterNot { it.isIncome }
        val totalOut = expenses.sumOf { it.transaction.amount }
        if (totalOut == 0L) return emptyList()
        return expenses.groupBy { it.category }
            .map { (category, items) ->
                val amount = items.sumOf { it.transaction.amount }
                CategorySpend(category, amount, amount.toFloat() / totalOut, items.size)
            }
            .sortedWith(compareByDescending<CategorySpend> { it.amount }.thenBy { it.category.name })
    }

    fun trend(month: YearMonth, transactions: List<TransactionWithCategory>): List<MonthTrend> {
        val byMonth = transactions.groupBy { YearMonth.from(it.transaction.date) }
        return (TREND_MONTHS - 1 downTo 0).map { back ->
            val m = month.minusMonths(back.toLong())
            val items = byMonth[m].orEmpty()
            fun out(group: BudgetGroup) =
                items.filter { it.group == group }.sumOf { it.transaction.amount }
            MonthTrend(
                month = m,
                income = items.filter { it.isIncome }.sumOf { it.transaction.amount },
                needs = out(BudgetGroup.NEEDS),
                wants = out(BudgetGroup.WANTS),
                savings = out(BudgetGroup.SAVINGS),
            )
        }
    }

    fun insights(
        summary: MonthSummary,
        previous: MonthTrend?,
        categories: List<CategorySpend>,
        monthTransactions: List<TransactionWithCategory>,
        today: LocalDate,
    ): List<Insight> = buildList {
        if (summary.isEmpty) return@buildList

        val lastMonth = summary.month.minusMonths(1).nameLabel()
        val carry = summary.carryOver
        when {
            summary.income == 0L -> add(
                Insight(
                    InsightKind.NO_INCOME, InsightTone.INFO,
                    "Belum ada pemasukan tercatat",
                    if (carry > 0) {
                        "Uang keluar ${formatRupiah(summary.totalOut)} bulan ini memakai sisa dari $lastMonth " +
                            "(${formatRupiah(carry)}). Catat pemasukan supaya jatah tiap kelompok bisa dihitung."
                    } else {
                        "Catat pemasukan bulan ini supaya jatah tiap kelompok bisa dihitung."
                    },
                ),
            )
            // Bulan ini defisit, tetapi sisa bulan lalu masih menutupinya.
            summary.monthNet < 0 && summary.remaining >= 0 -> add(
                Insight(
                    InsightKind.DEFICIT, InsightTone.WARNING,
                    "Uang keluar melebihi pemasukan",
                    "Lebih ${formatRupiah(-summary.monthNet)} dari pemasukan ${formatRupiah(summary.income)}, " +
                        "tertutup sisa dari $lastMonth. Sisa uang masih ${formatRupiah(summary.remaining)}.",
                ),
            )
            summary.monthNet < 0 -> {
                val carryText = when {
                    carry > 0 -> " dan sisa dari $lastMonth ${formatRupiah(carry)}"
                    carry < 0 -> ", ditambah kekurangan dari $lastMonth ${formatRupiah(-carry)}"
                    else -> ""
                }
                add(
                    Insight(
                        InsightKind.DEFICIT, InsightTone.CRITICAL,
                        "Uang keluar melebihi pemasukan",
                        "Defisit ${formatRupiah(-summary.remaining)}: keluar ${formatRupiah(summary.totalOut)} " +
                            "dari pemasukan ${formatRupiah(summary.income)}$carryText.",
                    ),
                )
            }
            // Bulan ini surplus, tetapi belum cukup menutup kekurangan bulan lalu.
            summary.remaining < 0 -> add(
                Insight(
                    InsightKind.DEFICIT, InsightTone.WARNING,
                    "Kekurangan dari $lastMonth belum tertutup",
                    "Bulan ini lebih ${formatRupiah(summary.monthNet)}, tetapi kekurangan dari $lastMonth " +
                        "${formatRupiah(-carry)}. Sisa uang masih minus ${formatRupiah(-summary.remaining)}.",
                ),
            )
        }

        summary.groups.forEach { g ->
            when (g.status) {
                BudgetStatus.EXCEEDED -> add(
                    Insight(
                        InsightKind.GROUP_EXCEEDED, InsightTone.CRITICAL,
                        "${g.group.label} melebihi jatah",
                        "Terpakai ${formatRupiah(g.used)} dari jatah ${formatRupiah(g.allocated)}, " +
                            "lebih ${formatRupiah(-g.remaining)}.",
                    ),
                )
                BudgetStatus.NEAR_LIMIT -> add(
                    Insight(
                        InsightKind.GROUP_NEAR_LIMIT, InsightTone.WARNING,
                        "Jatah ${g.group.label} ${if (g.remaining <= 0) "sudah" else "hampir"} habis",
                        "Sudah terpakai ${formatPercent(g.ratio)}. " +
                            "Sisa ${formatRupiah(g.remaining)} sampai akhir bulan.",
                    ),
                )
                else -> Unit
            }
        }

        categoryInsights(summary)?.let(::addAll)

        if (previous != null && previous.spending > 0 && summary.spending > 0) {
            val change = ((summary.spending - previous.spending) * 100.0 / previous.spending).roundToInt()
            val detail = "${formatRupiah(summary.spending)} bulan ini, " +
                "${formatRupiah(previous.spending)} di $lastMonth."
            add(
                when {
                    change >= FLAT_CHANGE_PERCENT -> Insight(
                        InsightKind.VS_LAST_MONTH, InsightTone.WARNING,
                        "Pengeluaran naik $change% dari $lastMonth", detail,
                    )
                    change <= -FLAT_CHANGE_PERCENT -> Insight(
                        InsightKind.VS_LAST_MONTH, InsightTone.GOOD,
                        "Pengeluaran turun ${abs(change)}% dari $lastMonth", detail,
                    )
                    else -> Insight(
                        InsightKind.VS_LAST_MONTH, InsightTone.INFO,
                        "Pengeluaran setara dengan $lastMonth", detail,
                    )
                },
            )
        }

        if (summary.spending > 0) add(dailyAverage(summary, today))

        val spendingCategories = categories.filter { it.category.group != BudgetGroup.SAVINGS }
        spendingCategories.firstOrNull()?.let { top ->
            val share = top.amount.toFloat() / summary.spending
            add(
                Insight(
                    InsightKind.TOP_CATEGORY, InsightTone.INFO,
                    "Pengeluaran terbesar: ${top.category.name}",
                    "${formatRupiah(top.amount)} atau ${formatPercent(share)} dari pengeluaran, " +
                        "dalam ${top.count} transaksi.",
                ),
            )
        }

        val savings = summary.group(BudgetGroup.SAVINGS)
        when (savings.status) {
            BudgetStatus.TARGET_REACHED -> add(
                Insight(
                    InsightKind.SAVINGS, InsightTone.GOOD,
                    "Target tabungan tercapai",
                    "Sudah menyisihkan ${formatRupiah(savings.used)} dari target " +
                        "${formatRupiah(savings.allocated)} (${savings.percent}% pemasukan).",
                ),
            )
            BudgetStatus.TARGET_PENDING -> add(
                Insight(
                    InsightKind.SAVINGS, InsightTone.INFO,
                    "Tabungan baru ${formatPercent(savings.ratio)} dari target",
                    "Sisihkan ${formatRupiah(savings.remaining)} lagi untuk mencapai target " +
                        "${formatRupiah(savings.allocated)}.",
                ),
            )
            else -> Unit
        }

        biggestDay(monthTransactions)?.let(::add)
    }

    /** Kategori Kebutuhan/Keinginan yang melebihi atau hampir menghabiskan anggarannya, digabung. */
    private fun categoryInsights(summary: MonthSummary): List<Insight>? {
        val budgets = summary.groups
            .filter { it.group != BudgetGroup.SAVINGS }
            .flatMap { it.categories }
        val exceeded = budgets.filter { it.status == BudgetStatus.EXCEEDED }
        val near = budgets.filter { it.status == BudgetStatus.NEAR_LIMIT }
        if (exceeded.isEmpty() && near.isEmpty()) return null
        return buildList {
            when (exceeded.size) {
                0 -> Unit
                1 -> exceeded.single().let { b ->
                    add(
                        Insight(
                            InsightKind.CATEGORY_EXCEEDED, InsightTone.CRITICAL,
                            "Anggaran ${b.category.name} terlampaui",
                            "Terpakai ${formatRupiah(b.used)} dari anggaran ${formatRupiah(b.allocated)}, " +
                                "lebih ${formatRupiah(-b.remaining)}.",
                        ),
                    )
                }
                else -> add(
                    Insight(
                        InsightKind.CATEGORY_EXCEEDED, InsightTone.CRITICAL,
                        "${exceeded.size} kategori melebihi anggaran",
                        exceeded.joinToString(", ", postfix = ".") {
                            "${it.category.name} (lebih ${formatRupiah(-it.remaining)})"
                        },
                    ),
                )
            }
            when (near.size) {
                0 -> Unit
                1 -> near.single().let { b ->
                    add(
                        Insight(
                            InsightKind.CATEGORY_NEAR_LIMIT, InsightTone.WARNING,
                            "Anggaran ${b.category.name} ${if (b.remaining <= 0) "sudah" else "hampir"} habis",
                            if (b.remaining <= 0) {
                                "Terpakai ${formatRupiah(b.used)}, tepat sebesar anggarannya."
                            } else {
                                "Sudah terpakai ${formatPercent(b.ratio)}. Sisa ${formatRupiah(b.remaining)}."
                            },
                        ),
                    )
                }
                else -> add(
                    Insight(
                        InsightKind.CATEGORY_NEAR_LIMIT, InsightTone.WARNING,
                        "${near.size} kategori hampir habis anggarannya",
                        near.joinToString(", ", postfix = ".") {
                            if (it.remaining <= 0) {
                                "${it.category.name} (sudah habis)"
                            } else {
                                "${it.category.name} (sisa ${formatRupiah(it.remaining)})"
                            }
                        },
                    ),
                )
            }
        }
    }

    private fun dailyAverage(summary: MonthSummary, today: LocalDate): Insight {
        val month = summary.month
        val daysInMonth = month.lengthOfMonth()
        val isRunning = YearMonth.from(today) == month && today.dayOfMonth < daysInMonth
        val days = if (isRunning) today.dayOfMonth else daysInMonth
        val average = summary.spending / days
        val title = "Rata-rata pengeluaran ${formatRupiah(average)} per hari"
        if (!isRunning) {
            return Insight(
                InsightKind.DAILY_AVERAGE, InsightTone.INFO, title,
                "Total ${formatRupiah(summary.spending)} dalam $days hari.",
            )
        }
        val projection = summary.spending * daysInMonth / days
        val budget = summary.group(BudgetGroup.NEEDS).allocated + summary.group(BudgetGroup.WANTS).allocated
        return when {
            budget > 0 && projection > budget -> Insight(
                InsightKind.DAILY_AVERAGE, InsightTone.WARNING,
                "Proyeksi pengeluaran melewati jatah",
                "Rata-rata ${formatRupiah(average)} per hari. Jika terus begini, akhir bulan sekitar " +
                    "${formatRupiah(projection)}, lebih ${formatRupiah(projection - budget)} dari jatah " +
                    "Kebutuhan dan Keinginan.",
            )
            budget > 0 -> Insight(
                InsightKind.DAILY_AVERAGE, InsightTone.INFO, title,
                "Jika terus begini, akhir bulan sekitar ${formatRupiah(projection)}, masih dalam jatah " +
                    "${formatRupiah(budget)}.",
            )
            else -> Insight(
                InsightKind.DAILY_AVERAGE, InsightTone.INFO, title,
                "Jika terus begini, akhir bulan sekitar ${formatRupiah(projection)}.",
            )
        }
    }

    /** Hari dengan pengeluaran terbesar; hanya berarti kalau ada lebih dari satu hari belanja. */
    private fun biggestDay(monthTransactions: List<TransactionWithCategory>): Insight? {
        val byDay = monthTransactions
            .filter { !it.isIncome && it.group != BudgetGroup.SAVINGS }
            .groupBy { it.transaction.date }
        if (byDay.size < 2) return null
        val (date, items) = byDay.maxWith(
            compareBy<Map.Entry<LocalDate, List<TransactionWithCategory>>> { entry ->
                entry.value.sumOf { it.transaction.amount }
            }.thenBy { it.key },
        )
        return Insight(
            InsightKind.BIGGEST_DAY, InsightTone.INFO,
            "Hari paling boros: ${date.dayMonthLabel()}",
            "${formatRupiah(items.sumOf { it.transaction.amount })} dalam ${items.size} transaksi.",
        )
    }
}
