package com.goflowstudio.core.data.project

import com.goflowstudio.core.model.NewProjectRequest
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectReference
import com.goflowstudio.core.model.ProjectRules
import com.goflowstudio.core.model.ProjectState
import com.goflowstudio.core.model.VideoFormat
import android.content.Context
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Result of creating a project: the saved project, or the reasons it was refused. */
sealed interface CreateResult {
    data class Created(val project: Project) : CreateResult
    data class Invalid(val problems: List<ProjectRules.Problem>) : CreateResult
}

/** Result of adding reference images: how many were added and why others were skipped. */
data class AddReferencesResult(val added: Int, val skipped: List<String>)

/**
 * Projects saved on the phone (Room) with their files (one folder per project). IDs are stable
 * UUIDs, so every later step (scenes, jobs, downloads) can refer to a project unambiguously.
 */
class ProjectRepository(
    private val dao: ProjectDao,
    private val files: ProjectFiles,
    private val clock: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** All projects, most recently changed first. */
    val projects: Flow<List<Project>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }.distinctUntilChanged()

    fun project(id: String): Flow<Project?> = dao.observe(id).map { it?.toModel() }.distinctUntilChanged()

    fun references(projectId: String): Flow<List<ProjectReference>> =
        dao.observeReferences(projectId).map { list -> list.map { it.toModel() } }

    /** Validates [request] and saves it as a Draft. */
    suspend fun create(request: NewProjectRequest): CreateResult = withContext(ioDispatcher) {
        val problems = ProjectRules.problems(request)
        if (problems.isNotEmpty()) return@withContext CreateResult.Invalid(problems)
        val now = clock()
        val entity = ProjectEntity(
            id = newId(),
            title = ProjectRules.resolveTitle(request),
            idea = request.idea.trim(),
            profileId = request.profileId,
            format = request.format.name,
            durationSeconds = request.durationSeconds,
            language = request.language,
            state = ProjectState.Draft.name,
            createdAt = now,
            updatedAt = now,
        )
        dao.insert(entity)
        CreateResult.Created(ProjectRow(entity, 0).toModel())
    }

    /** Renames a project. Blank or over-long titles are refused. */
    suspend fun rename(id: String, title: String): Boolean = withContext(ioDispatcher) {
        val clean = title.trim()
        if (clean.isEmpty() || clean.length > ProjectRules.MAX_TITLE_LENGTH) return@withContext false
        val current = dao.get(id) ?: return@withContext false
        dao.update(current.copy(title = clean, updatedAt = clock())) == 1
    }

    /** Copies a project and its files. The copy starts again as a Draft. */
    suspend fun duplicate(id: String): Project? = withContext(ioDispatcher) {
        val source = dao.get(id) ?: return@withContext null
        val now = clock()
        val copyId = newId()
        val title = "${source.title} (copy)".take(ProjectRules.MAX_TITLE_LENGTH)
        val copy = source.copy(id = copyId, title = title, state = ProjectState.Draft.name, createdAt = now, updatedAt = now)
        dao.insert(copy)
        files.copyProject(id, copyId)
        val references = dao.references(id)
        references.forEach { dao.insertReference(it.copy(id = newId(), projectId = copyId)) }
        ProjectRow(copy, references.size).toModel()
    }

    /** Deletes a project, its references and its folder. */
    suspend fun delete(id: String): Boolean = withContext(ioDispatcher) {
        val deleted = dao.deleteProject(id) == 1
        if (deleted) files.deleteProject(id)
        deleted
    }

    /**
     * Copies picked images into the project. Only JPEG, PNG, WebP and HEIC images up to
     * [MAX_REFERENCE_BYTES] are accepted, and at most [MAX_REFERENCES] per project.
     */
    suspend fun addReferences(projectId: String, sources: List<ReferenceSource>): AddReferencesResult = withContext(ioDispatcher) {
        dao.get(projectId) ?: return@withContext AddReferencesResult(0, listOf("The project no longer exists."))
        var count = dao.references(projectId).size
        var added = 0
        val skipped = mutableListOf<String>()
        for (source in sources) {
            val extension = AcceptedImageTypes[source.mimeType?.lowercase()]
            when {
                count >= MAX_REFERENCES -> { skipped += "Only $MAX_REFERENCES reference images fit in one project."; break }
                extension == null -> { skipped += "Only JPEG, PNG, WebP and HEIC images can be used."; continue }
            }
            val id = newId()
            val fileName = "$id.$extension"
            try {
                val size = files.copyReference(projectId, fileName, source, MAX_REFERENCE_BYTES)
                dao.insertReference(ReferenceEntity(id, projectId, fileName, source.mimeType!!.lowercase(), size, clock()))
                count++
                added++
            } catch (e: ProjectFiles.TooLargeException) {
                skipped += "An image was larger than ${MAX_REFERENCE_BYTES / (1024 * 1024)} MB."
            } catch (e: java.io.IOException) {
                skipped += e.message ?: "An image could not be read."
            } catch (e: SecurityException) {
                skipped += "Access to an image was refused."
            }
        }
        if (added > 0) dao.get(projectId)?.let { dao.update(it.copy(updatedAt = clock())) }
        AddReferencesResult(added, skipped.distinct())
    }

    suspend fun removeReference(referenceId: String): Boolean = withContext(ioDispatcher) {
        val reference = dao.reference(referenceId) ?: return@withContext false
        dao.deleteReference(referenceId)
        files.deleteReference(reference.projectId, reference.fileName)
        true
    }

    private fun ReferenceEntity.toModel() = ProjectReference(
        id = id,
        projectId = projectId,
        path = files.referenceFile(projectId, fileName).path,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        addedAtMillis = addedAt,
    )

    companion object {
        const val MAX_REFERENCES = 8
        const val MAX_REFERENCE_BYTES = 15L * 1024 * 1024
        private val AcceptedImageTypes = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "image/webp" to "webp",
            "image/heic" to "heic",
            "image/heif" to "heif",
        )

        internal fun create(database: GoFlowDatabase, filesDir: File): ProjectRepository =
            ProjectRepository(database.projects(), ProjectFiles(File(filesDir, "projects")))

        /** The app's projects: the database `goflow.db` and one folder per project in private storage. */
        fun open(context: Context): ProjectRepository = create(GoFlowDatabase.create(context), context.filesDir)

        /** Projects kept in memory, with files under [filesDir]; for tests. */
        fun inMemory(context: Context, filesDir: File): ProjectRepository = create(GoFlowDatabase.inMemory(context), filesDir)
    }
}

internal fun ProjectRow.toModel(): Project = Project(
    id = project.id,
    title = project.title,
    idea = project.idea,
    profileId = project.profileId,
    format = enumValueOrNull<VideoFormat>(project.format) ?: VideoFormat.Landscape,
    durationSeconds = project.durationSeconds,
    language = project.language,
    // An unknown stored state (from a newer app version) is shown as needing attention, never hidden.
    state = enumValueOrNull<ProjectState>(project.state) ?: ProjectState.NeedsAttention,
    createdAtMillis = project.createdAt,
    updatedAtMillis = project.updatedAt,
    referenceCount = referenceCount,
)

private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? = enumValues<T>().firstOrNull { it.name == name }
