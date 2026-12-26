package com.stash.app.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.data.local.CategoryEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.AnimatedSquircleCheckbox
import com.stash.app.ui.components.CategoryBadgeChip
import com.stash.app.ui.components.CategoryColorDot
import com.stash.app.ui.components.CategoryEditorDialog
import com.stash.app.ui.components.EmptyStatePanel
import com.stash.app.ui.components.ErrorBanner
import com.stash.app.ui.components.MediaAttachmentList
import com.stash.app.ui.components.TaskAgeBadge
import com.stash.app.ui.components.TaskDeadlineBadge
import com.stash.app.ui.components.animatedTaskTitleColor
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    onSelectCategory: (Long?) -> Unit,
    onToggleTask: (Long, Boolean) -> Unit,
    onSnoozeTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearCompleted: () -> Unit,
    onToggleSubTask: (Long, Boolean) -> Unit,
    onAddSubTask: (Long, String, Int) -> Unit,
    onDeleteSubTask: (Long) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onEditTask: (NoteWithDetails) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = StashCopy
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var showCompletedHistory by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<NoteWithDetails?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = strings.tasksTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
                Text(
                    text = strings.tasksCountMeta(uiState.pendingTasks.size, uiState.completedTasks.size),
                    style = StashTextStyles.MonoMeta,
                    color = StashColors.TextSecondaryOnAmbient
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val addChipShape = RoundedCornerShape(StashRadii.Chip)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(addChipShape)
                        .background(StashColors.SurfaceGlassStrong, addChipShape)
                        .border(BorderStroke(1.dp, StashColors.BorderGlass), addChipShape)
                        .clickable(role = Role.Button) { showCompletedHistory = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_history_rounded),
                        contentDescription = strings.completedHistoryA11y,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(addChipShape)
                        .background(StashColors.SurfaceGlassStrong, addChipShape)
                        .border(BorderStroke(1.dp, StashColors.BorderGlass), addChipShape)
                        .clickable(role = Role.Button) { showAddCategoryDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_tag_rounded),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.category,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.AccentPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryFilterChip(
                label = strings.all,
                dotColor = null,
                selected = uiState.selectedCategoryId == null,
                onClick = { onSelectCategory(null) }
            )
            uiState.categories.forEach { category ->
                CategoryFilterChip(
                    label = category.name,
                    dotColor = Color(category.colorHex),
                    selected = uiState.selectedCategoryId == category.id,
                    onClick = {
                        onSelectCategory(
                            if (uiState.selectedCategoryId == category.id) null else category.id
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (uiState.errorMessage != null) {
            ErrorBanner(
                message = uiState.errorMessage,
                onDismiss = onClearError,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
            }

            uiState.pendingTasks.isEmpty() && uiState.completedTasks.isEmpty() -> {
                val isFiltered = uiState.selectedCategoryId != null && uiState.totalTaskCount > 0
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 20.dp, bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        iconRes = if (isFiltered) {
                            R.drawable.ic_search_rounded
                        } else {
                            R.drawable.ic_empty_tasks_spark
                        },
                        title = if (isFiltered) {
                            strings.tasksFilteredEmptyTitle
                        } else {
                            strings.tasksEmptyTitle
                        },
                        subtitle = if (isFiltered) {
                            strings.tasksFilteredEmptySubtitle
                        } else {
                            strings.tasksEmptySubtitle
                        },
                        centered = true,
                        primaryActionLabel = strings.addTaskCta,
                        onPrimaryAction = onOpenQuickCapture,
                        secondaryActionLabel = if (isFiltered) strings.showAllCta else null,
                        onSecondaryAction = if (isFiltered) ({ onSelectCategory(null) }) else null
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.pendingTasks.isEmpty()) {
                        item(key = "all_done_notice") {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_task_done_rounded,
                                title = strings.allFilteredDoneTitle,
                                subtitle = strings.allFilteredDoneSubtitle,
                                modifier = Modifier.animateItem()
                            )
                        }
                    } else {
                        items(uiState.pendingTasks, key = { it.note.id }) { item ->
                            TaskItemRow(
                                item = item,
                                nowMs = uiState.nowMs,
                                onToggleTask = onToggleTask,
                                onSnoozeTask = onSnoozeTask,
                                onEditTask = { onEditTask(item) },
                                onRequestDelete = { pendingDeleteTask = item },
                                onToggleSubTask = onToggleSubTask,
                                onAddSubTask = onAddSubTask,
                                onDeleteSubTask = onDeleteSubTask,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    if (uiState.completedTasks.isNotEmpty()) {
                        item(key = "completed_header") {
                            val toggleShape = RoundedCornerShape(StashRadii.Chip)
                            val chevronAngle by animateFloatAsState(
                                targetValue = if (showCompleted) 180f else 0f,
                                animationSpec = tween(durationMillis = 180),
                                label = "completed_chevron"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(toggleShape)
                                    .background(StashColors.SurfaceGlassStrong, toggleShape)
                                    .border(BorderStroke(1.dp, StashColors.BorderGlass), toggleShape)
                                    .clickable(role = Role.Button) { showCompleted = !showCompleted }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.completedHeader(uiState.completedTasks.size),
                                    style = StashTextStyles.LabelMuted,
                                    color = StashColors.TextPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (showCompleted) strings.hide else strings.show,
                                        style = StashTextStyles.MonoMeta,
                                        color = StashColors.AccentPrimary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_chevron_down_rounded),
                                        contentDescription = null,
                                        tint = StashColors.AccentPrimary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .rotate(chevronAngle)
                                    )
                                }
                            }
                        }

                        if (showCompleted) {
                            items(uiState.completedTasks, key = { "done_${it.note.id}" }) { item ->
                                TaskItemRow(
                                    item = item,
                                    nowMs = uiState.nowMs,
                                    onToggleTask = onToggleTask,
                                    onSnoozeTask = onSnoozeTask,
                                    onEditTask = { onEditTask(item) },
                                    onRequestDelete = { pendingDeleteTask = item },
                                    onToggleSubTask = onToggleSubTask,
                                    onAddSubTask = onAddSubTask,
                                    onDeleteSubTask = onDeleteSubTask,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompletedHistory) {
        CompletedHistoryDialog(
            completedTasks = uiState.completedTasks,
            onToggleTask = onToggleTask,
            onClearCompleted = onClearCompleted,
            onDismiss = { showCompletedHistory = false }
        )
    }

    if (showAddCategoryDialog) {
        CategoryEditorDialog(
            dialogTitle = strings.addCategoryTitle,
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name, colorHex ->
                onAddCategory(name, colorHex)
                showAddCategoryDialog = false
            }
        )
    }

    pendingDeleteTask?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = strings.deleteTaskTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = strings.deleteTaskBody(target.note.title.ifBlank { target.note.content }),
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text(strings.cancel, color = StashColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(target.note.id)
                        pendingDeleteTask = null
                    }
                ) {
                    Text(strings.delete, color = StashColors.StatusOverdueText)
                }
            }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(StashRadii.Chip)
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .background(
                if (selected) StashColors.AccentSoftBg else StashColors.SurfaceGlassStrong,
                shape
            )
            .border(
                BorderStroke(
                    1.dp,
                    if (selected) StashColors.AccentPrimary else StashColors.BorderGlass
                ),
                shape
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            CategoryColorDot(color = dotColor, sizeDp = 8.dp)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = StashTextStyles.LabelMuted,
            color = if (selected) StashColors.AccentPrimary else StashColors.TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TaskItemRow(
    item: NoteWithDetails,
    nowMs: Long,
    onToggleTask: (Long, Boolean) -> Unit,
    onSnoozeTask: (Long) -> Unit,
    onEditTask: () -> Unit,
    onRequestDelete: () -> Unit,
    onToggleSubTask: (Long, Boolean) -> Unit,
    onAddSubTask: (Long, String, Int) -> Unit,
    onDeleteSubTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    TaskDetailCard(
        item = item,
        nowMs = nowMs,
        onToggleTask = { onToggleTask(item.note.id, !item.note.isCompleted) },
        onSnoozeTask = { onSnoozeTask(item.note.id) },
        onEditTask = onEditTask,
        onRequestDelete = onRequestDelete,
        onToggleSubTask = onToggleSubTask,
        onAddSubTask = { title ->
            onAddSubTask(
                item.note.id,
                title,
                (item.subTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
            )
        },
        onDeleteSubTask = onDeleteSubTask,
        modifier = modifier
    )
}

@Composable
private fun TaskDetailCard(
    item: NoteWithDetails,
    nowMs: Long,
    onToggleTask: () -> Unit,
    onSnoozeTask: () -> Unit,
    onEditTask: () -> Unit,
    onRequestDelete: () -> Unit,
    onToggleSubTask: (Long, Boolean) -> Unit,
    onAddSubTask: (String) -> Unit,
    onDeleteSubTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val note = item.note
    val isOverdue = !note.isCompleted && (nowMs - note.createdAt) >= StashRepository.OVERDUE_AGE_MS
    var subTaskInput by remember(note.id) { mutableStateOf("") }
    var showSubTaskInput by remember(note.id) { mutableStateOf(false) }

    fun submitSubTask() {
        val trimmed = subTaskInput.trim()
        if (trimmed.isNotEmpty()) {
            onAddSubTask(trimmed)
            subTaskInput = ""
            showSubTaskInput = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StashRadii.TaskCard),
        color = StashColors.SurfaceSolid,
        border = BorderStroke(
            1.dp,
            if (isOverdue) StashColors.StatusOverdue.copy(alpha = 0.35f) else StashColors.BorderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            val strings = StashCopy
            val displayTitle = note.title.ifBlank { note.content }
            val titleColor = animatedTaskTitleColor(note.isCompleted)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                AnimatedSquircleCheckbox(
                    checked = note.isCompleted,
                    description = if (note.isCompleted) strings.markPendingA11y(displayTitle) else strings.completeTaskA11y(displayTitle),
                    onClick = onToggleTask
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onEditTask)
                        .padding(top = 8.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = StashTextStyles.TaskTitle,
                        color = titleColor,
                        textDecoration = if (note.isCompleted) TextDecoration.LineThrough else null
                    )

                    if (note.content.isNotBlank() && note.title.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.content,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item.category?.let { category ->
                            CategoryBadgeChip(
                                category = category,
                                backgroundColor = StashColors.SurfaceMuted
                            )
                        }
                        if (!note.isCompleted) {
                            TaskAgeBadge(
                                createdAt = note.createdAt,
                                nowMs = nowMs,
                                defaultBg = StashColors.SurfaceMuted
                            )
                            note.dueAt?.let { dueAt ->
                                TaskDeadlineBadge(
                                    dueAt = dueAt,
                                    nowMs = nowMs,
                                    defaultBg = StashColors.SurfaceMuted
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_rounded),
                        contentDescription = strings.deleteTaskA11y,
                        tint = StashColors.TextSecondaryOnAmbient,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val orderedMedia = remember(item.mediaItems, note.mediaPath, note.audioPath) {
                item.orderedMediaItems()
            }
            if (orderedMedia.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                MediaAttachmentList(mediaItems = orderedMedia)
            }

            val orderedSubTasks = remember(item.subTasks) {
                item.subTasks.sortedBy { it.sortOrder }
            }
            if (orderedSubTasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = StashColors.BorderSubtle)
                Spacer(modifier = Modifier.height(6.dp))
                orderedSubTasks.forEach { subTask ->
                    val subTaskTitleColor = animatedTaskTitleColor(subTask.isCompleted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedSquircleCheckbox(
                            checked = subTask.isCompleted,
                            description = "Sub-task ${subTask.title}",
                            onClick = { onToggleSubTask(subTask.id, !subTask.isCompleted) },
                            boxSizeDp = 18,
                            touchTargetDp = 44
                        )
                        Text(
                            text = subTask.title,
                            style = StashTextStyles.BodyText,
                            color = subTaskTitleColor,
                            textDecoration = if (subTask.isCompleted) TextDecoration.LineThrough else null,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteSubTask(subTask.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_close_rounded),
                                contentDescription = strings.deleteSubTaskA11y,
                                tint = StashColors.TextSecondaryOnAmbient,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showSubTaskInput,
                enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = subTaskInput,
                            onValueChange = { subTaskInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(StashRadii.Chip),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StashColors.AccentPrimary,
                                unfocusedBorderColor = StashColors.BorderSubtle,
                                focusedContainerColor = StashColors.SurfaceMuted,
                                unfocusedContainerColor = StashColors.SurfaceMuted
                            ),
                            placeholder = {
                                Text(
                                    text = strings.subTaskHint,
                                    style = StashTextStyles.BodyText,
                                    color = StashColors.TextSecondaryOnAmbient
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitSubTask() })
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = ::submitSubTask,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(StashRadii.Chip))
                                .background(StashColors.AccentSoftBg)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check_rounded),
                                contentDescription = strings.saveSubTaskA11y,
                                tint = StashColors.AccentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showSubTaskInput = !showSubTaskInput },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (showSubTaskInput) strings.cancelSubTask else strings.addSubTaskCta,
                        style = StashTextStyles.LabelMuted,
                        color = StashColors.AccentPrimary
                    )
                }

                if (isOverdue) {
                    TextButton(
                        onClick = onSnoozeTask,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.snooze3Days,
                            style = StashTextStyles.LabelMuted,
                            color = StashColors.StatusOverdueText
                        )
                    }
                }
            }
        }
    }
}
