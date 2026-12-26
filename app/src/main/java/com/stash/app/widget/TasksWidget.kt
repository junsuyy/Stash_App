package com.stash.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.stash.app.MainActivity
import com.stash.app.R
import com.stash.app.StashApp
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.heatmapColorForCount
import com.stash.app.ui.theme.StashColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as StashApp).container.repository
        val today = LocalDate.now()
        val since7dMs = today
            .minusDays(6)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val pendingTasks = repository.getPendingTasksForWidget(limit = 4)
        val timestamps = repository.getCompletedTimestampsSince(since7dMs)
        val dailyCounts = StashRepository.bucketCompletionsByDay(timestamps)
        val nowMs = System.currentTimeMillis()

        provideContent {
            TasksWidgetContent(
                pendingTasks = pendingTasks,
                dailyCounts = dailyCounts,
                today = today,
                nowMs = nowMs
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            withContext(Dispatchers.IO) {
                runCatching { TasksWidget().updateAll(context.applicationContext) }
            }
        }
    }
}

@Composable
private fun TasksWidgetContent(
    pendingTasks: List<NoteWithDetails>,
    dailyCounts: Map<LocalDate, Int>,
    today: LocalDate,
    nowMs: Long
) {
    val widgetBg = Color(0xEBFFFFFF)
    val openAppAction = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(ColorProvider(widgetBg))
            .clickable(openAppAction)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stash",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(StashColors.TextPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = "Tasks",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(StashColors.AccentPrimary),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                for (offset in 6 downTo 0) {
                    val date = today.minusDays(offset.toLong())
                    val count = dailyCounts[date] ?: 0
                    Box(
                        modifier = GlanceModifier
                            .size(9.dp)
                            .cornerRadius(3.dp)
                            .background(ColorProvider(heatmapColorForCount(count)))
                    ) {}
                    if (offset > 0) {
                        Spacer(modifier = GlanceModifier.width(2.dp))
                    }
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .cornerRadius(8.dp)
                        .background(ColorProvider(StashColors.AccentSoftBg))
                        .clickable(actionRunCallback<RefreshWidgetAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_refresh_rounded),
                        contentDescription = "Refresh widget",
                        colorFilter = ColorFilter.tint(ColorProvider(StashColors.AccentPrimary)),
                        modifier = GlanceModifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (pendingTasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(12.dp)
                    .background(ColorProvider(StashColors.SurfaceMuted))
                    .padding(12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(StashColors.AccentSoftBg)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_check_circle_rounded),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(ColorProvider(StashColors.AccentPrimary)),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(
                        text = "Semua task selesai. Ketuk untuk tambah task.",
                        style = TextStyle(
                            color = ColorProvider(StashColors.TextSecondaryOnAmbient),
                            fontSize = 12.sp
                        )
                    )
                }
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                pendingTasks.forEachIndexed { index, item ->
                    WidgetTaskRow(
                        item = item,
                        nowMs = nowMs,
                        onOpenApp = openAppAction
                    )
                    if (index < pendingTasks.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTaskRow(
    item: NoteWithDetails,
    nowMs: Long,
    onOpenApp: androidx.glance.action.Action
) {
    val note = item.note
    val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - note.createdAt).coerceAtLeast(0L))
    val ageLabel = if (ageDays >= 7) "${ageDays}d+" else "${ageDays}d"
    val ageColor = when {
        ageDays >= 7 -> StashColors.StatusOverdueText
        ageDays >= 5 -> StashColors.StatusWarningText
        else -> StashColors.TextSecondaryOnAmbient
    }

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(10.dp)
            .background(ColorProvider(StashColors.SurfaceMuted))
            .clickable(onOpenApp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 18.dp squircle rendered with nested Box because Glance has no BorderStroke modifier.
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .clickable(
                    actionRunCallback<ToggleTaskAction>(
                        actionParametersOf(ToggleTaskAction.TASK_ID_KEY to note.id)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .size(18.dp)
                    .cornerRadius(6.dp)
                    .background(ColorProvider(StashColors.AccentPrimary)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(15.dp)
                        .cornerRadius(5.dp)
                        .background(ColorProvider(Color.White))
                ) {}
            }
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        if (item.category != null) {
            Box(
                modifier = GlanceModifier
                    .size(6.dp)
                    .cornerRadius(99.dp)
                    .background(ColorProvider(Color(item.category.colorHex)))
            ) {}
            Spacer(modifier = GlanceModifier.width(6.dp))
        }

        Text(
            text = note.title.ifBlank { note.content },
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(StashColors.TextPrimary),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.defaultWeight()
        )

        Spacer(modifier = GlanceModifier.width(6.dp))

        Text(
            text = ageLabel,
            style = TextStyle(
                color = ColorProvider(ageColor),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
