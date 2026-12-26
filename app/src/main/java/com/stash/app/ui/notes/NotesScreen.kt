package com.stash.app.ui.notes

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.EmptyStatePanel
import com.stash.app.ui.components.ErrorBanner
import com.stash.app.ui.components.MediaAttachmentList
import com.stash.app.ui.components.NoteDetailDialog
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NotesScreen(
    uiState: NotesUiState,
    onFilterChange: (NoteFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onEditNote: (NoteWithDetails) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = StashCopy
    var pendingDeleteNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    var selectedNote by remember { mutableStateOf<NoteWithDetails?>(null) }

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
            Text(
                text = strings.notesTitle,
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
            Text(
                text = "${uiState.notes.size} ${strings.bentoSaved}",
                style = StashTextStyles.MonoMeta,
                color = StashColors.TextSecondaryOnAmbient
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            singleLine = true,
            shape = RoundedCornerShape(StashRadii.TaskCard),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StashColors.AccentPrimary,
                unfocusedBorderColor = StashColors.BorderGlass,
                focusedContainerColor = StashColors.SurfaceSolid,
                unfocusedContainerColor = StashColors.SurfaceGlassStrong
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search_rounded),
                    contentDescription = null,
                    tint = StashColors.TextSecondaryOnAmbient,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close_rounded),
                            contentDescription = strings.clearSearchA11y,
                            tint = StashColors.TextSecondaryOnAmbient,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = strings.searchNotesHint,
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoteFilter.entries.forEach { filter ->
                val selected = uiState.filter == filter
                val chipShape = RoundedCornerShape(StashRadii.Chip)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(chipShape)
                        .background(
                            if (selected) StashColors.AccentSoftBg else StashColors.SurfaceGlassStrong,
                            chipShape
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (selected) StashColors.AccentPrimary else StashColors.BorderGlass
                            ),
                            chipShape
                        )
                        .clickable(role = Role.Tab) { onFilterChange(filter) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (filter) {
                            NoteFilter.ALL -> strings.filterAll
                            NoteFilter.MEDIA -> strings.filterMedia
                            NoteFilter.AUDIO -> strings.filterAudio
                        },
                        style = StashTextStyles.LabelMuted,
                        color = if (selected) StashColors.AccentPrimary else StashColors.TextPrimary
                    )
                }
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
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = StashColors.AccentPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = strings.loadingNotes,
                            style = StashTextStyles.BodyText,
                            color = StashColors.TextSecondaryOnAmbient
                        )
                    }
                }
            }

            uiState.notes.isEmpty() -> {
                val hasActiveFilterOrSearch = uiState.filter != NoteFilter.ALL || uiState.searchQuery.isNotBlank()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 20.dp, bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStatePanel(
                        iconRes = if (hasActiveFilterOrSearch) {
                            R.drawable.ic_search_rounded
                        } else {
                            R.drawable.ic_empty_notes_spark
                        },
                        title = if (hasActiveFilterOrSearch) {
                            strings.notesNoMatchTitle
                        } else {
                            strings.notesEmptyTitle
                        },
                        subtitle = if (hasActiveFilterOrSearch) {
                            strings.notesNoMatchSubtitle
                        } else {
                            strings.notesEmptySubtitle
                        },
                        centered = true,
                        primaryActionLabel = strings.newNoteCta,
                        onPrimaryAction = onOpenQuickCapture,
                        secondaryActionLabel = if (hasActiveFilterOrSearch) strings.resetFilterCta else null,
                        onSecondaryAction = if (hasActiveFilterOrSearch) ({
                            onFilterChange(NoteFilter.ALL)
                            onSearchQueryChange("")
                        }) else null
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
                    items(uiState.notes, key = { it.note.id }) { item ->
                        NoteVaultCard(
                            item = item,
                            onOpenDetail = { selectedNote = item },
                            onRequestDelete = { pendingDeleteNote = item },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    selectedNote?.let { detailItem ->
        NoteDetailDialog(
            item = detailItem,
            onDismiss = { selectedNote = null },
            onEdit = {
                selectedNote = null
                onEditNote(detailItem)
            }
        )
    }

    pendingDeleteNote?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = strings.deleteNoteTitle,
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = strings.deleteNoteBody,
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text(strings.cancel, color = StashColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(target.note.id)
                        pendingDeleteNote = null
                    }
                ) {
                    Text(strings.delete, color = StashColors.StatusOverdueText)
                }
            }
        )
    }
}

@Composable
private fun NoteVaultCard(
    item: NoteWithDetails,
    onOpenDetail: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = StashCopy
    val note = item.note
    val formatter = remember(strings.locale) {
        DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", strings.locale)
    }
    val formattedDate = remember(note.createdAt, strings.locale) {
        Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).format(formatter)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(StashRadii.TaskCard))
            .clickable(role = Role.Button, onClick = onOpenDetail),
        shape = RoundedCornerShape(StashRadii.TaskCard),
        color = StashColors.SurfaceSolid,
        border = BorderStroke(1.dp, StashColors.BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(StashRadii.Chip))
                            .background(StashColors.AccentSoftBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = note.type.name,
                            style = StashTextStyles.MonoMeta,
                            color = StashColors.AccentPrimary
                        )
                    }
                    Text(
                        text = formattedDate,
                        style = StashTextStyles.MonoMeta,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_rounded),
                        contentDescription = strings.deleteNoteA11y,
                        tint = StashColors.TextSecondaryOnAmbient,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (note.title.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = note.title,
                    style = StashTextStyles.TaskTitle,
                    color = StashColors.TextPrimary
                )
            }

            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = note.content,
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextPrimary,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val orderedMedia = remember(item.mediaItems, note.mediaPath, note.audioPath) {
                item.orderedMediaItems()
            }
            if (orderedMedia.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                MediaAttachmentList(mediaItems = orderedMedia)
            }
        }
    }
}
