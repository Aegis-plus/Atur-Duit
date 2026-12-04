package com.aegisplus.aturduit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aegisplus.aturduit.domain.Allocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {
    val allocation: Flow<Allocation> = dataStore.data.map { prefs ->
        val default = Allocation()
        Allocation(
            needs = prefs[NEEDS] ?: default.needs,
            wants = prefs[WANTS] ?: default.wants,
            savings = prefs[SAVINGS] ?: default.savings,
        )
    }

    suspend fun setAllocation(allocation: Allocation) {
        require(allocation.isValid) { "Persentase alokasi harus berjumlah 100" }
        dataStore.edit { prefs ->
            prefs[NEEDS] = allocation.needs
            prefs[WANTS] = allocation.wants
            prefs[SAVINGS] = allocation.savings
        }
    }

    private companion object {
        val NEEDS = intPreferencesKey("alloc_needs")
        val WANTS = intPreferencesKey("alloc_wants")
        val SAVINGS = intPreferencesKey("alloc_savings")
    }
}
