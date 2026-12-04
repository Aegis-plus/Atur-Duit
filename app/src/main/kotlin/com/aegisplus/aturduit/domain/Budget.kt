package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.TransactionWithCategory
import java.time.YearMonth

/** Persentase pemasukan yang dijatahkan ke tiap kelompok; harus berjumlah 100. */
data class Allocation(
    val needs: Int = BudgetGroup.NEEDS.defaultPercent,
    val wants: Int = BudgetGroup.WANTS.defaultPercent,
    val savings: Int = BudgetGroup.SAVINGS.defaultPercent,
) {
    val total: Int get() = needs + wants + savings
    val isValid: Boolean get() = needs >= 0 && wants >= 0 && savings >= 0 && total == 100

    fun percentOf(group: BudgetGroup): Int = when (group) {
        BudgetGroup.NEEDS -> needs
        BudgetGroup.WANTS -> wants
        BudgetGroup.SAVINGS -> savings
    }

    fun with(group: BudgetGroup, percent: Int): Allocation = when (group) {
        BudgetGroup.NEEDS -> copy(needs = percent)
        BudgetGroup.WANTS -> copy(wants = percent)
        BudgetGroup.SAVINGS -> copy(savings = percent)
    }
}

enum class BudgetStatus {
    /** Belum ada pemasukan, jadi jatah belum bisa dihitung. */
    NO_INCOME,
    SAFE,
    NEAR_LIMIT,
    EXCEEDED,

    /** Khusus Tabungan: jatahnya adalah target, bukan batas. */
    TARGET_PENDING,
    TARGET_REACHED,
}

data class GroupBudget(
    val group: BudgetGroup,
    val percent: Int,
    /** Jatah bulan ini = pemasukan × persen. */
    val allocated: Long,
    val used: Long,
) {
    val remaining: Long get() = allocated - used

    /** Bagian jatah yang sudah terpakai; bisa lebih dari 1 jika melebihi. */
    val ratio: Float get() = if (allocated > 0) used.toFloat() / allocated else 0f

    val status: BudgetStatus
        get() = when {
            allocated <= 0L -> BudgetStatus.NO_INCOME
            group == BudgetGroup.SAVINGS ->
                if (used >= allocated) BudgetStatus.TARGET_REACHED else BudgetStatus.TARGET_PENDING
            used > allocated -> BudgetStatus.EXCEEDED
            used * 100 >= allocated * BudgetCalculator.NEAR_LIMIT_PERCENT -> BudgetStatus.NEAR_LIMIT
            else -> BudgetStatus.SAFE
        }
}

data class MonthSummary(
    val month: YearMonth,
    val income: Long,
    /** Satu per kelompok, urut seperti [BudgetGroup]. */
    val groups: List<GroupBudget>,
) {
    fun group(group: BudgetGroup): GroupBudget = groups.first { it.group == group }

    /** Kebutuhan + Keinginan. */
    val spending: Long get() = group(BudgetGroup.NEEDS).used + group(BudgetGroup.WANTS).used
    val saved: Long get() = group(BudgetGroup.SAVINGS).used
    val totalOut: Long get() = spending + saved
    val remaining: Long get() = income - totalOut
    val isEmpty: Boolean get() = income == 0L && totalOut == 0L
}

object BudgetCalculator {
    /** Jatah dianggap "hampir habis" mulai persentase ini. */
    const val NEAR_LIMIT_PERCENT = 80

    fun summarize(
        month: YearMonth,
        transactions: List<TransactionWithCategory>,
        allocation: Allocation,
    ): MonthSummary {
        val inMonth = transactions.filter { YearMonth.from(it.transaction.date) == month }
        val income = inMonth.filter { it.isIncome }.sumOf { it.transaction.amount }
        val usedByGroup = inMonth.filterNot { it.isIncome }
            .groupBy { it.group }
            .mapValues { (_, items) -> items.sumOf { it.transaction.amount } }
        val groups = BudgetGroup.entries.map { group ->
            val percent = allocation.percentOf(group)
            GroupBudget(
                group = group,
                percent = percent,
                allocated = income * percent / 100,
                used = usedByGroup[group] ?: 0L,
            )
        }
        return MonthSummary(month, income, groups)
    }
}
