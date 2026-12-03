package com.goflowstudio.feature.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectGroup
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class StudioUiState(
    /** Every project, most recently changed first; `null` until read. */
    val projects: List<Project>?,
    /** The chosen filter, or `null` for all projects. */
    val filter: ProjectGroup?,
    val nowMillis: Long,
) {
    val visible: List<Project>? get() = projects?.filter { filter == null || it.state.group == filter }

    fun count(group: ProjectGroup?): Int = projects?.count { group == null || it.state.group == group } ?: 0
}

class StudioViewModel(projects: Flow<List<Project>>, private val clock: Clock) : ViewModel() {
    private val filter = MutableStateFlow<ProjectGroup?>(null)

    val state: StateFlow<StudioUiState> =
        combine(projects.onStart<List<Project>?> { emit(null) }, filter) { list, chosen -> StudioUiState(list, chosen, clock.millis()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudioUiState(null, null, clock.millis()))

    fun selectFilter(group: ProjectGroup?) {
        filter.value = group
    }

    companion object {
        fun factory(projects: Flow<List<Project>>, clock: Clock = Clock.systemDefaultZone()): ViewModelProvider.Factory =
            viewModelFactory { initializer { StudioViewModel(projects, clock) } }
    }
}
