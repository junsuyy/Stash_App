package com.stash.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    date: LocalDate,
    items: List<NoteWithDetails>,
    onDismiss: () -> Unit
) {
    val strings = StashCopy
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", strings.locale)
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    val zone = ZoneId.systemDefault()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StashColors.SurfaceSolid,
        shape = RoundedCornerShape(topStart = StashRadii.SheetTop, topEnd = StashRadii.SheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_calendar_rounded),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = date.format(dateFormatter),
                        style = StashTextStyles.ScreenTitle,
                        color = StashColors.TextPrimary
                    )
                }
                Text(
                    text = strings.dayItemsCount(items.size),
                    style = StashTextStyles.MonoMeta,
                    color = StashColors.TextSecondaryOnAmbient
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StashRadii.TaskCard))
                        .background(StashColors.SurfaceMuted)
                        .padding(18.dp)
                ) {
                    Text(
                        text = strings.dayEmpty,
                        style = StashTextStyles.BodyText,
                        color = StashColors.TextSecondaryOnAmbient
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { item ->
                        val note = item.note
                        val eventTimeMs = note.completedAt ?: note.createdAt
                        val timeText = Instant.ofEpochMilli(eventTimeMs).atZone(zone).format(timeFormatter)
                        val wasOverdueCompletion = note.type == ItemType.TASK &&
                            note.completedAt != null &&
                            (note.completedAt - note.createdAt) >= StashRepository.OVERDUE_AGE_MS

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(StashRadii.TaskCard))
                                .background(StashColors.SurfaceMuted)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(StashRadii.Chip))
                                            .background(
                                                if (note.type == ItemType.TASK) StashColors.AccentSoftBg else StashColors.SurfaceSolid
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (note.type == ItemType.TASK) strings.taskCompletedBadge else note.type.name,
                                            style = StashTextStyles.MonoMeta,
                                            color = if (note.type == ItemType.TASK) {
                                                StashColors.AccentPrimary
                                            } else {
                                                StashColors.TextSecondaryOnAmbient
                                            }
                                        )
                                    }
                                    if (wasOverdueCompletion) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(StashRadii.Chip))
                                                .background(StashColors.StatusOverdueSoftBg)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = strings.overdueCompletedBadge,
                                                style = StashTextStyles.MonoMeta,
                                                color = StashColors.StatusOverdueText
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = timeText,
                                    style = StashTextStyles.MonoMeta,
                                    color = StashColors.TextSecondaryOnAmbient
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = note.title.ifBlank { note.content.ifBlank { note.type.name } },
                                style = StashTextStyles.TaskTitle,
                                color = StashColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (note.title.isNotBlank() && note.content.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = note.content,
                                    style = StashTextStyles.BodyText,
                                    color = StashColors.TextSecondaryOnAmbient,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            item.category?.let { category ->
                                Spacer(modifier = Modifier.height(8.dp))
                                CategoryBadgeChip(category = category)
                            }
                        }
                    }
                }
            }
        }
    }
}
