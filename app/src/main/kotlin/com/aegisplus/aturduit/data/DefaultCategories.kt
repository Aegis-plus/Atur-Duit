package com.aegisplus.aturduit.data

import com.aegisplus.aturduit.data.BudgetGroup.NEEDS
import com.aegisplus.aturduit.data.BudgetGroup.SAVINGS
import com.aegisplus.aturduit.data.BudgetGroup.WANTS

/** Kategori yang diisi saat database pertama kali dibuat. */
object DefaultCategories {
    val all: List<Category> = listOf(
        expense("Makan & Minum", NEEDS, "restaurant"),
        expense("Transportasi", NEEDS, "bus"),
        expense("Tempat Tinggal", NEEDS, "home"),
        expense("Tagihan", NEEDS, "bolt"),
        expense("Kesehatan", NEEDS, "health"),
        expense("Pendidikan", NEEDS, "school"),
        expense("Hiburan", WANTS, "movie"),
        expense("Belanja", WANTS, "shopping"),
        expense("Jajan & Nongkrong", WANTS, "coffee"),
        expense("Langganan", WANTS, "subscriptions"),
        expense("Liburan", WANTS, "flight"),
        expense("Dana Darurat", SAVINGS, "shield"),
        expense("Investasi", SAVINGS, "trending"),
        expense("Tabungan Tujuan", SAVINGS, "savings"),
        income("Gaji", "work"),
        income("Bonus", "gift"),
        income("Usaha", "store"),
        income("Lainnya", "payments"),
    )

    private fun expense(name: String, group: BudgetGroup, iconKey: String) =
        Category(name = name, type = TransactionType.EXPENSE, group = group, iconKey = iconKey)

    private fun income(name: String, iconKey: String) =
        Category(name = name, type = TransactionType.INCOME, group = null, iconKey = iconKey)
}
