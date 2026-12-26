package com.stash.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stash.app.R
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.AmbientMeshBackground
import com.stash.app.ui.components.CategoryColorDot
import com.stash.app.ui.components.EmptyStatePanel
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class CompletedDayGroup(
    val date: LocalDate,
    val tasks: List<NoteWithDetails>
)

@Composable
fun CompletedHistoryDialog(
    completedTasks: List<NoteWithDetails>,
    onToggleTask: (Long, Boolean) -> Unit,
    onClearCompleted: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    var showClearConfirm by remember { mutableStateOf(false) }

    val dayGroups = remember(completedTasks) {
        val zone = ZoneId.systemDefault()
        completedTasks
            .groupBy { item ->
                val ts = item.note.completedAt ?: item.note.createdAt
                Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
            }
            .entries
            .sortedByDescending { it.key }
            .map { (date, items) ->
                CompletedDayGroup(
                    date = date,
                    tasks = items.sortedByDescending { it.note.completedAt ?: it.note.createdAt }
                )
            }
    }

    val headerDateFormatter = remember { DateTimeFormatter.ofPattern("yyyy/MM/dd") }
    val itemDateFormatter = remember { DateTimeFormatter.ofPattern("MM-dd") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        AmbientMeshBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_left_rounded),
                            contentDescription = strings.backA11y,
                            tint = StashColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (completedTasks.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete_rounded),
                                contentDescription = strings.clearCompletedA11y,
                                tint = StashColors.TextSecondaryOnAmbient,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Text(
                    text = strings.completedHistoryTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.AccentPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (dayGroups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStatePanel(
                            iconRes = R.drawable.ic_empty_tasks_spark,
                            title = strings.completedHistoryEmpty,
                            centered = true
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 20.dp, bottom = 28.dp)
                    ) {
                        itemsIndexed(
                            items = dayGroups,
                            key = { _, group -> group.date.toString() }
                        ) { index, group ->
                            TimelineDaySection(
                                dateLabel = group.date.format(headerDateFormatter),
                                tasks = group.tasks,
                                isFirst = index == 0,
                                isLast = index == dayGroups.lastIndex,
                                itemDateFormatter = itemDateFormatter,
                                onRestoreTask = { taskId -> onToggleTask(taskId, false) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = strings.clearCompletedTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = strings.clearCompletedBody,
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(strings.cancel, color = StashColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearCompleted()
                        showClearConfirm = false
                    }
                ) {
                    Text(strings.delete, color = StashColors.StatusOverdueText)
                }
            }
        )
    }
}

@Composable
private fun TimelineDaySection(
    dateLabel: String,
    tasks: List<NoteWithDetails>,
    isFirst: Boolean,
    isLast: Boolean,
    itemDateFormatter: DateTimeFormatter,
    onRestoreTask: (Long) -> Unit
) {
    val lineColor = StashColors.AccentPrimary.copy(alpha = 0.45f)
    val dotColor = StashColors.AccentPrimary
    val softRingColor = StashColors.AccentSoftBg

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val railX = 12.dp.toPx()
                val strokeWidth = 1.5.dp.toPx()
                val dotCenterY = 11.dp.toPx()
                val startY = if (isFirst) dotCenterY else 0f
                val endY = if (isLast) size.height - 16.dp.toPx() else size.height
                if (endY > startY) {
                    drawLine(
                        color = lineColor,
                        start = Offset(railX, startY),
                        end = Offset(railX, endY),
                        strokeWidth = strokeWidth
                    )
                }
            }
            .padding(bottom = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isFirst) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(softRingColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = dateLabel,
                style = StashTextStyles.MonoMeta,
                color = dotColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tasks.forEach { item ->
                TimelineCompletedCard(
                    item = item,
                    itemDateFormatter = itemDateFormatter,
                    onRestoreTask = { onRestoreTask(item.note.id) }
                )
            }
        }
    }
}

@Composable
private fun TimelineCompletedCard(
    item: NoteWithDetails,
    itemDateFormatter: DateTimeFormatter,
    onRestoreTask: () -> Unit
) {
    val strings = StashCopy
    val note = item.note
    val title = note.title.ifBlank { note.content }
    val dateRefMs = note.dueAt ?: note.createdAt
    val shortDate = remember(dateRefMs) {
        Instant.ofEpochMilli(dateRefMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(itemDateFormatter)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StashRadii.TaskCard),
        color = StashColors.SurfaceSolid,
        border = BorderStroke(1.dp, StashColors.BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onRestoreTask)
                    .semantics { contentDescription = strings.markPendingA11y(title) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(StashColors.BorderSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check_rounded),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = StashTextStyles.TaskTitle,
                    color = StashColors.TextSecondaryOnAmbient,
                    textDecoration = TextDecoration.LineThrough,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = shortDate,
                    style = StashTextStyles.MonoMeta,
                    color = StashColors.TextSecondaryOnAmbient.copy(alpha = 0.75f)
                )
            }

            item.category?.let { category ->
                Spacer(modifier = Modifier.width(8.dp))
                CategoryColorDot(color = Color(category.colorHex), sizeDp = 9.dp)
                Spacer(modifier = Modifier.width(4.dp))
            }
        }
    }
}
