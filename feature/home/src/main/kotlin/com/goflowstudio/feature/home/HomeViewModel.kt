package com.goflowstudio.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.EnvironmentCheck
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.StatusRules
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val greeting: String,
    val checking: Boolean,
    val online: Boolean?,
    val components: List<ComponentStatus>,
    /** For example "Checked at 14:32". Null while the first check runs. */
    val lastChecked: String?,
)

class HomeViewModel(
    private val systemStatus: SystemStatusRepository,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = systemStatus.check
        .map { check -> check.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EnvironmentCheck.Checking.toUiState())

    /** Runs the device checks again. */
    fun refresh() = systemStatus.refresh()

    private fun EnvironmentCheck.toUiState(): HomeUiState = when (this) {
        EnvironmentCheck.Checking -> HomeUiState(
            greeting = greeting(),
            checking = true,
            online = null,
            components = StatusRules.checking(),
            lastChecked = null,
        )
        is EnvironmentCheck.Done -> HomeUiState(
            greeting = greeting(),
            checking = false,
            online = snapshot.online,
            components = StatusRules.productionStatus(snapshot),
            lastChecked = "Checked at " + DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .format(Instant.ofEpochMilli(checkedAtMillis).atZone(clock.zone)),
        )
    }

    private fun greeting(): String = greetingFor(LocalTime.now(clock))

    companion object {
        fun factory(systemStatus: SystemStatusRepository, clock: Clock = Clock.systemDefaultZone()): ViewModelProvider.Factory =
            viewModelFactory { initializer { HomeViewModel(systemStatus, clock) } }
    }
}

/** A time-of-day greeting from the device clock. */
fun greetingFor(time: LocalTime): String = when (time.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Working late"
}

