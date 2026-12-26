package com.stash.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.profileDataStore by preferencesDataStore(name = "stash_profile")

enum class AppThemeMode(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromStorage(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == raw } ?: LIGHT
    }
}

enum class AppLanguage(val storageKey: String, val locale: Locale) {
    EN("en", Locale.ENGLISH),
    ID("id", Locale.forLanguageTag("id-ID"));

    companion object {
        fun fromStorage(raw: String?): AppLanguage =
            entries.firstOrNull { it.storageKey == raw } ?: EN
    }
}

data class UserProfile(
    val name: String = "User",
    val avatarPath: String? = null,
    val notificationsEnabled: Boolean = true,
    val notificationHour: Int = 9,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val language: AppLanguage = AppLanguage.EN
)

class ProfilePreferences(context: Context) {
    private val dataStore = context.applicationContext.profileDataStore

    val profileFlow: Flow<UserProfile> = dataStore.data.map { prefs ->
        UserProfile(
            name = prefs[KEY_NAME]?.takeIf { it.isNotBlank() } ?: "User",
            avatarPath = prefs[KEY_AVATAR_PATH],
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
            notificationHour = prefs[KEY_NOTIFICATION_HOUR] ?: 9,
            themeMode = AppThemeMode.fromStorage(prefs[KEY_THEME_MODE]),
            language = AppLanguage.fromStorage(prefs[KEY_LANGUAGE])
        )
    }

    suspend fun updateName(name: String) {
        dataStore.edit { prefs ->
            prefs[KEY_NAME] = name.trim().ifEmpty { "User" }
        }
    }

    suspend fun updateAvatarPath(path: String?) {
        dataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(KEY_AVATAR_PATH)
            } else {
                prefs[KEY_AVATAR_PATH] = path
            }
        }
    }

    suspend fun updateNotificationSettings(enabled: Boolean, hour: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
            prefs[KEY_NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
        }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageKey
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.storageKey
        }
    }

    private companion object {
        val KEY_NAME = stringPreferencesKey("user_name")
        val KEY_AVATAR_PATH = stringPreferencesKey("avatar_path")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("overdue_notifications_enabled")
        val KEY_NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
    }
}
