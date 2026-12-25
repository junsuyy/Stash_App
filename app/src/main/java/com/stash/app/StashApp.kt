package com.stash.app

import android.app.Application
import android.content.Context
import com.stash.app.data.local.AppDatabase
import com.stash.app.data.media.MediaStorageHelper
import com.stash.app.data.prefs.ProfilePreferences
import com.stash.app.data.repository.StashRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val mediaStorageHelper: MediaStorageHelper by lazy { MediaStorageHelper(appContext) }
    val profilePreferences: ProfilePreferences by lazy { ProfilePreferences(appContext) }

    val repository: StashRepository by lazy {
        StashRepository(
            noteDao = database.noteDao(),
            categoryDao = database.categoryDao(),
            mediaHelper = mediaStorageHelper,
            profilePrefs = profilePreferences
        )
    }
}

class StashApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
