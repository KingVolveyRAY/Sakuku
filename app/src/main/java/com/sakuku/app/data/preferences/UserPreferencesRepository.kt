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

enum class WeatherMood(val label: String) {
    AUTO("Otomatis"),
    CLEAR("Cerah"),
    WINDY("Berangin"),
    RAINY("Hujan"),
    CLOUDY("Berawan")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val privacyBlurEnabled: Boolean = false,
    val paydayStartDay: Int = 1,
    val biometricLockEnabled: Boolean = false,
    val lastWalletId: String? = null,
    val displayName: String = "Pengguna SakuKu",
    val profileRole: String = "Keuangan & Jadwal Pribadi",
    val showIndonesianHolidays: Boolean = true,
    val dynamicIslandEnabled: Boolean = true,
    val weatherMood: WeatherMood = WeatherMood.AUTO,
    val compactMode: Boolean = false
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sakuku_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRIVACY_BLUR = booleanPreferencesKey("privacy_blur")
        val PAYDAY_START_DAY = intPreferencesKey("payday_start_day")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val LAST_WALLET_ID = stringPreferencesKey("last_wallet_id")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val PROFILE_ROLE = stringPreferencesKey("profile_role")
        val SHOW_HOLIDAYS = booleanPreferencesKey("show_indonesian_holidays")
        val DYNAMIC_ISLAND = booleanPreferencesKey("dynamic_island_enabled")
        val WEATHER_MOOD = stringPreferencesKey("weather_mood")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val mode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
        val weather = runCatching {
            WeatherMood.valueOf(prefs[Keys.WEATHER_MOOD] ?: WeatherMood.AUTO.name)
        }.getOrDefault(WeatherMood.AUTO)

        UserPreferences(
            themeMode = mode,
            privacyBlurEnabled = prefs[Keys.PRIVACY_BLUR] ?: false,
            paydayStartDay = PaydayCycle.clampPaydayStartDay(prefs[Keys.PAYDAY_START_DAY] ?: 1),
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lastWalletId = prefs[Keys.LAST_WALLET_ID],
            displayName = prefs[Keys.DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Pengguna SakuKu",
            profileRole = prefs[Keys.PROFILE_ROLE]?.takeIf { it.isNotBlank() } ?: "Keuangan & Jadwal Pribadi",
            showIndonesianHolidays = prefs[Keys.SHOW_HOLIDAYS] ?: true,
            dynamicIslandEnabled = prefs[Keys.DYNAMIC_ISLAND] ?: true,
            weatherMood = weather,
            compactMode = prefs[Keys.COMPACT_MODE] ?: false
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

    suspend fun setProfile(displayName: String, role: String) {
        context.dataStore.edit {
            it[Keys.DISPLAY_NAME] = displayName.trim().take(40).ifEmpty { "Pengguna SakuKu" }
            it[Keys.PROFILE_ROLE] = role.trim().take(48).ifEmpty { "Keuangan & Jadwal Pribadi" }
        }
    }

    suspend fun setShowIndonesianHolidays(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HOLIDAYS] = enabled }
    }

    suspend fun setDynamicIslandEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND] = enabled }
    }

    suspend fun setWeatherMood(mood: WeatherMood) {
        context.dataStore.edit { it[Keys.WEATHER_MOOD] = mood.name }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }
}
