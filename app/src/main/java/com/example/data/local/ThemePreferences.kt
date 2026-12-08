package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mensagem_prefs")

data class LocalAppearancePrefs(
    val themePreset: String = "dark_cyan",
    val accentColorHex: String = "#16B8F4",
    val wallpaperId: String = "network_glow",
    val textScale: Float = 1.0f,
    val notificationSound: String = "Ciano Cristal",
    val pinLockEnabled: Boolean = false,
    val pinCode: String = ""
)

class ThemePreferences(private val context: Context) {
    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val TEXT_SCALE = doublePreferencesKey("text_scale")
        val NOTIFICATION_SOUND = stringPreferencesKey("notification_sound")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
    }

    val preferencesFlow: Flow<LocalAppearancePrefs> = context.dataStore.data.map { prefs ->
        LocalAppearancePrefs(
            themePreset = prefs[Keys.THEME_PRESET] ?: "dark_cyan",
            accentColorHex = prefs[Keys.ACCENT_COLOR] ?: "#16B8F4",
            wallpaperId = prefs[Keys.WALLPAPER_ID] ?: "network_glow",
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0).toFloat(),
            notificationSound = prefs[Keys.NOTIFICATION_SOUND] ?: "Ciano Cristal",
            pinLockEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinCode = prefs[Keys.PIN_CODE] ?: ""
        )
    }

    suspend fun saveAppearance(
        themePreset: String,
        accentColorHex: String,
        wallpaperId: String,
        textScale: Float,
        notificationSound: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = themePreset
            prefs[Keys.ACCENT_COLOR] = accentColorHex
            prefs[Keys.WALLPAPER_ID] = wallpaperId
            prefs[Keys.TEXT_SCALE] = textScale.toDouble()
            prefs[Keys.NOTIFICATION_SOUND] = notificationSound
        }
    }

    suspend fun savePinLock(enabled: Boolean, pinCode: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = enabled
            prefs[Keys.PIN_CODE] = pinCode
        }
    }
}
