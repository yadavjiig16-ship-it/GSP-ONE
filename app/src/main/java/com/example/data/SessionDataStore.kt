package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.gspMartDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gsp_mart_customer_session"
)

class SessionDataStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.gspMartDataStore
    private val fastPrefs = appContext.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)

    private val activeMobileKey = stringPreferencesKey(KEY_ACTIVE_MOBILE)

    fun readCachedMobile(): String? = try {
        fastPrefs.getString(KEY_ACTIVE_MOBILE, null)?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Failed reading cached session mobile", e)
        null
    }

    fun observeActiveMobile(): Flow<String?> =
        dataStore.data
            .catch { error ->
                if (error is IOException) {
                    Log.w(TAG, "DataStore IOException reading session; falling back to empty", error)
                    emit(emptyPreferences())
                } else {
                    Log.w(TAG, "Unexpected error reading session; falling back to empty", error)
                    emit(emptyPreferences())
                }
            }
            .map { prefs ->
                prefs[activeMobileKey]?.takeIf { it.isNotBlank() } ?: readCachedMobile()
            }

    suspend fun saveActiveMobile(mobile: String) {
        fastPrefs.edit().putString(KEY_ACTIVE_MOBILE, mobile).apply()
        runCatching {
            dataStore.edit { prefs ->
                prefs[activeMobileKey] = mobile
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed writing session to DataStore", err)
        }
    }

    suspend fun clearActiveMobile() {
        fastPrefs.edit().remove(KEY_ACTIVE_MOBILE).apply()
        runCatching {
            dataStore.edit { prefs ->
                prefs.remove(activeMobileKey)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed clearing session in DataStore", err)
        }
    }

    private companion object {
        const val TAG = "SessionDataStore"
        const val FAST_PREFS_NAME = "gsp_mart_session_fast"
        const val KEY_ACTIVE_MOBILE = "active_customer_mobile"
    }
}
