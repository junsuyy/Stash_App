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
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.AnimatedSquircleCheckbox
import com.stash.app.ui.components.BentoStatCard
import com.stash.app.ui.components.CategoryBadgeChip
import com.stash.app.ui.components.CobaltHeatmapStrip
import com.stash.app.ui.components.DayDetailSheet
import com.stash.app.ui.components.EmptyStatePanel
import com.stash.app.ui.components.StashTab
import com.stash.app.ui.components.TaskAgeBadge
import com.stash.app.ui.components.animatedTaskTitleColor
import com.stash.app.ui.components.decodeSampledBitmap
import com.stash.app.ui.theme.StashColors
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
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchDialog by remember { mutableStateOf(false) }
    var showOverdueDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        HomeHeader(
            userName = uiState.userName,
            avatarPath = uiState.avatarPath,
            hasOverdueAlert = uiState.bento.overdueTasksCount > 0,
            onSearchClick = { showSearchDialog = true },
            onBellClick = { showOverdueDialog = true },
            onAvatarClick = { onNavigateTab(StashTab.PROFILE) }
        )

        Spacer(modifier = Modifier.height(18.dp))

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
                    label = "Notes",
                    countText = uiState.bento.notesCount.toString(),
                    metaText = "saved",
                    iconTint = StashColors.AccentPrimary,
                    iconBadgeColor = StashColors.AccentSoftBg,
                    onClick = { onNavigateTab(StashTab.NOTES) },
                    modifier = Modifier.weight(1f)
                )
                BentoStatCard(
                    iconRes = R.drawable.ic_check_square_rounded,
                    label = "Active Tasks",
                    countText = uiState.bento.activeTasksCount.toString(),
                    metaText = "pending",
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
                    label = "Overdue 7d+",
                    countText = uiState.bento.overdueTasksCount.toString(),
                    metaText = "urgent",
                    iconTint = StashColors.StatusOverdue,
                    iconBadgeColor = StashColors.StatusOverdueSoftBg,
                    countColor = if (hasOverdue) StashColors.StatusOverdueText else StashColors.TextPrimary,
                    metaColor = if (hasOverdue) StashColors.StatusOverdueText else StashColors.TextSecondaryOnAmbient,
                    onClick = { showOverdueDialog = true },
                    modifier = Modifier.weight(1f)
                )
                BentoStatCard(
                    iconRes = R.drawable.ic_check_circle_rounded,
                    label = "Completed",
                    countText = uiState.bento.completedTasksCount.toString(),
                    metaText = "out of ${uiState.bento.totalTasksCount}",
                    iconTint = StashColors.AccentPrimary,
                    iconBadgeColor = StashColors.AccentSoftBg,
                    onClick = { onNavigateTab(StashTab.TASKS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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

        PriorityTasksSheet(
            uiState = uiState,
            onToggleTask = onToggleTask,
            onSeeAllTasks = { onNavigateTab(StashTab.TASKS) },
            onOpenQuickCapture = onOpenQuickCapture,
            onClearError = onClearError
        )
    }

    if (showSearchDialog) {
        HomeSearchDialog(
            query = uiState.searchQuery,
            results = uiState.searchResults,
            onQueryChange = onSearchQueryChange,
            onDismiss = {
                onSearchQueryChange("")
                showSearchDialog = false
            }
        )
    }

    if (showOverdueDialog) {
        OverdueAlertDialog(
            overdueCount = uiState.bento.overdueTasksCount,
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
                    .semantics { contentDescription = "Profil $userName" },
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
                text = "Halo, $userName",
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
                contentDescription = "Cari catatan dan task",
                onClick = onSearchClick
            )
            Box {
                GlassHeaderIconButton(
                    iconRes = R.drawable.ic_bell_rounded,
                    contentDescription = if (hasOverdueAlert) {
                        "Notifikasi task lewat 7 hari"
                    } else {
                        "Notifikasi"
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
                            .border(1.dp, Color.White, CircleShape)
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
    onSeeAllTasks: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onClearError: () -> Unit
) {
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
                    text = "Priority Tasks",
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
                TextButton(
                    onClick = onSeeAllTasks,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Lihat semua",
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
                            text = "Memuat task prioritas...",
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
                            Text("Tutup", color = StashColors.StatusOverdueText)
                        }
                    }
                }

                uiState.priorityTasks.isEmpty() && uiState.recentCompletedTasks.isEmpty() -> {
                    EmptyStatePanel(
                        iconRes = R.drawable.ic_check_circle_rounded,
                        title = "Belum ada task aktif.",
                        subtitle = "Tambahkan task pertama lewat tombol + di kanan bawah.",
                        containerColor = StashColors.SurfaceMuted,
                        primaryActionLabel = "Buat Task Baru",
                        onPrimaryAction = onOpenQuickCapture
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.priorityTasks.isEmpty()) {
                            EmptyStatePanel(
                                iconRes = R.drawable.ic_check_circle_rounded,
                                title = "Semua task aktif selesai.",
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
                                        }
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
                                    text = "Sudah selesai (${uiState.recentCompletedTasks.size})",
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
                                        }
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
    onToggleCompleted: (Boolean) -> Unit
) {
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
                "Tandai $displayTitle belum selesai"
            } else {
                "Selesaikan $displayTitle"
            },
            onClick = { onToggleCompleted(!note.isCompleted) }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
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
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = "Cari di Stash",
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
                            text = "Ketik judul atau isi catatan...",
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                when {
                    query.isBlank() -> Text(
                        text = "Masukkan kata kunci untuk mencari notes dan tasks lokal.",
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    results.isEmpty() -> Text(
                        text = "Tidak ada item yang cocok dengan \"$query\".",
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient
                    )

                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.take(5).forEach { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(StashRadii.Chip))
                                    .background(StashColors.SurfaceMuted)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = item.note.title.ifBlank { item.note.content.ifBlank { item.note.type.name } },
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = StashColors.AccentPrimary)
            }
        }
    )
}

@Composable
private fun OverdueAlertDialog(
    overdueCount: Int,
    overdueTasks: List<NoteWithDetails>,
    onCompleteTask: (Long) -> Unit,
    onSnoozeTask: (Long) -> Unit,
    onOpenTasksTab: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StashColors.SurfaceSolid,
        title = {
            Text(
                text = if (overdueCount > 0) "Task Overdue 7d+ ($overdueCount)" else "Notifikasi Task",
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
        },
        text = {
            if (overdueTasks.isEmpty()) {
                Text(
                    text = if (overdueCount > 0) {
                        "Ada $overdueCount task melewati 7 hari. Buka tab Tasks untuk melihat daftar lengkap."
                    } else {
                        "Semua task aman. Belum ada task yang mangkrak lebih dari 7 hari."
                    },
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    Text("Selesai", color = StashColors.AccentPrimary)
                                }
                                TextButton(onClick = { onSnoozeTask(item.note.id) }) {
                                    Text("Tunda 3 Hari", color = StashColors.StatusOverdueText)
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenTasksTab) {
                Text("Buka Tasks", color = StashColors.AccentPrimary)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = StashColors.TextPrimary)
            }
        }
    )
}
