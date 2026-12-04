package com.aegisplus.aturduit

import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.LimitMode
import com.aegisplus.aturduit.data.Transaction
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.data.TransactionWithCategory
import java.time.LocalDate

object TestData {
    val food = Category(1, "Makan & Minum", TransactionType.EXPENSE, BudgetGroup.NEEDS, "restaurant")
    val transport = Category(2, "Transportasi", TransactionType.EXPENSE, BudgetGroup.NEEDS, "bus")
    val rent = Category(3, "Tempat Tinggal", TransactionType.EXPENSE, BudgetGroup.NEEDS, "home")
    val bills = Category(4, "Tagihan", TransactionType.EXPENSE, BudgetGroup.NEEDS, "bolt")
    val fun_ = Category(7, "Hiburan", TransactionType.EXPENSE, BudgetGroup.WANTS, "movie")
    val shopping = Category(8, "Belanja", TransactionType.EXPENSE, BudgetGroup.WANTS, "shopping")
    val snacks = Category(9, "Jajan & Nongkrong", TransactionType.EXPENSE, BudgetGroup.WANTS, "coffee")
    val emergency = Category(12, "Dana Darurat", TransactionType.EXPENSE, BudgetGroup.SAVINGS, "shield")
    val invest = Category(13, "Investasi", TransactionType.EXPENSE, BudgetGroup.SAVINGS, "trending")
    val salary = Category(15, "Gaji", TransactionType.INCOME, null, "work")
    val bonus = Category(16, "Bonus", TransactionType.INCOME, null, "gift")

    val all = listOf(food, transport, rent, bills, fun_, shopping, snacks, emergency, invest, salary, bonus)

    fun Category.percent(value: Long) = copy(limitMode = LimitMode.PERCENT, limitValue = value)

    fun Category.amount(value: Long) = copy(limitMode = LimitMode.AMOUNT, limitValue = value)

    private var nextId = 1L

    fun txn(category: Category, amount: Long, date: LocalDate, note: String = ""): TransactionWithCategory {
        val id = nextId++
        return TransactionWithCategory(
            Transaction(
                id = id,
                type = category.type,
                amount = amount,
                categoryId = category.id,
                note = note,
                date = date,
                createdAt = id,
            ),
            category,
        )
    }
}
