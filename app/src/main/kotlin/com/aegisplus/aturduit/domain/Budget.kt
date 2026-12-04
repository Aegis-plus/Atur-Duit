package com.aegisplus.aturduit.domain

import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.LimitMode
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

/** Status satu jatah terhadap pemakaiannya; [isTarget] untuk Tabungan, yang makin penuh makin baik. */
internal fun budgetStatus(allocated: Long, used: Long, isTarget: Boolean): BudgetStatus = when {
    allocated <= 0L -> BudgetStatus.NO_INCOME
    isTarget -> if (used >= allocated) BudgetStatus.TARGET_REACHED else BudgetStatus.TARGET_PENDING
    used > allocated -> BudgetStatus.EXCEEDED
    used * 100 >= allocated * BudgetCalculator.NEAR_LIMIT_PERCENT -> BudgetStatus.NEAR_LIMIT
    else -> BudgetStatus.SAFE
}

/** Anggaran satu kategori di dalam jatah kelompoknya. */
data class CategoryBudget(
    val category: Category,
    /** Jatah bulan ini: persen dari jatah kelompok, atau nominal tetap. */
    val allocated: Long,
    val used: Long,
) {
    val group: BudgetGroup get() = category.group ?: BudgetGroup.NEEDS
    val mode: LimitMode get() = category.limitMode
    val remaining: Long get() = allocated - used
    val ratio: Float get() = if (allocated > 0) used.toFloat() / allocated else 0f
    val status: BudgetStatus get() = budgetStatus(allocated, used, isTarget = group == BudgetGroup.SAVINGS)
}

data class GroupBudget(
    val group: BudgetGroup,
    val percent: Int,
    /** Jatah bulan ini = pemasukan × persen. */
    val allocated: Long,
    val used: Long,
    /** Kategori kelompok ini yang punya anggaran sendiri, urut seperti daftar kategori. */
    val categories: List<CategoryBudget> = emptyList(),
) {
    val remaining: Long get() = allocated - used

    /** Bagian jatah yang sudah terpakai; bisa lebih dari 1 jika melebihi. */
    val ratio: Float get() = if (allocated > 0) used.toFloat() / allocated else 0f

    val status: BudgetStatus get() = budgetStatus(allocated, used, isTarget = group == BudgetGroup.SAVINGS)

    /** Jatah yang sudah dibagi ke kategori. */
    val assigned: Long get() = categories.sumOf { it.allocated }

    /** Jatah yang belum dirinci ke kategori; minus berarti rinciannya melebihi jatah kelompok. */
    val unassigned: Long get() = allocated - assigned

    /** Uang keluar di kategori yang tidak punya anggaran sendiri. */
    val unlimitedUsed: Long get() = used - categories.sumOf { it.used }
}

data class MonthSummary(
    val month: YearMonth,
    val income: Long,
    /** Satu per kelompok, urut seperti [BudgetGroup]. */
    val groups: List<GroupBudget>,
    /** Sisa dari bulan-bulan sebelumnya; minus kalau dulu uang keluar melebihi pemasukan. */
    val carryOver: Long = 0,
) {
    fun group(group: BudgetGroup): GroupBudget = groups.first { it.group == group }

    /** Anggaran kategori itu bulan ini, jika ia punya anggaran sendiri. */
    fun categoryBudget(categoryId: Long): CategoryBudget? =
        groups.firstNotNullOfOrNull { g -> g.categories.firstOrNull { it.category.id == categoryId } }

    /** Kebutuhan + Keinginan. */
    val spending: Long get() = group(BudgetGroup.NEEDS).used + group(BudgetGroup.WANTS).used
    val saved: Long get() = group(BudgetGroup.SAVINGS).used
    val totalOut: Long get() = spending + saved

    /** Hasil bulan ini saja: pemasukan dikurangi uang keluar. */
    val monthNet: Long get() = income - totalOut

    /** Uang yang sebenarnya tersisa: sisa bulan lalu ditambah hasil bulan ini. */
    val remaining: Long get() = carryOver + monthNet

    /** Belum ada transaksi bulan ini (sisa bulan lalu tidak dihitung). */
    val isEmpty: Boolean get() = income == 0L && totalOut == 0L
}

object BudgetCalculator {
    /** Jatah dianggap "hampir habis" mulai persentase ini. */
    const val NEAR_LIMIT_PERCENT = 80

    /** Jatah bulanan [category] jika jatah kelompoknya [groupAllocated]; 0 kalau tanpa batas. */
    fun categoryAllocation(category: Category, groupAllocated: Long): Long = when {
        !category.hasLimit -> 0L
        category.limitMode == LimitMode.PERCENT -> groupAllocated * category.limitValue / 100
        else -> category.limitValue
    }

    /**
     * @param categories semua kategori, supaya kategori beranggaran tetap muncul walau belum dipakai
     * @param carryOver sisa uang dari bulan-bulan sebelum [month]
     */
    fun summarize(
        month: YearMonth,
        transactions: List<TransactionWithCategory>,
        allocation: Allocation,
        categories: List<Category> = emptyList(),
        carryOver: Long = 0,
    ): MonthSummary {
        val inMonth = transactions.filter { YearMonth.from(it.transaction.date) == month }
        val expenses = inMonth.filterNot { it.isIncome }
        val income = inMonth.filter { it.isIncome }.sumOf { it.transaction.amount }
        val usedByGroup = expenses.groupBy { it.group }
            .mapValues { (_, items) -> items.sumOf { it.transaction.amount } }
        val usedByCategory = expenses.groupBy { it.transaction.categoryId }
            .mapValues { (_, items) -> items.sumOf { it.transaction.amount } }
        // Daftar kategori menang atas salinan yang menempel di transaksi.
        val limited = (categories + inMonth.map { it.category })
            .distinctBy { it.id }
            .filter { it.hasLimit }

        val groups = BudgetGroup.entries.map { group ->
            val percent = allocation.percentOf(group)
            val allocated = income * percent / 100
            GroupBudget(
                group = group,
                percent = percent,
                allocated = allocated,
                used = usedByGroup[group] ?: 0L,
                categories = limited
                    .filter { (it.group ?: BudgetGroup.NEEDS) == group }
                    .map { category ->
                        CategoryBudget(
                            category = category,
                            allocated = categoryAllocation(category, allocated),
                            used = usedByCategory[category.id] ?: 0L,
                        )
                    },
            )
        }
        return MonthSummary(month, income, groups, carryOver)
    }
}
