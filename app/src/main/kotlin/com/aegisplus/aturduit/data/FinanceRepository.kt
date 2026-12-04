package com.aegisplus.aturduit.data

import com.aegisplus.aturduit.data.db.CategoryDao
import com.aegisplus.aturduit.data.db.TransactionDao
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow

class FinanceRepository(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
) {
    val categories: Flow<List<Category>> = categoryDao.observeAll()

    /** Terbaru dulu. */
    fun transactionsBetween(from: LocalDate, to: LocalDate): Flow<List<TransactionWithCategory>> =
        transactionDao.observeBetween(from, to)

    fun transactionsIn(month: YearMonth): Flow<List<TransactionWithCategory>> =
        transactionsBetween(month.atDay(1), month.atEndOfMonth())

    /** Sisa uang dari semua bulan sebelum [month]; bisa minus. */
    fun balanceBefore(month: YearMonth): Flow<Long> = transactionDao.observeBalanceBefore(month.atDay(1))

    suspend fun getTransaction(id: Long): Transaction? = transactionDao.getById(id)

    suspend fun saveTransaction(transaction: Transaction) {
        transactionDao.upsert(transaction)
    }

    suspend fun deleteTransaction(id: Long) = transactionDao.deleteById(id)

    suspend fun saveCategory(category: Category) {
        categoryDao.upsert(category)
    }

    /**
     * Menghapus kategori jika tidak dipakai transaksi mana pun.
     * @return jumlah transaksi yang masih memakainya; 0 berarti kategori terhapus.
     */
    suspend fun deleteCategory(category: Category): Int {
        val inUse = transactionDao.countByCategory(category.id)
        if (inUse == 0) categoryDao.delete(category)
        return inUse
    }
}
