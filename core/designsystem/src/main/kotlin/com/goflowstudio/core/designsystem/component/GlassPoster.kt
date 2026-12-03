package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.pressScale
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** Deep fade at the foot of a poster, so white captions stay readable over any artwork. */
private val PosterScrim = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.45f to Color(0x00031524),
    0.78f to Color(0xB8031524),
    1.0f to Color(0xF2031524),
)

/**
 * An image-led card, as in the reference poster carousels: [art] fills a large rounded frame, a
 * fade at the foot carries the [title], and optional [badge] (top left) and [footer] (below the
 * title, for example a progress bar) add detail.
 */
@Composable
fun GlassPosterCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    shape: Shape = GoFlowTheme.shapes.extraLarge,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    badge: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    art: @Composable BoxScope.() -> Unit,
) {
    val colors = GoFlowTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val edge = remember { Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f))) }
    val click = if (onClick != null) {
        Modifier.clickable(interaction, ripple(color = Color.White), onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    Box(
        modifier
            .pressScale(interaction, enabled = onClick != null)
            .clip(shape)
            .background(colors.backgroundMiddle)
            .then(click)
            .border(1.dp, edge, shape),
    ) {
        Box(Modifier.fillMaxSize(), content = art)
        Box(Modifier.fillMaxSize().background(PosterScrim))
        if (badge != null) {
            Box(Modifier.align(Alignment.TopStart).padding(12.dp)) { badge() }
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = GoFlowTheme.typography.title, color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = GoFlowTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (footer != null) {
                Box(Modifier.padding(top = 6.dp)) { footer() }
            }
        }
    }
}

/** A small glass label for posters and previews, such as a stage or a duration. */
@Composable
fun GlassTag(text: String, modifier: Modifier = Modifier, dark: Boolean = true) {
    val colors = GoFlowTheme.colors
    Box(
        modifier
            .then(
                if (dark) Modifier.glass(GoFlowTheme.shapes.pill, GlassTone.Subtle)
                else Modifier.clip(GoFlowTheme.shapes.pill).background(colors.primary),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, style = GoFlowTheme.typography.labelSmall, color = if (dark) colors.textPrimary else colors.onPrimary, maxLines = 1)
    }
}

/**
 * The floating row of round actions from the reference's prompt card and video board: glass
 * circles with one white main action, usually last.
 */
@Composable
fun GlassDock(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .glass(GoFlowTheme.shapes.pill, GlassTone.Chrome)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
