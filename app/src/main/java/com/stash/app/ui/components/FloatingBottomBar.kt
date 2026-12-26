package com.stash.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.R
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashCopy
import com.stash.app.ui.theme.StashStrings
import com.stash.app.ui.theme.StashTextStyles

enum class StashTab(
    @param:DrawableRes val iconRes: Int
) {
    HOME(R.drawable.ic_home_rounded),
    TASKS(R.drawable.ic_check_square_rounded),
    NOTES(R.drawable.ic_folder_note_rounded),
    PROFILE(R.drawable.ic_user_circle_rounded);

    fun label(strings: StashStrings): String = when (this) {
        HOME -> strings.tabHome
        TASKS -> strings.tabTasks
        NOTES -> strings.tabNotes
        PROFILE -> strings.tabProfile
    }
}

@Composable
fun FloatingBottomBar(
    selectedTab: StashTab,
    onTabSelected: (StashTab) -> Unit,
    onQuickCaptureClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val capsuleShape = RoundedCornerShape(999.dp)
    val quickCaptureA11y = StashCopy.quickCaptureA11y

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .border(BorderStroke(1.dp, StashColors.BorderGlass), capsuleShape),
            shape = capsuleShape,
            color = StashColors.SurfaceGlassStrong,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StashTab.entries.forEach { tab ->
                    NavPillItem(
                        tab = tab,
                        isSelected = tab == selectedTab,
                        onClick = { onTabSelected(tab) },
                        modifier = if (tab == selectedTab) Modifier.weight(1.35f) else Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onQuickCaptureClick)
                .semantics { contentDescription = quickCaptureA11y },
            shape = CircleShape,
            color = StashColors.FabObsidian,
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_plus_rounded),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun NavPillItem(
    tab: StashTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) StashColors.AccentSoftBg else Color.Transparent,
        label = "navPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) StashColors.AccentPrimary else StashColors.TextSecondaryOnAmbient,
        label = "navPillTint"
    )
    val pillShape = RoundedCornerShape(999.dp)
    val label = tab.label(StashCopy)

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(pillShape)
            .background(pillBg, pillShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = label
            }
            .padding(horizontal = if (isSelected) 12.dp else 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = tab.iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        if (isSelected) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = StashTextStyles.LabelMuted,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
