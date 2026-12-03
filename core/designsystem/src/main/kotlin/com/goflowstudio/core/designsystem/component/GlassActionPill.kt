package com.goflowstudio.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TrackHeight = 66.dp
private val TrackPadding = 8.dp
private val KnobSize = 50.dp

/** How far the knob must travel, as a fraction of the track, for a release to count. */
private const val CompleteThreshold = 0.62f

/**
 * Slide to start, from the reference: a glass capsule with a white knob holding an arrow, a
 * centred label and chevrons pointing the way. Dragging the knob to the end runs [onComplete];
 * so does a tap anywhere on the capsule, and the screen-reader "activate" action, so nobody is
 * forced to slide.
 */
@Composable
fun GlassSlideToAction(
    text: String,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = GoFlowIcons.ArrowRight,
    enabled: Boolean = true,
) {
    val colors = GoFlowTheme.colors
    val reduced = GoFlowTheme.reducedMotion
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnComplete by rememberUpdatedState(onComplete)

    val knob = remember { Animatable(0f) }
    var trackWidth by remember { mutableIntStateOf(0) }
    var completing by remember { mutableStateOf(false) }
    val knobPx = with(density) { KnobSize.toPx() }
    val padPx = with(density) { TrackPadding.toPx() }
    val travel = (trackWidth - knobPx - padPx * 2).coerceAtLeast(1f)
    val progress = (knob.value / travel).coerceIn(0f, 1f)

    fun complete() {
        if (completing || !enabled) return
        completing = true
        scope.launch {
            if (!reduced) knob.animateTo(travel, tween(durationMillis = 140))
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            currentOnComplete()
            // Return the knob once the next screen has taken over.
            delay(400)
            knob.snapTo(0f)
            completing = false
        }
    }

    val dragState = rememberDraggableState { delta ->
        scope.launch { knob.snapTo((knob.value + delta).coerceIn(0f, travel)) }
    }
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .onSizeChanged { trackWidth = it.width }
            .glass(GoFlowTheme.shapes.pill, GlassTone.Raised)
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = text
                onClick(label = text) { complete(); true }
                if (!enabled) disabled()
            }
            .clickable(interaction, ripple(color = Color.White), enabled = enabled && !completing) { complete() }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = enabled && !completing,
                onDragStopped = { velocity ->
                    if (knob.value >= travel * CompleteThreshold || velocity > 2200f) {
                        complete()
                    } else {
                        knob.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
                    }
                },
            )
            .padding(TrackPadding),
    ) {
        Text(
            text,
            style = GoFlowTheme.typography.label.copy(fontSize = GoFlowTheme.typography.bodyLarge.fontSize),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = KnobSize)
                .graphicsLayer { alpha = (1f - progress * 1.6f).coerceIn(0f, 1f) },
        )
        Row(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .graphicsLayer { alpha = (1f - progress * 2f).coerceIn(0f, 1f) },
            horizontalArrangement = Arrangement.spacedBy((-9).dp),
        ) {
            listOf(0.30f, 0.55f, 0.85f).forEach { alpha ->
                Icon(GoFlowIcons.ChevronRight, null, Modifier.size(18.dp), tint = colors.textPrimary.copy(alpha = alpha))
            }
        }
        Box(
            Modifier
                .offset { IntOffset(knob.value.roundToInt(), 0) }
                .size(KnobSize)
                .clip(CircleShape)
                .background(if (enabled) colors.primary else colors.primary.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = colors.onPrimary)
        }
    }
}
