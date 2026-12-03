package com.goflowstudio.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDialog
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassScreenHeader
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassSegmentedControl
import com.goflowstudio.core.designsystem.component.GlassSettingsItem
import com.goflowstudio.core.designsystem.component.GlassSpinner
import com.goflowstudio.core.designsystem.component.GlassStatusRow
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference
import com.goflowstudio.core.model.ProductionComponent
import com.goflowstudio.core.model.StatusKind
import com.goflowstudio.core.model.formatBytes

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    appVersion: String,
    onOpenBrowser: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        appVersion = appVersion,
        onBlurModeChange = viewModel::setBlurMode,
        onMotionChange = viewModel::setMotion,
        onClearCache = viewModel::clearCache,
        onRetryStorage = viewModel::loadStorage,
        onOpenBrowser = onOpenBrowser,
        onOpenGallery = onOpenGallery,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    appVersion: String,
    onBlurModeChange: (GlassBlurMode) -> Unit,
    onMotionChange: (MotionPreference) -> Unit,
    onClearCache: () -> Unit,
    onRetryStorage: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = GoFlowTheme.spacing
    val colors = GoFlowTheme.colors
    val screenPadding = Modifier.padding(horizontal = spacing.screen)
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val glass = GoFlowTheme.glass

    fun statusOf(component: ProductionComponent): StatusKind =
        state.components?.firstOrNull { it.component == component }?.kind ?: StatusKind.Checking

    GlassScreen(
        modifier = modifier,
        testTag = "settings_list",
        topBar = { scroll -> GlassTopBar(scrolled = scroll.scrolled, title = if (scroll.pastHeader) "Settings" else null) },
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = "Settings",
                subtitle = "Connections, appearance, storage and privacy.",
                modifier = screenPadding.padding(top = spacing.sm),
            )
        }

        item(key = "connections_header") { Header("Production connections", screenPadding) }
        item(key = "connections") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 4.dp)) {
                ConnectionRow(
                    title = "Flow Browser",
                    detail = "Lemur Browser and Flow Batch Studio",
                    icon = GoFlowIcons.Browser,
                    kind = statusOf(ProductionComponent.FlowBrowser),
                    onClick = onOpenBrowser,
                    onClickLabel = "Open the Browser tab",
                    tag = "settings_browser",
                )
                GlassDivider()
                ConnectionRow(
                    title = "AI Director",
                    detail = "Script and storyboard planning",
                    icon = GoFlowIcons.Wand,
                    kind = statusOf(ProductionComponent.AiDirector),
                    onClick = { sheet = SettingsSheet.AiProvider },
                    tag = "settings_ai",
                )
                GlassDivider()
                ConnectionRow(
                    title = "ElevenLabs",
                    detail = "Voice-over",
                    icon = GoFlowIcons.Waveform,
                    kind = statusOf(ProductionComponent.ElevenLabs),
                    onClick = { sheet = SettingsSheet.ElevenLabs },
                    tag = "settings_elevenlabs",
                )
                GlassDivider()
                ConnectionRow(
                    title = "Cloud Rendering",
                    detail = "Optional render service",
                    icon = GoFlowIcons.Cloud,
                    kind = statusOf(ProductionComponent.CloudRendering),
                    onClick = { sheet = SettingsSheet.CloudRendering },
                    tag = "settings_cloud",
                )
            }
        }

        item(key = "appearance_header") { Header("Appearance", screenPadding) }
        item(key = "appearance") {
            GlassCard(modifier = screenPadding) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    SettingLabel("Glass blur", GoFlowIcons.Droplet)
                    GlassSegmentedControl(
                        options = GlassBlurMode.entries,
                        selected = state.appearance.blurMode,
                        onSelect = onBlurModeChange,
                        label = { it.label },
                        modifier = Modifier.testTag("blur_mode"),
                    )
                    Caption(
                        if (!glass.blurSupported) {
                            "This phone runs Android ${Build.VERSION.RELEASE}. Real-time blur needs Android 12, so glass uses a tinted fallback."
                        } else {
                            "Auto turns blur off on low-memory phones. Off uses tinted glass and saves battery."
                        },
                    )
                    GlassDivider(inset = 0.dp, modifier = Modifier.padding(vertical = spacing.xs))
                    SettingLabel("Motion", GoFlowIcons.Wind)
                    GlassSegmentedControl(
                        options = MotionPreference.entries,
                        selected = state.appearance.motion,
                        onSelect = onMotionChange,
                        label = { it.label },
                        modifier = Modifier.testTag("motion_mode"),
                    )
                    Caption("System follows the phone's “Remove animations” setting. Reduced stops decorative movement everywhere.")
                }
            }
        }

        item(key = "storage_header") { Header("Storage", screenPadding) }
        item(key = "storage") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 4.dp)) {
                when (val storage = state.storage) {
                    StorageState.Loading -> GlassSettingsItem(
                        title = "App storage",
                        subtitle = "Measuring…",
                        icon = GoFlowIcons.Database,
                        trailing = { GlassSpinner(size = 20.dp) },
                    )
                    is StorageState.Failed -> GlassSettingsItem(
                        title = "App storage",
                        subtitle = "Couldn't measure: ${storage.reason}",
                        icon = GoFlowIcons.Alert,
                        iconTint = colors.critical,
                        onClick = onRetryStorage,
                        trailing = { Text("Retry", style = GoFlowTheme.typography.label, color = colors.accent) },
                    )
                    is StorageState.Loaded -> GlassSettingsItem(
                        title = "App storage",
                        subtitle = "Data ${formatBytes(storage.usage.dataBytes)} · Cache ${formatBytes(storage.usage.cacheBytes)}",
                        icon = GoFlowIcons.Database,
                        trailing = { Text(formatBytes(storage.usage.totalBytes), style = GoFlowTheme.typography.label, color = colors.textPrimary) },
                        modifier = Modifier.testTag("storage_total"),
                    )
                }
                GlassDivider()
                val cache = (state.storage as? StorageState.Loaded)?.usage?.cacheBytes
                GlassSettingsItem(
                    title = "Clear cache",
                    subtitle = state.cacheMessage ?: "Temporary files only. Projects and settings are kept.",
                    icon = GoFlowIcons.Trash,
                    enabled = !state.clearingCache && cache != null,
                    onClick = { confirmClear = true },
                    trailing = if (state.clearingCache) {
                        { GlassSpinner(size = 20.dp) }
                    } else {
                        null
                    },
                    modifier = Modifier.testTag("clear_cache"),
                )
            }
        }

        item(key = "privacy_header") { Header("Privacy and safety", screenPadding) }
        item(key = "privacy") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 4.dp)) {
                GlassSettingsItem("Your Google account", subtitle = "What Go-Flow never asks for", icon = GoFlowIcons.Shield, onClick = { sheet = SettingsSheet.GoogleAccount })
                GlassDivider()
                GlassSettingsItem("Publishing", subtitle = "Always your own final step", icon = GoFlowIcons.Lock, onClick = { sheet = SettingsSheet.Publishing })
                GlassDivider()
                GlassSettingsItem("Extension safety", subtitle = "Permissions are shown before anything runs", icon = GoFlowIcons.Puzzle, onClick = { sheet = SettingsSheet.ExtensionSafety })
            }
        }

        item(key = "about_header") { Header("About", screenPadding) }
        item(key = "about") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 4.dp)) {
                GlassSettingsItem(
                    title = "Version",
                    subtitle = "Phase 1: design system and screens",
                    icon = GoFlowIcons.Info,
                    trailing = { Text(appVersion, style = GoFlowTheme.typography.label, color = colors.textSecondary) },
                )
                GlassDivider()
                GlassSettingsItem("Open-source licences", subtitle = "Fonts and libraries in this app", icon = GoFlowIcons.Document, onClick = { sheet = SettingsSheet.Licences }, modifier = Modifier.testTag("settings_licences"))
                GlassDivider()
                GlassSettingsItem("Component gallery", subtitle = "Every glass component, for review", icon = GoFlowIcons.Grid, onClick = onOpenGallery, modifier = Modifier.testTag("settings_gallery"))
            }
        }
    }

    sheet?.let { SettingsSheetContent(it, onDismiss = { sheet = null }) }

    if (confirmClear) {
        GlassDialog(
            onDismissRequest = { confirmClear = false },
            title = "Clear the cache?",
            message = "Temporary files are deleted. Projects, settings and downloads are not touched.",
            confirmText = "Clear cache",
            onConfirm = { confirmClear = false; onClearCache() },
            icon = GoFlowIcons.Trash,
        )
    }
}

@Composable
private fun Header(title: String, screenPadding: Modifier) {
    GlassSectionHeader(title = title, modifier = screenPadding.padding(top = GoFlowTheme.spacing.xxxl, bottom = GoFlowTheme.spacing.md))
}

@Composable
private fun SettingLabel(title: String, icon: ImageVector) {
    androidx.compose.foundation.layout.Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, modifier = Modifier.padding(start = 4.dp), tint = GoFlowTheme.colors.accent)
        Text(title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun ConnectionRow(
    title: String,
    detail: String,
    icon: ImageVector,
    kind: StatusKind,
    onClick: () -> Unit,
    tag: String,
    onClickLabel: String = "Show details",
) {
    GlassStatusRow(
        title = title,
        kind = kind,
        detail = detail,
        icon = icon,
        onClick = onClick,
        onClickLabel = onClickLabel,
        showChevron = true,
        modifier = Modifier.testTag(tag),
    )
}
