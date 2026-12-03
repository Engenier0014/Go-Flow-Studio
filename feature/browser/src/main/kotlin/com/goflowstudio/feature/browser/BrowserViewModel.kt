package com.goflowstudio.feature.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.EnvironmentCheck
import com.goflowstudio.core.data.ExternalLauncher
import com.goflowstudio.core.data.LaunchResult
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.BrowserIndicator
import com.goflowstudio.core.model.BrowserIndicatorState
import com.goflowstudio.core.model.StatusKind
import com.goflowstudio.core.model.StatusRules
import java.time.Clock
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Feedback after the user tried to open another app. */
sealed interface BrowserMessage {
    /** Flow opened, but not in Lemur Browser, so the extension cannot run there. */
    data object OpenedWithoutLemur : BrowserMessage

    data class Failed(val reason: String) : BrowserMessage
}

data class BrowserUiState(
    val checking: Boolean,
    val online: Boolean?,
    val lemurInstalled: Boolean,
    val lemurVersion: String?,
    val indicators: List<BrowserIndicatorState>,
    val lastChecked: String?,
    val message: BrowserMessage?,
)

/** Opening apps, behind an interface so tests can observe it. */
interface BrowserActions {
    fun openFlow(preferLemur: Boolean): LaunchResult
    fun openLemurListing(): LaunchResult
}

class LauncherBrowserActions(private val launcher: ExternalLauncher) : BrowserActions {
    override fun openFlow(preferLemur: Boolean): LaunchResult =
        launcher.openUrl(StatusRules.FLOW_URL, preferredPackage = if (preferLemur) StatusRules.LEMUR_PACKAGE else null)

    override fun openLemurListing(): LaunchResult = launcher.openStoreListing(StatusRules.LEMUR_PACKAGE)
}

class BrowserViewModel(
    private val systemStatus: SystemStatusRepository,
    private val actions: BrowserActions,
    private val clock: Clock,
) : ViewModel() {

    private val message = MutableStateFlow<BrowserMessage?>(null)

    val uiState: StateFlow<BrowserUiState> = combine(systemStatus.check, message) { check, msg -> check.toUiState(msg) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EnvironmentCheck.Checking.toUiState(null))

    fun refresh() = systemStatus.refresh()

    /** Opens Google Flow, in Lemur Browser when it is installed. */
    fun openFlow() {
        val lemur = uiState.value.lemurInstalled
        message.value = when (val result = actions.openFlow(preferLemur = lemur)) {
            is LaunchResult.Opened -> if (result.usedPreferredApp) null else BrowserMessage.OpenedWithoutLemur
            is LaunchResult.Failed -> BrowserMessage.Failed(result.reason)
        }
    }

    /** Opens the Lemur Browser listing in Google Play. */
    fun getLemur() {
        message.value = when (val result = actions.openLemurListing()) {
            is LaunchResult.Opened -> null
            is LaunchResult.Failed -> BrowserMessage.Failed(result.reason)
        }
    }

    fun dismissMessage() = message.update { null }

    private fun EnvironmentCheck.toUiState(msg: BrowserMessage?): BrowserUiState = when (this) {
        EnvironmentCheck.Checking -> BrowserUiState(
            checking = true,
            online = null,
            lemurInstalled = false,
            lemurVersion = null,
            indicators = BrowserIndicator.entries.map { BrowserIndicatorState(it, StatusKind.Checking, "Checking…") },
            lastChecked = null,
            message = msg,
        )
        is EnvironmentCheck.Done -> BrowserUiState(
            checking = false,
            online = snapshot.online,
            lemurInstalled = snapshot.lemurInstalled,
            lemurVersion = snapshot.lemurVersion,
            indicators = StatusRules.browserIndicators(snapshot),
            lastChecked = "Checked at " + DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .format(Instant.ofEpochMilli(checkedAtMillis).atZone(clock.zone)),
            message = msg,
        )
    }

    companion object {
        fun factory(
            systemStatus: SystemStatusRepository,
            actions: BrowserActions,
            clock: Clock = Clock.systemDefaultZone(),
        ): ViewModelProvider.Factory = viewModelFactory { initializer { BrowserViewModel(systemStatus, actions, clock) } }
    }
}
