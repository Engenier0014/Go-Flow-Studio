package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.goflowstudio.core.designsystem.glass.NoBackdropBlur
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import kotlinx.coroutines.launch

/**
 * A raised glass bottom sheet with a grab handle, a title and a close button. Long content scrolls.
 * Dismissed by swiping down, tapping the scrim, the back gesture or the close button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    closeLabel: String = "Close",
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GoFlowTheme.colors
    // Opens fully expanded; there is no half-open state.
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = colors.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = colors.scrim,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        NoBackdropBlur {
            Column(
                modifier
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), GlassTone.Raised)
                    .navigationBarsPadding()
                    .semantics { paneTitle = title },
            ) {
                Box(
                    Modifier
                        .padding(top = 10.dp)
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.32f)),
                )
                Row(
                    Modifier.padding(start = 24.dp, end = 12.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = GoFlowTheme.typography.headline,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    GlassIconButton(GoFlowIcons.Close, contentDescription = closeLabel, onClick = dismiss, size = 40.dp)
                }
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content,
                )
            }
        }
    }
}

/**
 * A raised glass dialog for decisions that need confirmation, for example clearing the cache.
 * [content] adds controls under the message, such as a text field for a new name.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = "Cancel",
    icon: ImageVector? = null,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = GoFlowTheme.colors
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        NoBackdropBlur {
            Column(
                modifier
                    .padding(horizontal = 28.dp)
                    .fillMaxWidth()
                    .glass(GoFlowTheme.shapes.extraLarge, GlassTone.Raised)
                    .padding(24.dp)
                    .semantics { paneTitle = title },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) GlassIconTile(icon, size = 48.dp)
                Text(title, style = GoFlowTheme.typography.headline, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
                if (message != null) Text(message, style = GoFlowTheme.typography.bodyLarge, color = colors.textSecondary)
                if (content != null) content()
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    if (dismissText != null) {
                        GlassButton(dismissText, onClick = onDismissRequest, style = GlassButtonStyle.Ghost)
                    }
                    GlassButton(confirmText, onClick = onConfirm, style = GlassButtonStyle.Primary, enabled = confirmEnabled)
                }
            }
        }
    }
}

/** Spacer helper for sheets: a short paragraph in secondary text. */
@Composable
fun SheetParagraph(text: String, modifier: Modifier = Modifier) {
    Text(text, style = GoFlowTheme.typography.bodyLarge, color = GoFlowTheme.colors.textSecondary, modifier = modifier)
}

/** A labelled fact inside a sheet, for example "Status" and its value. */
@Composable
fun SheetFact(label: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textTertiary, modifier = Modifier.weight(1f))
        value()
    }
}

/** Small bullet list item used in sheets. */
@Composable
fun SheetBullet(text: String, modifier: Modifier = Modifier, icon: ImageVector = GoFlowIcons.Check) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(top = 2.dp).size(18.dp), tint = GoFlowTheme.colors.accent)
        Text(text, style = GoFlowTheme.typography.bodyLarge, color = GoFlowTheme.colors.textSecondary)
    }
}
