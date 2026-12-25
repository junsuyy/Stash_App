package com.stash.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashRadii
import com.stash.app.ui.theme.StashTextStyles

@Composable
fun BentoStatCard(
    @DrawableRes iconRes: Int,
    label: String,
    countText: String,
    metaText: String,
    modifier: Modifier = Modifier,
    iconTint: Color = StashColors.AccentPrimary,
    iconBadgeColor: Color = StashColors.AccentSoftBg,
    countColor: Color = StashColors.TextPrimary,
    metaColor: Color = StashColors.TextSecondaryOnAmbient,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = StashRadii.BentoCard,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconBadgeColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = metaText,
                    style = StashTextStyles.MonoMeta,
                    color = metaColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = label,
                style = StashTextStyles.LabelMuted,
                color = StashColors.TextSecondaryOnAmbient,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = countText,
                style = StashTextStyles.BentoNumber,
                color = countColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
