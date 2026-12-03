package com.goflowstudio.feature.project

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.project.ContentReferenceSource
import com.goflowstudio.core.data.project.ProjectRepository
import com.goflowstudio.core.data.project.ReferenceSource
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectReference
import java.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectUiState(
    val loading: Boolean,
    /** `null` once loaded means the project no longer exists. */
    val project: Project?,
    val references: List<ProjectReference>,
    val nowMillis: Long,
    val busy: Boolean = false,
    val notice: String? = null,
)

sealed interface ProjectEvent {
    data class OpenProject(val projectId: String) : ProjectEvent
    data object Closed : ProjectEvent
}

/** The project's video board (docs/UX_PLAN.md §4.3). */
class ProjectViewModel(
    private val repository: ProjectRepository,
    private val projectId: String,
    private val openPicture: (Uri) -> ReferenceSource,
    private val clock: Clock,
) : ViewModel() {

    private val local = MutableStateFlow(Local())

    val state: StateFlow<ProjectUiState> =
        combine(repository.project(projectId), repository.references(projectId), local) { project, references, local ->
            ProjectUiState(
                loading = false,
                project = project,
                references = references,
                nowMillis = clock.millis(),
                busy = local.busy,
                notice = local.notice,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProjectUiState(true, null, emptyList(), clock.millis()))

    private val _events = Channel<ProjectEvent>(Channel.BUFFERED)
    val events: Flow<ProjectEvent> = _events.receiveAsFlow()

    /** Renames the project; returns false when the name is blank or too long. */
    fun rename(title: String) {
        viewModelScope.launch {
            if (!repository.rename(projectId, title)) local.update { it.copy(notice = "That name could not be used.") }
        }
    }

    fun duplicate() = work {
        val copy = repository.duplicate(projectId)
        if (copy != null) _events.send(ProjectEvent.OpenProject(copy.id))
        else local.update { it.copy(notice = "The project could not be copied.") }
    }

    fun delete() = work {
        if (repository.delete(projectId)) _events.send(ProjectEvent.Closed)
        else local.update { it.copy(notice = "The project could not be deleted.") }
    }

    fun addPictures(uris: List<Uri>) = work {
        if (uris.isEmpty()) return@work
        val result = repository.addReferences(projectId, uris.map(openPicture))
        val notice = if (result.skipped.isEmpty()) null else {
            val count = uris.size - result.added
            "$count picture${if (count == 1) " was" else "s were"} not added. " + result.skipped.joinToString(" ")
        }
        local.update { it.copy(notice = notice) }
    }

    fun removePicture(referenceId: String) = work { repository.removeReference(referenceId) }

    fun dismissNotice() = local.update { it.copy(notice = null) }

    private fun work(block: suspend () -> Unit) {
        if (local.value.busy) return
        local.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                local.update { it.copy(busy = false) }
            }
        }
    }

    private data class Local(val busy: Boolean = false, val notice: String? = null)

    companion object {
        fun factory(repository: ProjectRepository, resolver: ContentResolver, projectId: String, clock: Clock = Clock.systemDefaultZone()): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ProjectViewModel(repository, projectId, { ContentReferenceSource(resolver, it) }, clock) }
            }
    }
}
