package com.stash.app

import android.app.Application
import android.content.Context
import com.stash.app.data.local.AppDatabase
import com.stash.app.data.media.MediaStorageHelper
import com.stash.app.data.prefs.ProfilePreferences
import com.stash.app.data.repository.StashRepository
import com.stash.app.widget.TasksWidget
import com.stash.app.worker.NotificationHelper
import com.stash.app.worker.OverdueCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val openNotesOnShareSignal: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val openTaskCaptureSignal: MutableStateFlow<Boolean> = MutableStateFlow(false)

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val mediaStorageHelper: MediaStorageHelper by lazy { MediaStorageHelper(appContext) }
    val profilePreferences: ProfilePreferences by lazy { ProfilePreferences(appContext) }

    val repository: StashRepository by lazy {
        StashRepository(
            noteDao = database.noteDao(),
            categoryDao = database.categoryDao(),
            mediaHelper = mediaStorageHelper,
            profilePrefs = profilePreferences,
            // Suspend until widget update completes so broadcast receivers keep process alive via goAsync.
            onTasksChanged = { TasksWidget.refreshAll(appContext) },
            onTaskSettled = { taskId -> NotificationHelper.cancelTaskNotification(appContext, taskId) },
            onNotificationSettingsChanged = { enabled, hour ->
                OverdueCheckWorker.updateSchedule(appContext, enabled, hour)
            }
        )
    }
}

class StashApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannel(this)
        container.appScope.launch {
            val profile = container.repository.profileFlow.first()
            NotificationHelper.ensureChannel(this@StashApp, profile.language)
            if (profile.notificationsEnabled) {
                OverdueCheckWorker.schedulePeriodic(this@StashApp, targetHour = profile.notificationHour)
            }
        }
    }
}
