package com.stash.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.stash.app.StashApp
import com.stash.app.data.repository.StashRepository
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class OverdueCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as StashApp).container.repository
        val profile = repository.profileFlow.first()
        if (!profile.notificationsEnabled || !NotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val nowMs = System.currentTimeMillis()
        val overdueTasks = repository.getUnnotifiedOverdueTasks(nowMs)
        overdueTasks.forEach { task ->
            val posted = NotificationHelper.showOverdueTaskNotification(
                context = applicationContext,
                task = task,
                nowMs = nowMs,
                language = profile.language
            )
            if (posted) {
                repository.markOverdueNotified(task.id)
            }
        }

        val tomorrowEndMs = StashRepository.endOfLocalDayMillis(LocalDate.now().plusDays(1))
        val deadlineTasks = repository.getUnnotifiedDeadlineTasks(
            nowMs = nowMs,
            reminderCutoffMs = tomorrowEndMs
        )
        deadlineTasks.forEach { task ->
            val posted = NotificationHelper.showDeadlineReminderNotification(
                context = applicationContext,
                task = task,
                nowMs = nowMs,
                language = profile.language
            )
            if (posted) {
                repository.markDeadlineNotified(task.id)
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "stash_overdue_check"

        fun calculateInitialDelayMinutes(
            targetHour: Int,
            now: LocalDateTime = LocalDateTime.now()
        ): Long {
            val normalizedHour = targetHour.coerceIn(0, 23)
            var nextRun = now.withHour(normalizedHour).withMinute(0).withSecond(0).withNano(0)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            return Duration.between(now, nextRun).toMinutes().coerceAtLeast(1L)
        }

        fun schedulePeriodic(
            context: Context,
            targetHour: Int = 9,
            policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.KEEP
        ) {
            val delayMinutes = calculateInitialDelayMinutes(targetHour)
            val request = PeriodicWorkRequestBuilder<OverdueCheckWorker>(12, TimeUnit.HOURS)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                policy,
                request
            )
        }

        fun updateSchedule(context: Context, enabled: Boolean, targetHour: Int) {
            val manager = WorkManager.getInstance(context.applicationContext)
            if (!enabled) {
                manager.cancelUniqueWork(UNIQUE_WORK_NAME)
            } else {
                schedulePeriodic(context, targetHour, ExistingPeriodicWorkPolicy.UPDATE)
            }
        }
    }
}
