package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

/** A frosted text field with an optional leading icon and a clear button. */
@Composable
fun GlassTextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
    onKeyboardAction: KeyboardActionHandler? = null,
    clearLabel: String = "Clear text",
) {
    val colors = GoFlowTheme.colors
    val typography = GoFlowTheme.typography
    val shape = if (singleLine) GoFlowTheme.shapes.pill else GoFlowTheme.shapes.medium
    BasicTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minHeightInLines = 3),
        textStyle = typography.bodyLarge.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        decorator = TextFieldDecorator { innerTextField ->
            Row(
                Modifier
                    .defaultMinSize(minHeight = 54.dp)
                    .glass(shape, GlassTone.Subtle)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.textSecondary)
                }
                Box(Modifier.weight(1f).padding(vertical = 15.dp)) {
                    if (state.text.isEmpty()) {
                        Text(placeholder, style = typography.bodyLarge, color = colors.textTertiary, maxLines = 1)
                    }
                    innerTextField()
                }
                if (state.text.isNotEmpty() && enabled) {
                    GlassIconButton(
                        icon = GoFlowIcons.Close,
                        contentDescription = clearLabel,
                        onClick = { state.clearText() },
                        style = GlassIconButtonStyle.Plain,
                        size = 40.dp,
                    )
                } else {
                    Box(Modifier.size(12.dp))
                }
            }
        },
    )
}
