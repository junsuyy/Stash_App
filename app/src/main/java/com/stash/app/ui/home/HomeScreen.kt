package com.stash.app.ui.home

import android.graphics.Bitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.AnimatedSquircleCheckbox
import com.stash.app.ui.components.BentoStatCard
import com.stash.app.ui.components.CategoryBadgeChip
import com.stash.app.ui.components.CobaltHeatmapStrip
import com.stash.app.ui.components.DayDetailSheet
import com.stash.app.ui.components.EmptyStatePanel
import com.stash.app.ui.components.NoteDetailDialog
import com.stash.app.ui.components.StashTab
import com.stash.app.ui.components.TaskAgeBadge
import com.stash.app.ui.components.TaskDeadlineBadge
import com.stash.app.ui.components.animatedTaskTitleColor
import com.stash.app.ui.components.decodeSampledBitmap
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onToggleTask: (Long, Boolean) -> Unit,
    onSnoozeTask: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNavigateTab: (StashTab) -> Unit,
    onSelectHeatmapDate: (LocalDate?) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onEditItem: (NoteWithDetails) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchDialog by remember { mutableStateOf(false) }
    var showOverdueDialog by remember { mutableStateOf(false) }
    var selectedSearchNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    val strings = StashCopy

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp)
    ) {
        item(key = "home_header") {
            HomeHeader(
                userName = uiState.userName,
                avatarPath = uiState.avatarPath,
                hasOverdueAlert = uiState.bento.overdueTasksCount > 0 || uiState.dueSoonTasks.isNotEmpty(),
                onSearchClick = { showSearchDialog = true },
                onBellClick = { showOverdueDialog = true },
                onAvatarClick = { onNavigateTab(StashTab.PROFILE) }
            )
            Spacer(modifier = Modifier.height(18.dp))
        }

        item(key = "home_bento") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoStatCard(
                        iconRes = R.drawable.ic_note_rounded,
                        label = strings.bentoNotes,
                        countText = uiState.bento.notesCount.toString(),
                        metaText = strings.bentoSaved,
                        iconTint = StashColors.AccentPrimary,
                        iconBadgeColor = StashColors.AccentSoftBg,
                        onClick = { onNavigateTab(StashTab.NOTES) },
                        modifier = Modifier.weight(1f)
                    )
                    BentoStatCard(
                        iconRes = R.drawable.ic_check_square_rounded,
                        label = strings.bentoActiveTasks,
                        countText = uiState.bento.activeTasksCount.toString(),
                        metaText = strings.bentoPending,
                        iconTint = StashColors.TextPrimary,
                        iconBadgeColor = StashColors.SurfaceMuted,
                        onClick = { onNavigateTab(StashTab.TASKS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hasOverdue = uiState.bento.overdueTasksCount > 0
                    BentoStatCard(
                        iconRes = R.drawable.ic_hourglass_rounded,
                        label = strings.bentoOverdue,
                        countText = uiState.bento.overdueTasksCount.toString(),
                        metaText = strings.bentoUrgent,
                        iconTint = StashColors.StatusOverdue,
                        iconBadgeColor = StashColors.StatusOverdueSoftBg,
                        countColor = if (hasOverdue) StashColors.StatusOverdueText else StashColors.TextPrimary,
                        metaColor = if (hasOverdue) StashColors.StatusOverdueText else StashColors.TextSecondaryOnAmbient,
                        onClick = { showOverdueDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    BentoStatCard(
                        iconRes = R.drawable.ic_check_circle_rounded,
                        label = strings.bentoCompleted,
                        countText = uiState.bento.completedTasksCount.toString(),
                        metaText = strings.bentoOutOf(uiState.bento.totalTasksCount),
                        iconTint = StashColors.AccentPrimary,
                        iconBadgeColor = StashColors.AccentSoftBg,
                        onClick = { onNavigateTab(StashTab.TASKS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        item(key = "home_heatmap") {
            CobaltHeatmapStrip(
                dailyCounts = uiState.dailyCounts,
                streakDays = uiState.streakDays,
                daysCount = 14,
                onDayClick = onSelectHeatmapDate,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        item(key = "home_priority_sheet") {
            PriorityTasksSheet(
                uiState = uiState,
                onToggleTask = onToggleTask,
                onEditTask = onEditItem,
                onSeeAllTasks = { onNavigateTab(StashTab.TASKS) },
                onOpenQuickCapture = onOpenQuickCapture,
                onClearError = onClearError
            )
        }
    }

    if (showSearchDialog) {
        HomeSearchDialog(
            query = uiState.searchQuery,
            results = uiState.searchResults,
            onQueryChange = onSearchQueryChange,
            onSelectResult = { item ->
                onSearchQueryChange("")
                showSearchDialog = false
                if (item.note.type == ItemType.TASK) {
                    onNavigateTab(StashTab.TASKS)
                } else {
                    selectedSearchNote = item
                }
            },
            onDismiss = {
                onSearchQueryChange("")
                showSearchDialog = false
            }
        )
    }

    selectedSearchNote?.let { detailItem ->
        NoteDetailDialog(
            item = detailItem,
            onDismiss = { selectedSearchNote = null },
            onEdit = {
                selectedSearchNote = null
                onEditItem(detailItem)
            }
        )
    }

    if (showOverdueDialog) {
        OverdueAlertDialog(
            nowMs = uiState.nowMs,
            overdueCount = uiState.bento.overdueTasksCount,
            dueSoonTasks = uiState.dueSoonTasks,
            overdueTasks = uiState.overdueTasks,
            onCompleteTask = { taskId -> onToggleTask(taskId, true) },
            onSnoozeTask = onSnoozeTask,
            onOpenTasksTab = {
                showOverdueDialog = false
                onNavigateTab(StashTab.TASKS)
            },
            onDismiss = { showOverdueDialog = false }
        )
    }

    uiState.selectedDate?.let { selectedDate ->
        DayDetailSheet(
            date = selectedDate,
            items = uiState.selectedDayItems,
            onDismiss = { onSelectHeatmapDate(null) }
        )
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    avatarPath: String?,
    hasOverdueAlert: Boolean,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val strings = StashCopy
    val avatarBitmap by produceState<Bitmap?>(initialValue = null, key1 = avatarPath) {
        value = if (avatarPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                decodeSampledBitmap(File(avatarPath), reqSizePx = 192)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAvatarClick)
                    .semantics { contentDescription = strings.profileA11y(userName) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(StashColors.AccentSoftBg, CircleShape)
                        .border(BorderStroke(1.dp, StashColors.BorderGlass), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val loadedBitmap = avatarBitmap
                    if (loadedBitmap != null) {
                        Image(
                            bitmap = loadedBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                            style = StashTextStyles.TaskTitle,
                            color = StashColors.AccentPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${strings.greetingPrefix}, $userName",
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassHeaderIconButton(
                iconRes = R.drawable.ic_search_rounded,
                contentDescription = strings.searchA11y,
                onClick = onSearchClick
            )
            Box {
                GlassHeaderIconButton(
                    iconRes = R.drawable.ic_bell_rounded,
                    contentDescription = if (hasOverdueAlert) {
                        strings.bellA11yOverdue
                    } else {
                        strings.bellA11yDefault
                    },
                    onClick = onBellClick
                )
                if (hasOverdueAlert) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(StashColors.StatusOverdue, CircleShape)
                            .border(1.dp, StashColors.SurfaceSolid, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassHeaderIconButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(StashColors.SurfaceGlassStrong, CircleShape)
            .border(BorderStroke(1.dp, StashColors.BorderGlass), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = StashColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PriorityTasksSheet(
    uiState: HomeUiState,
    onToggleTask: (Long, Boolean) -> Unit,
    onEditTask: (NoteWithDetails) -> Unit,
    onSeeAllTasks: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onClearError: () -> Unit
) {
    val strings = StashCopy
    val sheetShape = RoundedCornerShape(
        topStart = StashRadii.SheetTop,
        topEnd = StashRadii.SheetTop
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 260.dp),
        shape = sheetShape,
        color = StashColors.SurfaceSolid
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.priorityTasks,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
                TextButton(
                    onClick = onSeeAllTasks,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = strings.seeAll,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.AccentPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                uiState.isLoading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = StashColors.AccentPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.loadingTasks,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(StashRadii.TaskCard))
                            .background(StashColors.StatusOverdueSoftBg)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = StashTextStyles.BodyText,
                            color = StashColors.StatusOverdueText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onClearError) {
                            Text(strings.close, color = StashColors.StatusOverdueText)
                        }
                    }
                }

                uiState.priorityTasks.isEmpty() && uiState.recentCompletedTasks.isEmpty() -> {
                    EmptyStatePanel(
                        iconRes = R.drawable.ic_task_done_rounded,
                        title = strings.noActiveTasksTitle,
                        subtitle = strings.noActiveTasksSubtitle,
                        containerColor = StashColors.SurfaceMuted,
                        primaryActionLabel = strings.addTaskCta,
                        onPrimaryAction = onOpenQuickCapture
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.priorityTasks.isEmpty()) {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_task_done_rounded,
                                title = strings.allActiveDone,
                                containerColor = StashColors.SurfaceMuted
                            )
                        } else {
                            uiState.priorityTasks.forEach { item ->
                                key(item.note.id) {
                                    PriorityTaskRow(
                                        item = item,
                                        nowMs = uiState.nowMs,
                                        onToggleCompleted = { checked ->
                                            onToggleTask(item.note.id, checked)
                                        },
                                        onEdit = { onEditTask(item) }
                                    )
                                }
                            }
                        }

                        if (uiState.recentCompletedTasks.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.completedCount(uiState.recentCompletedTasks.size),
                                    style = StashTextStyles.LabelMuted,
                                    color = StashColors.TextSecondaryOnAmbient
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = StashColors.BorderSubtle
                                )
                            }

                            uiState.recentCompletedTasks.forEach { item ->
                                key("done_${item.note.id}") {
                                    PriorityTaskRow(
                                        item = item,
                                        nowMs = uiState.nowMs,
                                        onToggleCompleted = { checked ->
                                            onToggleTask(item.note.id, checked)
                                        },
                                        onEdit = { onEditTask(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityTaskRow(
    item: NoteWithDetails,
    nowMs: Long,
    onToggleCompleted: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val strings = StashCopy
    val note = item.note
    val displayTitle = note.title.ifBlank { note.content }
    val cardShape = RoundedCornerShape(StashRadii.TaskCard)
    val titleColor = animatedTaskTitleColor(note.isCompleted)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(StashColors.SurfaceMuted, cardShape)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedSquircleCheckbox(
            checked = note.isCompleted,
            description = if (note.isCompleted) {
                strings.markPendingA11y(displayTitle)
            } else {
                strings.completeTaskA11y(displayTitle)
            },
            onClick = { onToggleCompleted(!note.isCompleted) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
        ) {
            Text(
                text = displayTitle,
                style = StashTextStyles.TaskTitle,
                color = titleColor,
                textDecoration = if (note.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.category?.let { category ->
                    CategoryBadgeChip(category = category)
                }

                if (!note.isCompleted) {
                    TaskAgeBadge(createdAt = note.createdAt, nowMs = nowMs)
                    note.dueAt?.let { dueAt ->
                        TaskDeadlineBadge(dueAt = dueAt, nowMs = nowMs)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSearchDialog(
    query: String,
    results: List<NoteWithDetails>,
    onQueryChange: (String) -> Unit,
    onSelectResult: (NoteWithDetails) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = strings.searchStashTitle,
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(StashRadii.TaskCard),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StashColors.AccentPrimary,
                        unfocusedBorderColor = StashColors.BorderSubtle
                    ),
                    placeholder = {
                        Text(
                            text = strings.searchHint,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                when {
                    query.isBlank() -> Text(
                        text = strings.searchEmptyPrompt,
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    results.isEmpty() -> Text(
                        text = strings.searchNoMatch(query),
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.take(6).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(StashRadii.Chip))
                                    .background(StashColors.SurfaceMuted)
                                    .clickable(role = Role.Button) { onSelectResult(item) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StashColors.AccentSoftBg)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (item.note.type == ItemType.TASK) {
                                            strings.captureModeTask
                                        } else {
                                            strings.captureModeNote
                                        },
                                        style = StashTextStyles.MonoMeta,
                                        color = StashColors.AccentPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.note.title.ifBlank {
                                            item.note.content.ifBlank { item.note.type.name }
                                        },
                                        style = StashTextStyles.TaskTitle,
                                        color = StashColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.note.content.isNotBlank() && item.note.title.isNotBlank()) {
                                        Text(
                                            text = item.note.content,
                                            style = StashTextStyles.LabelMuted,
                                            color = StashColors.TextSecondaryOnAmbient,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = StashColors.AccentPrimary)
            }
        }
    )
}

@Composable
private fun OverdueAlertDialog(
    nowMs: Long,
    overdueCount: Int,
    dueSoonTasks: List<NoteWithDetails>,
    overdueTasks: List<NoteWithDetails>,
    onCompleteTask: (Long) -> Unit,
    onSnoozeTask: (Long) -> Unit,
    onOpenTasksTab: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    val alertCount = (dueSoonTasks.map { it.note.id } + overdueTasks.map { it.note.id }).distinct().size
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = if (alertCount > 0) "${strings.overdueDialogEmptyTitle} ($alertCount)" else strings.overdueDialogEmptyTitle,
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        },
        text = {
            if (dueSoonTasks.isEmpty() && overdueTasks.isEmpty()) {
                Text(
                    text = if (overdueCount > 0) {
                        strings.overdueSummaryMany(overdueCount)
                    } else {
                        strings.bellAllClear
                    },
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (dueSoonTasks.isNotEmpty()) {
                        Text(
                            text = strings.bellDueSoonSection,
                            style = StashTextStyles.LabelMuted,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                        dueSoonTasks.forEach { item ->
                            val dueAt = item.note.dueAt
                            val isPastDue = dueAt != null && dueAt < nowMs
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(StashRadii.Chip))
                                    .background(
                                        if (isPastDue) StashColors.StatusOverdueSoftBg else StashColors.StatusWarningSoftBg
                                    )
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = item.note.title.ifBlank { item.note.content },
                                    style = StashTextStyles.TaskTitle,
                                    color = StashColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (dueAt != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TaskDeadlineBadge(dueAt = dueAt, nowMs = nowMs)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onCompleteTask(item.note.id) }) {
                                        Text(strings.markDone, color = StashColors.AccentPrimary)
                                    }
                                }
                            }
                        }
                    }

                    if (overdueTasks.isNotEmpty()) {
                        Text(
                            text = strings.bellOverdueSection,
                            style = StashTextStyles.LabelMuted,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                        overdueTasks.forEach { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(StashRadii.Chip))
                                    .background(StashColors.StatusOverdueSoftBg)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = item.note.title.ifBlank { item.note.content },
                                    style = StashTextStyles.TaskTitle,
                                    color = StashColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onCompleteTask(item.note.id) }) {
                                        Text(strings.markDone, color = StashColors.AccentPrimary)
                                    }
                                    TextButton(onClick = { onSnoozeTask(item.note.id) }) {
                                        Text(strings.snooze3Days, color = StashColors.StatusOverdueText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenTasksTab) {
                Text(strings.openTasks, color = StashColors.AccentPrimary)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = StashColors.TextPrimary)
            }
        }
    )
}
