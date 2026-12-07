package com.sakuku.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sakuku.app.domain.PaydayCycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val privacyBlurEnabled: Boolean = false,
    val paydayStartDay: Int = 1,
    val biometricLockEnabled: Boolean = false,
    val lastWalletId: String? = null
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sakuku_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRIVACY_BLUR = booleanPreferencesKey("privacy_blur")
        val PAYDAY_START_DAY = intPreferencesKey("payday_start_day")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val LAST_WALLET_ID = stringPreferencesKey("last_wallet_id")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val mode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        UserPreferences(
            themeMode = mode,
            privacyBlurEnabled = prefs[Keys.PRIVACY_BLUR] ?: false,
            paydayStartDay = PaydayCycle.clampPaydayStartDay(prefs[Keys.PAYDAY_START_DAY] ?: 1),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lastWalletId = prefs[Keys.LAST_WALLET_ID]
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPrivacyBlur(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_BLUR] = enabled }
    }

    suspend fun setPaydayStartDay(day: Int) {
        context.dataStore.edit { it[Keys.PAYDAY_START_DAY] = PaydayCycle.clampPaydayStartDay(day) }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLastWalletId(walletId: String) {
        context.dataStore.edit { it[Keys.LAST_WALLET_ID] = walletId }
    }
}
