package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** Shown when a list has nothing in it yet. Says why, and what will fill it. */
@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = GoFlowTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(colors.accent.copy(alpha = 0.30f), colors.accentAqua.copy(alpha = 0.18f))))
                .glass(CircleShape, GlassTone.Subtle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp), tint = colors.textPrimary)
        }
        Text(title, style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(message, style = GoFlowTheme.typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (action != null) Box(Modifier.padding(top = 6.dp)) { action() }
    }
}

/** A short wait with a message, announced politely to screen readers. */
@Composable
fun GlassLoadingState(message: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassSpinner(size = 22.dp)
        Text(message, style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textSecondary)
    }
}

/** Something failed. Says what, and offers a retry when one can help. Never hides the error. */
@Composable
fun GlassErrorState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String = "Try again",
    onRetry: (() -> Unit)? = null,
) {
    val colors = GoFlowTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 18.dp)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(colors.critical.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GoFlowIcons.Alert, contentDescription = null, modifier = Modifier.size(28.dp), tint = colors.critical)
        }
        Text(title, style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(message, style = GoFlowTheme.typography.body, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (onRetry != null) {
            GlassButton(retryLabel, onClick = onRetry, style = GlassButtonStyle.Secondary, leadingIcon = GoFlowIcons.Refresh)
        }
    }
}

/** A glass banner for conditions that affect the whole screen, such as being offline. */
@Composable
fun GlassBanner(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    accent: Color = GoFlowTheme.colors.warning,
    action: (@Composable () -> Unit)? = null,
) {
    GlassCard(modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }, tone = GlassTone.Raised) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
                Text(message, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
                // Actions sit at the end, as in Material banners, so a text button's own padding
                // doesn't look like a misaligned indent under the message.
                if (action != null) Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.CenterEnd) { action() }
            }
        }
    }
}
