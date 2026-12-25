package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "smart_hisab_prefs")

data class SessionPrefs(
    val language: AppLanguage = AppLanguage.BENGALI,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activeUserId: String? = null,
    val rememberLogin: Boolean = true,
    val activeShopId: String? = null,
    val biometricEnabled: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val REMEMBER_LOGIN = booleanPreferencesKey("remember_login")
        val ACTIVE_SHOP_ID = stringPreferencesKey("active_shop_id")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    val prefsFlow: Flow<SessionPrefs> = context.dataStore.data.map { prefs ->
        SessionPrefs(
            language = if (prefs[Keys.LANGUAGE] == "en") AppLanguage.ENGLISH else AppLanguage.BENGALI,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            rememberLogin = prefs[Keys.REMEMBER_LOGIN] ?: true,
            activeShopId = prefs[Keys.ACTIVE_SHOP_ID],
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false
        )
    }

    suspend fun getSnapshot(): SessionPrefs = prefsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun saveSession(userId: String, rememberLogin: Boolean) {
        context.dataStore.edit {
            it[Keys.REMEMBER_LOGIN] = rememberLogin
            if (rememberLogin) {
                it[Keys.ACTIVE_USER_ID] = userId
            } else {
                it.remove(Keys.ACTIVE_USER_ID)
            }
        }
    }

    suspend fun setActiveShopId(shopId: String?) {
        context.dataStore.edit {
            if (shopId == null) it.remove(Keys.ACTIVE_SHOP_ID)
            else it[Keys.ACTIVE_SHOP_ID] = shopId
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.ACTIVE_USER_ID)
            it.remove(Keys.ACTIVE_SHOP_ID)
        }
    }
}
