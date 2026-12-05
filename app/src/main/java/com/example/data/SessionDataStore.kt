package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gspMartDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gsp_mart_customer_session"
)

class SessionDataStore(context: Context) {
    private val dataStore = context.applicationContext.gspMartDataStore

    private val activeMobileKey = stringPreferencesKey("active_customer_mobile")

    fun observeActiveMobile(): Flow<String?> =
        dataStore.data.map { prefs -> prefs[activeMobileKey]?.takeIf { it.isNotBlank() } }

    suspend fun saveActiveMobile(mobile: String) {
        dataStore.edit { prefs ->
            prefs[activeMobileKey] = mobile
        }
    }

    suspend fun clearActiveMobile() {
        dataStore.edit { prefs ->
            prefs.remove(activeMobileKey)
        }
    }
}
