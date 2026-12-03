package com.goflowstudio.feature.project

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.project.ContentReferenceSource
import com.goflowstudio.core.data.project.CreateResult
import com.goflowstudio.core.data.project.ProjectRepository
import com.goflowstudio.core.data.project.ReferenceSource
import com.goflowstudio.core.model.BuiltInProfile
import com.goflowstudio.core.model.Languages
import com.goflowstudio.core.model.NewProjectRequest
import com.goflowstudio.core.model.ProjectRules
import com.goflowstudio.core.model.VideoFormat
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NewVideoUiState(
    val profileId: String?,
    val format: VideoFormat,
    val durationSeconds: Int,
    val language: String,
    /** Pictures picked for the project, copied into it when it is created. */
    val pendingImages: List<Uri> = emptyList(),
    val saving: Boolean = false,
    /** Why the last attempt to create was refused. */
    val problems: List<ProjectRules.Problem> = emptyList(),
    /** A one-line notice, for example that some pictures did not fit. */
    val notice: String? = null,
) {
    val profile: BuiltInProfile? get() = BuiltInProfile.byId(profileId)
}

sealed interface NewVideoEvent {
    /** The project was saved; [skipped] explains pictures that could not be added. */
    data class Created(val projectId: String, val skipped: String?) : NewVideoEvent
}

/**
 * The New Video screen (docs/UX_PLAN.md §4.2): collects the idea and its options, then saves a
 * Draft project with its reference pictures.
 */
class NewVideoViewModel(
    private val repository: ProjectRepository,
    private val openPicture: (Uri) -> ReferenceSource,
    initialProfileId: String?,
) : ViewModel() {

    val idea = TextFieldState()
    val title = TextFieldState()

    private val profile = BuiltInProfile.byId(initialProfileId)
    private val _state = MutableStateFlow(
        NewVideoUiState(
            profileId = profile?.id,
            format = profile?.defaultFormat ?: VideoFormat.Landscape,
            durationSeconds = profile?.defaultDurationSeconds ?: 60,
            language = Languages.first(),
        ),
    )
    val state: StateFlow<NewVideoUiState> = _state.asStateFlow()

    private val _events = Channel<NewVideoEvent>(Channel.BUFFERED)
    val events: Flow<NewVideoEvent> = _events.receiveAsFlow()

    init {
        // A refusal is about the text that was there; editing it clears the message.
        viewModelScope.launch {
            snapshotFlow { idea.text.toString() to title.text.toString() }.drop(1).collect {
                _state.update { if (it.problems.isEmpty()) it else it.copy(problems = emptyList()) }
            }
        }
    }

    /** Chooses a style; a built-in profile also brings its usual format and length. */
    fun selectProfile(id: String?) {
        val chosen = BuiltInProfile.byId(id)
        _state.update {
            if (chosen == null) it.copy(profileId = null)
            else it.copy(profileId = chosen.id, format = chosen.defaultFormat, durationSeconds = chosen.defaultDurationSeconds)
        }
    }

    fun selectFormat(format: VideoFormat) = _state.update { it.copy(format = format) }

    fun selectDuration(seconds: Int) = _state.update { it.copy(durationSeconds = seconds) }

    fun selectLanguage(language: String) = _state.update { it.copy(language = language) }

    /** Adds picked pictures, ignoring repeats, up to the per-project limit. */
    fun addImages(uris: List<Uri>) {
        _state.update { current ->
            val merged = (current.pendingImages + uris).distinct()
            val limit = ProjectRepository.MAX_REFERENCES
            current.copy(
                pendingImages = merged.take(limit),
                notice = if (merged.size > limit) "Only $limit reference pictures fit in one project." else null,
            )
        }
    }

    fun removeImage(uri: Uri) = _state.update { it.copy(pendingImages = it.pendingImages - uri, notice = null) }

    /** Puts dictated words into the idea, after anything already typed. */
    fun addDictation(text: String) {
        val spoken = text.trim()
        if (spoken.isEmpty()) return
        val current = idea.text.toString().trimEnd()
        idea.setTextAndPlaceCursorAtEnd(if (current.isEmpty()) spoken else "$current $spoken")
    }

    fun useExample(text: String) = idea.setTextAndPlaceCursorAtEnd(text)

    fun showNotice(text: String?) = _state.update { it.copy(notice = text) }

    /** Validates and saves the project, then reports [NewVideoEvent.Created]. */
    fun create() {
        val current = _state.value
        if (current.saving) return
        val request = NewProjectRequest(
            idea = idea.text.toString(),
            title = title.text.toString(),
            profileId = current.profileId,
            format = current.format,
            durationSeconds = current.durationSeconds,
            language = current.language,
        )
        val problems = ProjectRules.problems(request)
        if (problems.isNotEmpty()) {
            _state.update { it.copy(problems = problems) }
            return
        }
        _state.update { it.copy(saving = true, problems = emptyList(), notice = null) }
        viewModelScope.launch {
            when (val result = repository.create(request)) {
                is CreateResult.Invalid -> _state.update { it.copy(saving = false, problems = result.problems) }
                is CreateResult.Created -> {
                    val pictures = current.pendingImages
                    val skipped = if (pictures.isEmpty()) {
                        null
                    } else {
                        val added = repository.addReferences(result.project.id, pictures.map(openPicture))
                        added.skipped.takeIf { it.isNotEmpty() }?.let { reasons ->
                            val count = pictures.size - added.added
                            "$count picture${if (count == 1) " was" else "s were"} not added. " + reasons.joinToString(" ")
                        }
                    }
                    // Stays "saving" so a second tap cannot create a copy while the screen closes.
                    _events.send(NewVideoEvent.Created(result.project.id, skipped))
                }
            }
        }
    }

    companion object {
        fun factory(repository: ProjectRepository, resolver: ContentResolver, initialProfileId: String?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { NewVideoViewModel(repository, { ContentReferenceSource(resolver, it) }, initialProfileId) }
            }
    }
}

/** Ideas offered while the prompt is empty, matched to the chosen style. */
internal fun examplesFor(profile: BuiltInProfile?): List<String> = when (profile) {
    BuiltInProfile.LittleMelodyWorld -> listOf(
        "A happy nursery rhyme about five little ducks learning to count at the pond",
        "A bedtime song about the moon saying goodnight to every animal on the farm",
    )
    BuiltInProfile.IslamicContent -> listOf(
        "A calm explanation of the five pillars of Islam for children",
        "Good manners at the dinner table, taught gently through a family story",
    )
    BuiltInProfile.CinematicStorytelling -> listOf(
        "A lighthouse keeper finds a message in a bottle on a stormy night",
        "An old clockmaker repairs one last watch before his shop closes for good",
    )
    null -> listOf(
        "A 60-second explainer about how rain forms, with simple animations",
        "A short motivational story about a runner who never gives up",
    )
}
