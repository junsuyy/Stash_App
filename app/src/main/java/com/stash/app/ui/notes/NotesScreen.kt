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
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.ui.components.AudioMiniPlayer
import com.stash.app.ui.components.ErrorBanner
import com.stash.app.ui.components.MediaAttachmentCard
import com.stash.app.ui.theme.StashColors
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
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteNote by remember { mutableStateOf<NoteWithDetails?>(null) }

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
                text = "Notes Vault",
                style = StashTextStyles.ScreenTitle,
                color = StashColors.TextPrimary
            )
            Text(
                text = "${uiState.notes.size} tersimpan",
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
                            contentDescription = "Bersihkan pencarian",
                            tint = StashColors.TextSecondaryOnAmbient,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = "Cari teks atau judul catatan...",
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
                        text = filter.label,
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
                            text = "Memuat catatan...",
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
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(StashRadii.TaskCard),
                        color = StashColors.SurfaceSolid
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = if (hasActiveFilterOrSearch) {
                                    "Tidak ada catatan yang cocok."
                                } else {
                                    "Vault catatan masih kosong."
                                },
                                style = StashTextStyles.TaskTitle,
                                color = StashColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (hasActiveFilterOrSearch) {
                                    "Ubah kata kunci pencarian atau pilih filter All."
                                } else {
                                    "Simpan ide, link, foto, video, atau voice note lewat tombol + tanpa mengotori galeri."
                                },
                                style = StashTextStyles.BodyText,
                                color = StashColors.TextSecondaryOnAmbient
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hasActiveFilterOrSearch) {
                                    TextButton(
                                        onClick = {
                                            onFilterChange(NoteFilter.ALL)
                                            onSearchQueryChange("")
                                        }
                                    ) {
                                        Text("Reset Filter", color = StashColors.AccentPrimary)
                                    }
                                }
                                TextButton(onClick = onOpenQuickCapture) {
                                    Text("Buat Catatan Baru", color = StashColors.AccentPrimary)
                                }
                            }
                        }
                    }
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
                            onRequestDelete = { pendingDeleteNote = item }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteNote?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            containerColor = StashColors.SurfaceSolid,
            title = {
                Text(
                    text = "Hapus Catatan?",
                    style = StashTextStyles.ScreenTitle,
                    color = StashColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Catatan beserta file media atau audio di penyimpanan internal akan dihapus permanen.",
                    style = StashTextStyles.BodyText,
                    color = StashColors.TextSecondaryOnAmbient
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("Batal", color = StashColors.TextPrimary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(target.note.id)
                        pendingDeleteNote = null
                    }
                ) {
                    Text("Hapus", color = StashColors.StatusOverdueText)
                }
            }
        )
    }
}

@Composable
private fun NoteVaultCard(
    item: NoteWithDetails,
    onRequestDelete: () -> Unit
) {
    val note = item.note
    val formatter = remember {
        DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("id-ID"))
    }
    val formattedDate = remember(note.createdAt) {
        Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).format(formatter)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                        contentDescription = "Hapus catatan",
                        tint = StashColors.TextSecondaryOnAmbient,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (note.title.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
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
                    color = StashColors.TextPrimary
                )
            }

            if (note.mediaPath != null) {
                Spacer(modifier = Modifier.height(10.dp))
                MediaAttachmentCard(
                    mediaPath = note.mediaPath,
                    itemType = note.type
                )
            }

            if (note.audioPath != null) {
                Spacer(modifier = Modifier.height(10.dp))
                AudioMiniPlayer(audioPath = note.audioPath)
            }
        }
    }
}
