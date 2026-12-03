package com.goflowstudio.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.EnvironmentCheck
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.StatusRules
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val greeting: String,
    val checking: Boolean,
    val online: Boolean?,
    val components: List<ComponentStatus>,
    /** For example "Checked at 14:32". Null while the first check runs. */
    val lastChecked: String?,
    /** Most recently changed projects first; `null` until they have been read. */
    val recentProjects: List<Project>?,
    val nowMillis: Long,
) {
    /** Components that passed a real check. */
    val readyCount: Int get() = components.count { it.kind.isPositive }
}

class HomeViewModel(
    private val systemStatus: SystemStatusRepository,
    projects: Flow<List<Project>>,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(systemStatus.check, projects.onStart<List<Project>?> { emit(null) }) { check, list ->
            check.toUiState(list?.take(RECENT_LIMIT))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EnvironmentCheck.Checking.toUiState(null))

    /** Runs the device checks again. */
    fun refresh() = systemStatus.refresh()

    private fun EnvironmentCheck.toUiState(recent: List<Project>?): HomeUiState = when (this) {
        EnvironmentCheck.Checking -> HomeUiState(
            greeting = greeting(),
            checking = true,
            online = null,
            components = StatusRules.checking(),
            lastChecked = null,
            recentProjects = recent,
            nowMillis = clock.millis(),
        )
        is EnvironmentCheck.Done -> HomeUiState(
            greeting = greeting(),
            checking = false,
            online = snapshot.online,
            components = StatusRules.productionStatus(snapshot),
            lastChecked = "Checked at " + DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .format(Instant.ofEpochMilli(checkedAtMillis).atZone(clock.zone)),
            recentProjects = recent,
            nowMillis = clock.millis(),
        )
    }

    private fun greeting(): String = greetingFor(LocalTime.now(clock))

    companion object {
        /** Posters in the Continue row; the Studio lists every project. */
        const val RECENT_LIMIT = 8

        fun factory(
            systemStatus: SystemStatusRepository,
            projects: Flow<List<Project>>,
            clock: Clock = Clock.systemDefaultZone(),
        ): ViewModelProvider.Factory = viewModelFactory { initializer { HomeViewModel(systemStatus, projects, clock) } }
    }
}

/** A time-of-day greeting from the device clock. */
fun greetingFor(time: LocalTime): String = when (time.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Working late"
}
