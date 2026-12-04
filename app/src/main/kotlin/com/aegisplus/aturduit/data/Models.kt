package com.aegisplus.aturduit.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalDate

enum class TransactionType(val label: String) {
    EXPENSE("Pengeluaran"),
    INCOME("Pemasukan"),
}

/** Kelompok kebutuhan: tiap pengeluaran masuk ke salah satunya lewat kategorinya. */
enum class BudgetGroup(val label: String, val hint: String, val defaultPercent: Int) {
    NEEDS("Kebutuhan", "Wajib dipenuhi: makan, tempat tinggal, tagihan", 50),
    WANTS("Keinginan", "Bisa ditunda: hiburan, belanja, jajan", 30),
    SAVINGS("Tabungan", "Disisihkan: dana darurat, investasi", 20),
}

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    /** Hanya untuk kategori pengeluaran; null untuk pemasukan. */
    @ColumnInfo(name = "budget_group") val group: BudgetGroup?,
    @ColumnInfo(name = "icon_key") val iconKey: String,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("category_id"), Index("date")],
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    /** Rupiah utuh, selalu positif. */
    val amount: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val note: String = "",
    val date: LocalDate,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

data class TransactionWithCategory(
    @Embedded val transaction: Transaction,
    @Relation(parentColumn = "category_id", entityColumn = "id") val category: Category,
) {
    val isIncome: Boolean get() = transaction.type == TransactionType.INCOME

    /** Kelompok pengeluaran ini; pemasukan tidak punya kelompok. */
    val group: BudgetGroup?
        get() = if (isIncome) null else category.group ?: BudgetGroup.NEEDS
}
