package com.aegisplus.aturduit.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.Transaction
import com.aegisplus.aturduit.data.TransactionWithCategory
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction as RoomTransaction

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id")
    fun observeAll(): Flow<List<Category>>

    @Upsert
    suspend fun upsert(category: Category): Long

    @Delete
    suspend fun delete(category: Category)
}

@Dao
interface TransactionDao {
    @RoomTransaction
    @Query(
        "SELECT * FROM transactions WHERE date BETWEEN :from AND :to " +
            "ORDER BY date DESC, created_at DESC, id DESC",
    )
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TransactionWithCategory>>

    /** Pemasukan dikurangi semua uang keluar sebelum [before]: sisa yang terbawa ke bulan berikutnya. */
    @Query(
        "SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END), 0) " +
            "FROM transactions WHERE date < :before",
    )
    fun observeBalanceBefore(before: LocalDate): Flow<Long>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): Transaction?

    @Query("SELECT COUNT(*) FROM transactions WHERE category_id = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Upsert
    suspend fun upsert(transaction: Transaction): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
