package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** Height of the top bar's content, below the status bar. */
val GlassTopBarHeight = 64.dp

/**
 * A pinned top bar. It is transparent at rest and turns into frosted glass once content scrolls
 * beneath it ([scrolled]), so it never covers text with an opaque slab.
 *
 * @param title Shown in the bar; pass `null` while a large on-page title is still visible.
 */
@Composable
fun GlassTopBar(
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    GlassTopBar(
        scrolled = scrolled,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        content = {
            if (title != null) {
                Text(
                    title,
                    style = GoFlowTheme.typography.title,
                    color = GoFlowTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        },
    )
}

/** The slot form of [GlassTopBar], for custom leading content such as the brand wordmark. */
@Composable
fun GlassTopBar(
    scrolled: Boolean,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    val reduced = GoFlowTheme.reducedMotion
    val glassAlpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = if (reduced) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(220),
        label = "topBarGlass",
    )
    val divider = GoFlowTheme.colors.divider
    Box(modifier.fillMaxWidth()) {
        if (glassAlpha > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = glassAlpha }
                    .glass(RectangleShape, GlassTone.Chrome, border = false)
                    .drawWithContent {
                        drawContent()
                        drawLine(divider, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), strokeWidth = 1f)
                    },
            )
        }
        Row(
            Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .height(GlassTopBarHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (navigationIcon != null) navigationIcon()
            Box(Modifier.weight(1f).padding(horizontal = if (navigationIcon == null) 8.dp else 4.dp)) { content() }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}
