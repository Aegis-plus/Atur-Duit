package com.aegisplus.aturduit.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.DefaultCategories
import com.aegisplus.aturduit.data.Transaction
import java.time.LocalDate

@Database(
    entities = [Category::class, Transaction::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        // v2: anggaran per kategori (limit_mode, limit_value).
        AutoMigration(from = 1, to = 2),
    ],
)
@TypeConverters(Converters::class)
abstract class AturDuitDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        fun build(context: Context): AturDuitDatabase =
            Room.databaseBuilder(context, AturDuitDatabase::class.java, "atur_duit.db")
                .addCallback(SeedDefaultCategories)
                .build()
    }
}

class Converters {
    @TypeConverter
    fun toEpochDay(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun fromEpochDay(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}

private object SeedDefaultCategories : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        DefaultCategories.all.forEach { category ->
            db.execSQL(
                "INSERT INTO categories (name, type, budget_group, icon_key) VALUES (?, ?, ?, ?)",
                arrayOf(category.name, category.type.name, category.group?.name, category.iconKey),
            )
        }
    }
}
