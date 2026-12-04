package com.aegisplus.aturduit

import android.app.Application
import android.content.Context
import com.aegisplus.aturduit.data.FinanceRepository
import com.aegisplus.aturduit.data.SettingsRepository
import com.aegisplus.aturduit.data.db.AturDuitDatabase
import com.aegisplus.aturduit.data.settingsDataStore
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow

class AturDuitApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/** Dependensi yang dipakai bersama oleh semua ViewModel. */
class AppContainer(context: Context) {
    private val database by lazy { AturDuitDatabase.build(context) }

    val financeRepository by lazy {
        FinanceRepository(database.categoryDao(), database.transactionDao())
    }
    val settingsRepository by lazy { SettingsRepository(context.settingsDataStore) }

    /** Bulan yang sedang dilihat; sama di tab Beranda, Transaksi, dan Analisis. */
    val selectedMonth = MutableStateFlow(YearMonth.now())
}
