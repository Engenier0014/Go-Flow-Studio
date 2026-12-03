package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowPalette
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** Placeholder art for media without a thumbnail yet. */
val MediaPlaceholderBrush: Brush = Brush.linearGradient(
    listOf(GoFlowPalette.Plum600, GoFlowPalette.GlowViolet, GoFlowPalette.GlowRose, GoFlowPalette.Peach),
)

/** A glass card with an image (or placeholder art) above a title. */
@Composable
fun GlassImageCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    image: Painter? = null,
    placeholder: Brush = MediaPlaceholderBrush,
    imageDescription: String? = null,
    aspectRatio: Float = 1f,
    onClick: (() -> Unit)? = null,
) {
    GlassCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(GoFlowTheme.shapes.medium)
                .background(placeholder),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(image, contentDescription = imageDescription, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(GoFlowIcons.Image, contentDescription = null, modifier = Modifier.size(30.dp), tint = GoFlowTheme.colors.textPrimary.copy(alpha = 0.7f))
            }
        }
        MediaCaption(title, subtitle)
    }
}

/**
 * A glass card for a video: thumbnail (or placeholder art), a centred play button and an optional
 * duration pill, as in the reference video board.
 */
@Composable
fun GlassVideoCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    thumbnail: Painter? = null,
    placeholder: Brush = MediaPlaceholderBrush,
    durationLabel: String? = null,
    aspectRatio: Float = 16f / 9f,
    onClick: (() -> Unit)? = null,
) {
    GlassCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(GoFlowTheme.shapes.medium)
                .background(placeholder),
        ) {
            if (thumbnail != null) {
                Image(thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
                    .glass(GoFlowTheme.shapes.pill, GlassTone.Subtle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GoFlowIcons.PlayFilled, contentDescription = null, modifier = Modifier.size(20.dp), tint = GoFlowTheme.colors.textPrimary)
            }
            if (durationLabel != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .glass(GoFlowTheme.shapes.pill, GlassTone.Subtle)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(durationLabel, style = GoFlowTheme.typography.labelSmall, color = GoFlowTheme.colors.textPrimary)
                }
            }
        }
        MediaCaption(title, subtitle)
    }
}

@Composable
private fun MediaCaption(title: String, subtitle: String?) {
    Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) {
            Text(subtitle, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
