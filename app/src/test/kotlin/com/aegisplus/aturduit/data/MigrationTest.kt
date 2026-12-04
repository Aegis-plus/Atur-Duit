package com.aegisplus.aturduit.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.aegisplus.aturduit.data.db.AturDuitDatabase
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Database versi 1 (sebelum ada anggaran per kategori) yang sudah berisi data harus terbuka
 * sebagai versi terbaru tanpa kehilangan apa pun.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var database: AturDuitDatabase? = null

    @After
    fun close() {
        database?.close()
    }

    @Test
    fun `data versi 1 tetap ada dan kategorinya tanpa batas`() {
        createVersion1Database()

        val db = AturDuitDatabase.build(context).also { database = it }
        runBlocking {
            val categories = db.categoryDao().observeAll().first()
            assertEquals(listOf("Makan & Minum", "Gaji"), categories.map { it.name })
            assertTrue(categories.all { it.limitMode == LimitMode.NONE && it.limitValue == 0L && !it.hasLimit })

            val december = YearMonth.of(2026, 12)
            val transactions = db.transactionDao()
                .observeBetween(december.atDay(1), december.atEndOfMonth())
                .first()
            assertEquals(listOf(250_000L, 8_000_000L), transactions.map { it.transaction.amount })
            assertEquals("Makan siang", transactions.first().transaction.note)

            // Kolom baru bisa diisi dan dibaca.
            db.categoryDao().upsert(categories.first().copy(limitMode = LimitMode.PERCENT, limitValue = 40))
            val food = db.categoryDao().observeAll().first().first()
            assertEquals(LimitMode.PERCENT, food.limitMode)
            assertEquals(40L, food.limitValue)

            // Sisa sebelum Januari 2027 = Rp8.000.000 − Rp250.000.
            assertEquals(7_750_000L, db.transactionDao().observeBalanceBefore(LocalDate.of(2027, 1, 1)).first())
        }
    }

    /** Membuat database persis seperti versi 1 dari skema yang diekspor Room, lalu mengisinya. */
    private fun createVersion1Database() {
        val schema = JSONObject(File(SCHEMA_V1).readText()).getJSONObject("database")
        val file = context.getDatabasePath(DATABASE_NAME)
        file.parentFile?.mkdirs()
        file.delete()

        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))

            db.execSQL(
                "INSERT INTO categories (id, name, type, budget_group, icon_key) VALUES " +
                    "(1, 'Makan & Minum', 'EXPENSE', 'NEEDS', 'restaurant'), " +
                    "(2, 'Gaji', 'INCOME', NULL, 'work')",
            )
            val day = LocalDate.of(2026, 12, 1).toEpochDay()
            db.execSQL(
                "INSERT INTO transactions (type, amount, category_id, note, date, created_at) VALUES " +
                    "('INCOME', 8000000, 2, '', $day, 1), " +
                    "('EXPENSE', 250000, 1, 'Makan siang', ${day + 1}, 2)",
            )
            db.version = 1
        } finally {
            db.close()
        }
    }

    private companion object {
        const val DATABASE_NAME = "atur_duit.db"

        /** Tes unit berjalan dari folder modul `app`. */
        const val SCHEMA_V1 = "schemas/com.aegisplus.aturduit.data.db.AturDuitDatabase/1.json"
    }
}
