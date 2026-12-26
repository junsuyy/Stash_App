package com.stash.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.stash.app.MainActivity
import com.stash.app.R
import com.stash.app.StashApp
import com.stash.app.data.local.NoteEntity
import com.stash.app.data.prefs.AppLanguage
import com.stash.app.ui.theme.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_ID = "stash_overdue_tasks"
    const val ACTION_COMPLETE_TASK = "com.stash.app.action.COMPLETE_TASK"
    const val ACTION_SNOOZE_TASK = "com.stash.app.action.SNOOZE_TASK"
    const val EXTRA_TASK_ID = "extra_task_id"

    fun ensureChannel(context: Context, language: AppLanguage = AppLanguage.EN) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val strings = stringsFor(language)

        val channel = NotificationChannel(
            CHANNEL_ID,
            strings.notifChannelName,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = strings.notifChannelDesc
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showOverdueTaskNotification(
        context: Context,
        task: NoteEntity,
        nowMs: Long,
        language: AppLanguage = AppLanguage.EN
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val strings = stringsFor(language)
        ensureChannel(context, language)

        val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - task.createdAt).coerceAtLeast(0L))
        val taskTitle = task.title.ifBlank { task.content.ifBlank { strings.notifFallbackTask } }
        val notificationId = task.id.toInt()

        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = actionPendingIntent(
            context = context,
            action = ACTION_COMPLETE_TASK,
            taskId = task.id,
            requestCode = notificationId * 10 + 1
        )

        val snoozeIntent = actionPendingIntent(
            context = context,
            action = ACTION_SNOOZE_TASK,
            taskId = task.id,
            requestCode = notificationId * 10 + 2
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hourglass_rounded)
            .setContentTitle(strings.notifOverdueTitle(ageDays))
            .setContentText(taskTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(taskTitle))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, strings.markDone, completeIntent)
            .addAction(0, strings.snooze3Days, snoozeIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelTaskNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context.applicationContext).cancel(taskId.toInt())
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        taskId: Long,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val action = intent.action ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as StashApp

        app.container.appScope.launch(Dispatchers.IO) {
            try {
                val repository = app.container.repository
                when (action) {
                    NotificationHelper.ACTION_COMPLETE_TASK -> {
                        repository.toggleTaskCompleted(taskId, completed = true)
                    }
                    NotificationHelper.ACTION_SNOOZE_TASK -> {
                        repository.snoozeTaskThreeDays(taskId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
