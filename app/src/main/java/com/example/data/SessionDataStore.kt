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

    private fun keyForUid(uid: String) = stringPreferencesKey("active_customer_mobile_$uid")

    fun observeActiveMobile(uid: String): Flow<String?> =
        dataStore.data.map { prefs -> prefs[keyForUid(uid)]?.takeIf { it.isNotBlank() } }

    suspend fun saveActiveMobile(uid: String, mobile: String) {
        dataStore.edit { prefs ->
            prefs[keyForUid(uid)] = mobile
        }
    }

    suspend fun clearActiveMobile(uid: String) {
        dataStore.edit { prefs ->
            prefs.remove(keyForUid(uid))
        }
    }
}
