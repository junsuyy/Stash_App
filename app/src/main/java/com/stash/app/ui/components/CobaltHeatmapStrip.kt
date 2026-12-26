package com.stash.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.ui.theme.LocalStashPalette
import com.stash.app.ui.theme.StashColorPalette
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashLightPalette
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles
import java.time.LocalDate

fun heatmapLevelForCount(count: Int): Int = when {
    count <= 0 -> 0
    count <= 2 -> 1
    count <= 4 -> 2
    count <= 6 -> 3
    else -> 4
}

fun heatmapColorForCount(
    count: Int,
    palette: StashColorPalette = StashLightPalette
): Color = palette.heatmapLevels[heatmapLevelForCount(count)]

@Composable
fun CobaltHeatmapStrip(
    dailyCounts: Map<LocalDate, Int>,
    streakDays: Int,
    modifier: Modifier = Modifier,
    daysCount: Int = 14,
    today: LocalDate = LocalDate.now(),
    title: String = StashCopy.activityTitle,
    onDayClick: ((LocalDate) -> Unit)? = null
) {
    val palette = LocalStashPalette.current
    val strings = StashCopy
    val dates = List(daysCount) { index ->
        today.minusDays((daysCount - 1 - index).toLong())
    }
    val cellShape = RoundedCornerShape(StashRadii.Squircle)

    GlassCard(
        modifier = modifier,
        cornerRadius = StashRadii.ActivityStrip,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = StashTextStyles.TaskTitle,
                    color = StashColors.TextPrimary
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(StashRadii.Chip))
                        .background(StashColors.AccentSoftBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_streak_rounded),
                        contentDescription = null,
                        tint = StashColors.AccentPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.streakSuffix(streakDays),
                        style = StashTextStyles.MonoMeta,
                        color = StashColors.AccentPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dates.forEach { date ->
                    val count = dailyCounts[date] ?: 0
                    val cellColor = heatmapColorForCount(count, palette)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .let { mod ->
                                if (onDayClick != null) {
                                    mod
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clickable(role = Role.Button) { onDayClick(date) }
                                        .semantics {
                                            contentDescription = "$date: $count completed tasks"
                                        }
                                } else {
                                    mod
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(cellShape)
                                .background(cellColor, cellShape)
                        )
                    }
                }
            }
        }
    }
}
