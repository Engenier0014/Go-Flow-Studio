package com.goflowstudio.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.goflowstudio.core.designsystem.art.ArtImage
import com.goflowstudio.core.designsystem.art.GoFlowArt
import com.goflowstudio.core.designsystem.component.GlassPosterCard
import com.goflowstudio.core.designsystem.component.GlassTag
import com.goflowstudio.core.designsystem.project.art
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.BuiltInProfile
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.launch

/** One card of the Home style deck: a built-in profile, or "any idea" without one. */
@Immutable
data class StyleCard(val profile: BuiltInProfile?, val title: String, val tagline: String, val art: GoFlowArt)

val StyleCards: List<StyleCard> =
    BuiltInProfile.entries.map { StyleCard(it, it.title, it.tagline, it.art()) } +
        StyleCard(null, "Any idea", "Start from a blank page", GoFlowArt.Sky)

/**
 * The hero of Home, after the reference's stacked image cards: one card per video style. Swipe the
 * front card away to bring the next one forward; tap it to start a video in that style. Screen
 * readers get "Next style" as an action.
 */
@Composable
fun StyleDeck(
    cards: List<StyleCard>,
    front: Int,
    onFrontChange: (Int) -> Unit,
    onOpen: (StyleCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reduced = GoFlowTheme.reducedMotion
    val drag = remember { Animatable(0f) }
    val count = cards.size

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = (maxWidth * 0.64f).coerceAtMost(320.dp)
            val cardHeight = cardWidth * 1.22f
            val widthPx = with(density) { cardWidth.toPx() }
            val stepPx = with(density) { 24.dp.toPx() }
            val dropPx = with(density) { 6.dp.toPx() }

            fun advance(direction: Float) {
                scope.launch {
                    if (!reduced) drag.animateTo(direction * widthPx * 1.35f, tween(durationMillis = 170))
                    onFrontChange((front + 1) % count)
                    drag.snapTo(0f)
                }
            }

            // The back cards peek out on the right, so the stack is shifted left to sit centred.
            val peek = 24.dp * (minOf(count, 3) - 1) / 2
            Box(Modifier.fillMaxWidth().height(cardHeight + 24.dp).offset(x = -peek), contentAlignment = Alignment.TopCenter) {
                // Back cards first, so the front card is drawn last and on top.
                for (depth in (count - 1) downTo 0) {
                    val card = cards[(front + depth) % count]
                    val isFront = depth == 0
                    key(card.title) {
                        val pulled = (abs(drag.value) / widthPx).coerceIn(0f, 1f)
                        val layer = if (isFront) 0f else (depth - pulled).coerceAtLeast(0f)
                        val gesture = if (isFront) {
                            Modifier
                                .pointerInput(front) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (abs(drag.value) > widthPx * 0.28f) {
                                                advance(sign(drag.value))
                                            } else {
                                                scope.launch { drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
                                            }
                                        },
                                        onDragCancel = { scope.launch { drag.animateTo(0f) } },
                                        onHorizontalDrag = { change, amount ->
                                            change.consume()
                                            scope.launch { drag.snapTo(drag.value + amount) }
                                        },
                                    )
                                }
                                .semantics {
                                    customActions = listOf(CustomAccessibilityAction("Next style") { advance(1f); true })
                                }
                                .testTag("style_deck_front")
                        } else {
                            Modifier.clearAndSetSemantics { }
                        }
                        Box(
                            Modifier
                                .zIndex((count - depth).toFloat())
                                .graphicsLayer {
                                    translationX = if (isFront) drag.value else layer * stepPx
                                    translationY = layer * dropPx
                                    rotationZ = if (isFront) drag.value / widthPx * 9f else layer * 3.2f
                                    val scale = 1f - layer * 0.07f
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = if (layer > 2.2f) 0f else 1f
                                }
                                .then(gesture),
                        ) {
                            GlassPosterCard(
                                title = card.title,
                                subtitle = card.tagline,
                                modifier = Modifier.size(cardWidth, cardHeight),
                                shape = GoFlowTheme.shapes.extraLarge,
                                onClick = if (isFront) ({ onOpen(card) }) else null,
                                onClickLabel = "Start a video in this style",
                                badge = { GlassTag(if (card.profile != null) "Style ${(front + depth) % count + 1} of $count" else "Your own style") },
                            ) {
                                ArtImage(card.art, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
        PageDots(count = count, selected = front)
    }
}

@Composable
private fun PageDots(count: Int, selected: Int) {
    val colors = GoFlowTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clearAndSetSemantics { }) {
        repeat(count) { index ->
            Box(
                Modifier
                    .height(6.dp)
                    .width(if (index == selected) 22.dp else 6.dp)
                    .clip(GoFlowTheme.shapes.pill)
                    .background(if (index == selected) colors.primary else colors.textPrimary.copy(alpha = 0.35f)),
            )
        }
    }
}
