package com.stash.app.widget

import android.content.Context
import android.content.res.Configuration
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
import com.stash.app.data.prefs.AppThemeMode
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.heatmapColorForCount
import com.stash.app.ui.theme.StashColorPalette
import com.stash.app.ui.theme.StashDarkPalette
import com.stash.app.ui.theme.StashLightPalette
import com.stash.app.ui.theme.StashStrings
import com.stash.app.ui.theme.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as StashApp).container.repository
        val profile = repository.profileFlow.first()
        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (profile.themeMode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> systemNight
        }
        val palette = if (isDark) StashDarkPalette else StashLightPalette
        val strings = stringsFor(profile.language)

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
                nowMs = nowMs,
                palette = palette,
                strings = strings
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
    nowMs: Long,
    palette: StashColorPalette,
    strings: StashStrings
) {
    val openAppAction = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(ColorProvider(palette.widgetBackground))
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
                        color = ColorProvider(palette.textPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = strings.tabTasks,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(palette.accentPrimary),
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
                            .background(ColorProvider(heatmapColorForCount(count, palette)))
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
                        .background(ColorProvider(palette.accentSoftBg))
                        .clickable(actionRunCallback<RefreshWidgetAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_refresh_rounded),
                        contentDescription = strings.widgetRefreshA11y,
                        colorFilter = ColorFilter.tint(ColorProvider(palette.accentPrimary)),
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
                    .background(ColorProvider(palette.surfaceMuted))
                    .padding(12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .cornerRadius(8.dp)
                            .background(ColorProvider(palette.accentSoftBg)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_check_circle_rounded),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(ColorProvider(palette.accentPrimary)),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(
                        text = strings.widgetAllDone,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondaryOnAmbient),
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
                        palette = palette,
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
    palette: StashColorPalette,
    onOpenApp: androidx.glance.action.Action
) {
    val note = item.note
    val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - note.createdAt).coerceAtLeast(0L))
    val ageLabel = if (ageDays >= 7) "${ageDays}d+" else "${ageDays}d"
    val ageColor = when {
        ageDays >= 7 -> palette.statusOverdueText
        ageDays >= 5 -> palette.statusWarningText
        else -> palette.textSecondaryOnAmbient
    }

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(10.dp)
            .background(ColorProvider(palette.surfaceMuted))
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
                    .background(ColorProvider(palette.accentPrimary)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(15.dp)
                        .cornerRadius(5.dp)
                        .background(ColorProvider(palette.surfaceSolid))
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
                color = ColorProvider(palette.textPrimary),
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
