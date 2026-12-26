package com.stash.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.stash.app.StashApp

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[TASK_ID_KEY] ?: return
        val targetCompleted = parameters[TARGET_COMPLETED_KEY] ?: true
        val repository = (context.applicationContext as StashApp).container.repository
        TasksWidget.bumpClock()
        repository.toggleTaskCompleted(taskId, completed = targetCompleted)
        runCatching { TasksWidget().update(context.applicationContext, glanceId) }
    }

    companion object {
        val TASK_ID_KEY = ActionParameters.Key<Long>("task_id")
        val TARGET_COMPLETED_KEY = ActionParameters.Key<Boolean>("target_completed")
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        TasksWidget.bumpClock()
        runCatching { TasksWidget().update(context.applicationContext, glanceId) }
        TasksWidget.refreshAll(context)
    }
}
