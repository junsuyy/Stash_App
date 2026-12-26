package com.stash.app.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity as actionStartIntentActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextDecoration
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

class TasksWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as StashApp).container.repository
        val initialProfile = repository.profileFlow.first()
        val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val today = LocalDate.now()
        val since7dMs = today
            .minusDays(6)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val initialNowMs = System.currentTimeMillis()
        widgetClockMsFlow.value = initialNowMs
        val initialTasks = repository.observeTasks().first()
        val initialTimestamps = repository.getCompletedTimestampsSince(since7dMs)

        val openTaskIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_TASK_CAPTURE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            // Observe Flows inside provideContent so active Glance sessions recompose immediately on DB changes.
            val profile by repository.profileFlow.collectAsState(initial = initialProfile)
            val allTasks by repository.observeTasks().collectAsState(initial = initialTasks)
            val timestamps by repository.observeCompletedTimestamps(since7dMs).collectAsState(initial = initialTimestamps)
            val nowMs by widgetClockMsFlow.collectAsState()

            val isDark = when (profile.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemNight
            }
            val palette = if (isDark) StashDarkPalette else StashLightPalette
            val strings = stringsFor(profile.language)
            val (activeTasks, recentCompleted) = StashRepository.partitionTasksWithHold(
                tasks = allTasks,
                heldBuckets = emptyMap(),
                nowMs = nowMs
            )
            val dailyCounts = StashRepository.bucketCompletionsByDay(timestamps)

            TasksWidgetContent(
                activeTasks = activeTasks,
                recentCompleted = recentCompleted,
                dailyCounts = dailyCounts,
                today = today,
                nowMs = nowMs,
                palette = palette,
                strings = strings,
                openTaskAction = actionStartIntentActivity(openTaskIntent)
            )
        }
    }

    companion object {
        private val widgetClockMsFlow = MutableStateFlow(System.currentTimeMillis())

        fun bumpClock() {
            widgetClockMsFlow.value = System.currentTimeMillis()
        }

        suspend fun refreshAll(context: Context) {
            bumpClock()
            withContext(Dispatchers.IO) {
                runCatching { TasksWidget().updateAll(context.applicationContext) }
            }
        }
    }
}

@Composable
private fun TasksWidgetContent(
    activeTasks: List<NoteWithDetails>,
    recentCompleted: List<NoteWithDetails>,
    dailyCounts: Map<LocalDate, Int>,
    today: LocalDate,
    nowMs: Long,
    palette: StashColorPalette,
    strings: StashStrings,
    openTaskAction: Action
) {
    val openAppAction = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(ColorProvider(palette.widgetBackground))
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(openAppAction),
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

            // Keep <= 3 children in this Row so Glance never drops the trailing Refresh button.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .cornerRadius(8.dp)
                        .background(ColorProvider(palette.accentSoftBg))
                        .clickable(openTaskAction),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_plus_rounded),
                        contentDescription = strings.addTaskCta,
                        colorFilter = ColorFilter.tint(ColorProvider(palette.accentPrimary)),
                        modifier = GlanceModifier.size(15.dp)
                    )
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

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "7d",
                style = TextStyle(
                    color = ColorProvider(palette.textSecondaryOnAmbient),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            // 7 boxes only (<= 10 Glance Row child limit) using end padding instead of extra Spacers.
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (offset in 6 downTo 0) {
                    val date = today.minusDays(offset.toLong())
                    val count = dailyCounts[date] ?: 0
                    Box(modifier = GlanceModifier.padding(end = if (offset > 0) 3.dp else 0.dp)) {
                        Box(
                            modifier = GlanceModifier
                                .size(9.dp)
                                .cornerRadius(3.dp)
                                .background(ColorProvider(heatmapColorForCount(count, palette)))
                        ) {}
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (activeTasks.isEmpty() && recentCompleted.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(12.dp)
                    .background(ColorProvider(palette.surfaceMuted))
                    .clickable(openTaskAction)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .cornerRadius(12.dp)
                            .background(ColorProvider(palette.accentSoftBg)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_empty_tasks_spark),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(ColorProvider(palette.accentPrimary)),
                            modifier = GlanceModifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Text(
                        text = strings.widgetAllDone,
                        style = TextStyle(
                            color = ColorProvider(palette.textSecondaryOnAmbient),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(activeTasks, itemId = { it.note.id }) { item ->
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        WidgetTaskRow(
                            item = item,
                            nowMs = nowMs,
                            locale = strings.locale,
                            palette = palette,
                            onOpenApp = openAppAction
                        )
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }

                if (recentCompleted.isNotEmpty()) {
                    item(itemId = -100L) {
                        Text(
                            text = strings.completedCount(recentCompleted.size),
                            style = TextStyle(
                                color = ColorProvider(palette.textSecondaryOnAmbient),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = GlanceModifier.padding(top = 4.dp, bottom = 6.dp)
                        )
                    }

                    items(recentCompleted, itemId = { -it.note.id }) { item ->
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            WidgetTaskRow(
                                item = item,
                                nowMs = nowMs,
                                locale = strings.locale,
                                palette = palette,
                                onOpenApp = openAppAction
                            )
                            Spacer(modifier = GlanceModifier.height(6.dp))
                        }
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
    locale: Locale,
    palette: StashColorPalette,
    onOpenApp: Action
) {
    val note = item.note
    val isDone = note.isCompleted
    val dueAt = note.dueAt
    val meta = if (!isDone) {
        if (dueAt != null) {
            val zone = ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            val dueDate = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate()
            val dateText = dueDate.format(DateTimeFormatter.ofPattern("d MMM", locale))
            val color = when {
                dueAt < nowMs || dueDate.isBefore(today) -> palette.statusOverdueText
                !dueDate.isAfter(today.plusDays(1)) -> palette.statusWarningText
                else -> palette.accentPrimary
            }
            dateText to color
        } else {
            val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - note.createdAt).coerceAtLeast(0L))
            val ageLabel = if (ageDays >= 7) "${ageDays}d+" else "${ageDays}d"
            val ageColor = when {
                ageDays >= 7 -> palette.statusOverdueText
                ageDays >= 5 -> palette.statusWarningText
                else -> palette.textSecondaryOnAmbient
            }
            ageLabel to ageColor
        }
    } else {
        null
    }

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(10.dp)
            .background(ColorProvider(palette.surfaceMuted))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .clickable(
                    actionRunCallback<ToggleTaskAction>(
                        actionParametersOf(
                            ToggleTaskAction.TASK_ID_KEY to note.id,
                            ToggleTaskAction.TARGET_COMPLETED_KEY to !isDone
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Box(
                    modifier = GlanceModifier
                        .size(18.dp)
                        .cornerRadius(6.dp)
                        .background(ColorProvider(palette.accentSolid)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_check_rounded),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
                        modifier = GlanceModifier.size(12.dp)
                    )
                }
            } else {
                // 18.dp squircle outline via nested Box because Glance has no BorderStroke modifier.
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
                color = ColorProvider(if (isDone) palette.textSecondaryOnAmbient else palette.textPrimary),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
            ),
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(onOpenApp)
        )

        if (meta != null) {
            Spacer(modifier = GlanceModifier.width(6.dp))

            Text(
                text = meta.first,
                style = TextStyle(
                    color = ColorProvider(meta.second),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}
