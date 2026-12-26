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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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
        val strings = stringsFor(language)
        val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - task.createdAt).coerceAtLeast(0L))
        return postTaskNotification(
            context = context,
            task = task,
            notificationId = task.id.toInt(),
            smallIconRes = R.drawable.ic_hourglass_rounded,
            title = strings.notifOverdueTitle(ageDays),
            includeSnooze = true,
            language = language
        )
    }

    fun showDeadlineReminderNotification(
        context: Context,
        task: NoteEntity,
        nowMs: Long,
        language: AppLanguage = AppLanguage.EN
    ): Boolean {
        val dueAt = task.dueAt ?: return false
        val strings = stringsFor(language)
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val dueDate = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate()
        val notifTitle = if (!dueDate.isAfter(today)) {
            strings.notifDeadlineTodayTitle
        } else {
            strings.notifDeadlineTomorrowTitle
        }
        return postTaskNotification(
            context = context,
            task = task,
            notificationId = task.id.toInt() + DEADLINE_NOTIF_OFFSET,
            smallIconRes = R.drawable.ic_calendar_rounded,
            title = notifTitle,
            includeSnooze = false,
            language = language
        )
    }

    private fun postTaskNotification(
        context: Context,
        task: NoteEntity,
        notificationId: Int,
        smallIconRes: Int,
        title: String,
        includeSnooze: Boolean,
        language: AppLanguage
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val strings = stringsFor(language)
        ensureChannel(context, language)

        val taskTitle = task.title.ifBlank { task.content.ifBlank { strings.notifFallbackTask } }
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

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(title)
            .setContentText(taskTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(taskTitle))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .addAction(0, strings.markDone, completeIntent)

        if (includeSnooze) {
            val snoozeIntent = actionPendingIntent(
                context = context,
                action = ACTION_SNOOZE_TASK,
                taskId = task.id,
                requestCode = notificationId * 10 + 2
            )
            builder.addAction(0, strings.snooze3Days, snoozeIntent)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelTaskNotification(context: Context, taskId: Long) {
        val manager = NotificationManagerCompat.from(context.applicationContext)
        manager.cancel(taskId.toInt())
        manager.cancel(taskId.toInt() + DEADLINE_NOTIF_OFFSET)
    }

    private const val DEADLINE_NOTIF_OFFSET = 1_000_000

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
