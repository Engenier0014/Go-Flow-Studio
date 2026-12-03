package com.goflowstudio.feature.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.component.GlassBanner
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassScreenHeader
import com.goflowstudio.core.designsystem.component.GlassSectionHeader
import com.goflowstudio.core.designsystem.component.GlassStatusIndicator
import com.goflowstudio.core.designsystem.component.GlassStatusRow
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.BrowserIndicator
import com.goflowstudio.core.model.BrowserIndicatorState
import com.goflowstudio.core.model.StatusKind

@Composable
fun BrowserRoute(viewModel: BrowserViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Re-check when coming back, for example from installing Lemur Browser.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    BrowserScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpenFlow = viewModel::openFlow,
        onGetLemur = viewModel::getLemur,
        onDismissMessage = viewModel::dismissMessage,
        modifier = modifier,
    )
}

@Composable
fun BrowserScreen(
    state: BrowserUiState,
    onRefresh: () -> Unit,
    onOpenFlow: () -> Unit,
    onGetLemur: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = GoFlowTheme.spacing
    val colors = GoFlowTheme.colors
    val screenPadding = Modifier.padding(horizontal = spacing.screen)
    GlassScreen(
        modifier = modifier,
        testTag = "browser_list",
        topBar = { scroll ->
            GlassTopBar(
                scrolled = scroll.scrolled,
                title = if (scroll.pastHeader) "Browser" else null,
                actions = {
                    GlassIconButton(GoFlowIcons.Refresh, contentDescription = "Re-check", onClick = onRefresh, enabled = !state.checking)
                },
            )
        },
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = "Browser",
                subtitle = "Google Flow runs in a separate browser with the generation extension. Go-Flow shows only what it can verify.",
                modifier = screenPadding.padding(top = spacing.sm),
            )
        }
        state.message?.let { message ->
            item(key = "message") {
                val failed = message is BrowserMessage.Failed
                GlassBanner(
                    icon = if (failed) GoFlowIcons.Alert else GoFlowIcons.Info,
                    title = if (failed) "Couldn't open it" else "Opened in another browser",
                    message = when (message) {
                        is BrowserMessage.Failed -> message.reason
                        BrowserMessage.OpenedWithoutLemur ->
                            "Google Flow opened in your default browser. The extension only runs in Lemur Browser."
                    },
                    accent = if (failed) colors.critical else colors.warning,
                    modifier = screenPadding.padding(top = spacing.xl),
                    action = { GlassButton("Dismiss", onClick = onDismissMessage, style = GlassButtonStyle.Ghost) },
                )
            }
        }
        item(key = "lemur") {
            GlassCard(modifier = screenPadding.padding(top = spacing.xl).testTag("lemur_card")) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconTile(GoFlowIcons.Browser, size = 46.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Lemur Browser", style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            when {
                                state.checking -> "Checking…"
                                state.lemurInstalled -> "Installed" + (state.lemurVersion?.let { " · version $it" } ?: "")
                                else -> "Not installed on this phone"
                            },
                            style = GoFlowTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    GlassStatusIndicator(
                        when {
                            state.checking -> StatusKind.Checking
                            state.lemurInstalled -> StatusKind.Ready
                            else -> StatusKind.NotConfigured
                        },
                        label = when {
                            state.checking -> StatusKind.Checking.label
                            state.lemurInstalled -> "Installed"
                            else -> "Not installed"
                        },
                    )
                }
                Spacer(Modifier.height(spacing.lg))
                if (state.lemurInstalled || state.checking) {
                    GlassButton(
                        text = "Open Google Flow",
                        onClick = onOpenFlow,
                        enabled = !state.checking,
                        leadingIcon = GoFlowIcons.ExternalLink,
                        modifier = Modifier.fillMaxWidth().testTag("open_flow"),
                    )
                } else {
                    GlassButton(
                        text = "Get Lemur Browser",
                        onClick = onGetLemur,
                        leadingIcon = GoFlowIcons.Download,
                        modifier = Modifier.fillMaxWidth().testTag("get_lemur"),
                    )
                    Spacer(Modifier.height(spacing.sm))
                    GlassButton(
                        text = "Open Google Flow anyway",
                        onClick = onOpenFlow,
                        style = GlassButtonStyle.Secondary,
                        leadingIcon = GoFlowIcons.ExternalLink,
                        modifier = Modifier.fillMaxWidth().testTag("open_flow"),
                    )
                    Text(
                        "Without Lemur, Flow opens in your default browser, where the extension can't run.",
                        style = GoFlowTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = spacing.sm, start = spacing.xs, end = spacing.xs),
                    )
                }
            }
        }
        item(key = "status_header") {
            GlassSectionHeader(
                title = "Browser status",
                supportingText = state.lastChecked ?: "Checking this device…",
                modifier = screenPadding.padding(top = spacing.xxxl, bottom = spacing.md),
            )
        }
        item(key = "indicators") {
            GlassCard(modifier = screenPadding, contentPadding = PaddingValues(vertical = 6.dp)) {
                state.indicators.forEachIndexed { index, indicator ->
                    if (index > 0) GlassDivider()
                    IndicatorRow(indicator)
                }
            }
        }
        item(key = "why") {
            GlassCard(modifier = screenPadding.padding(top = spacing.xl)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    GlassIconTile(GoFlowIcons.Info)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Why some checks say “Not verified”", style = GoFlowTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            "Lemur is a separate app. Android doesn't let Go-Flow see its pages, sign-in or extensions, and Go-Flow will never try to read them. The Phase 3 device tests confirm what works; after that, validated downloads show that the extension is running.",
                            style = GoFlowTheme.typography.body,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorRow(state: BrowserIndicatorState) {
    GlassStatusRow(
        title = state.indicator.title,
        kind = state.kind,
        detail = state.detail,
        emphasised = state.indicator == BrowserIndicator.ProductionReady,
        modifier = Modifier.testTag("indicator_${state.indicator.name}"),
    )
}
