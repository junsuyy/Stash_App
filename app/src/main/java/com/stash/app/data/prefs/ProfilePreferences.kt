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
    private val quickCache = context.applicationContext.getSharedPreferences(
        "stash_ui_cache",
        Context.MODE_PRIVATE
    )

    fun readQuickSnapshot(): UserProfile = UserProfile(
        themeMode = AppThemeMode.fromStorage(quickCache.getString(CACHE_THEME_MODE, null)),
        language = AppLanguage.fromStorage(quickCache.getString(CACHE_LANGUAGE, null))
    )

    val profileFlow: Flow<UserProfile> = dataStore.data.map { prefs ->
        val themeMode = AppThemeMode.fromStorage(prefs[KEY_THEME_MODE])
        val language = AppLanguage.fromStorage(prefs[KEY_LANGUAGE])
        if (quickCache.getString(CACHE_THEME_MODE, null) != themeMode.storageKey ||
            quickCache.getString(CACHE_LANGUAGE, null) != language.storageKey
        ) {
            quickCache.edit()
                .putString(CACHE_THEME_MODE, themeMode.storageKey)
                .putString(CACHE_LANGUAGE, language.storageKey)
                .apply()
        }
        UserProfile(
            name = prefs[KEY_NAME]?.takeIf { it.isNotBlank() } ?: "User",
            avatarPath = prefs[KEY_AVATAR_PATH],
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
            notificationHour = prefs[KEY_NOTIFICATION_HOUR] ?: 9,
            themeMode = themeMode,
            language = language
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
        quickCache.edit().putString(CACHE_THEME_MODE, mode.storageKey).apply()
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageKey
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        quickCache.edit().putString(CACHE_LANGUAGE, language.storageKey).apply()
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.storageKey
        }
    }

    private companion object {
        const val CACHE_THEME_MODE = "theme_mode"
        const val CACHE_LANGUAGE = "app_language"
        val KEY_NAME = stringPreferencesKey("user_name")
        val KEY_AVATAR_PATH = stringPreferencesKey("avatar_path")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("overdue_notifications_enabled")
        val KEY_NOTIFICATION_HOUR = intPreferencesKey("notification_hour")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
    }
}
