package com.goflowstudio.core.model

/** Frame shape of a video. */
enum class VideoFormat(val label: String, val description: String, val aspectRatio: Float) {
    Landscape("16:9", "YouTube and TV", 16f / 9f),
    Portrait("9:16", "Shorts and Reels", 9f / 16f),
    Square("1:1", "Feeds", 1f),
}

/** The project states of the production workflow (master prompt §13), in order. */
enum class ProjectState(val label: String) {
    Draft("Draft"),
    Planning("Planning"),
    AwaitingApproval("Awaiting approval"),
    Generating("Generating"),
    Editing("Editing"),
    Rendering("Rendering"),
    QualityCheck("Quality check"),
    FinalApproval("Final approval"),
    Delivered("Delivered"),
    NeedsAttention("Needs attention"),
    ;

    /**
     * Pipeline steps finished when a project is in this state, or `null` when the state alone
     * does not tell (a project that needs attention can be stuck at any step).
     */
    val completedSteps: Int?
        get() = when (this) {
            Draft, Planning -> 0
            AwaitingApproval -> 3
            Generating -> 4
            Editing -> 7
            Rendering -> 8
            QualityCheck -> 9
            FinalApproval -> 10
            Delivered -> PipelineStep.entries.size
            NeedsAttention -> null
        }

    /** Studio filter this state belongs to. */
    val group: ProjectGroup
        get() = when (this) {
            Draft -> ProjectGroup.Drafts
            AwaitingApproval, FinalApproval, NeedsAttention -> ProjectGroup.NeedsYou
            Delivered -> ProjectGroup.Delivered
            Planning, Generating, Editing, Rendering, QualityCheck -> ProjectGroup.InProduction
        }
}

/** Studio filters over project states. */
enum class ProjectGroup(val label: String) {
    Drafts("Drafts"),
    InProduction("In production"),
    NeedsYou("Needs you"),
    Delivered("Delivered"),
}

/** The production pipeline every project moves through, with the phase that builds each step. */
enum class PipelineStep(val title: String, val summary: String, val phase: Int) {
    Plan("Plan", "The AI Director reads your idea and decides topic, audience, tone, length and the editing profile.", 5),
    Script("Script", "A full script or lyrics with narration and dialogue, for you to edit and approve.", 5),
    Storyboard("Storyboard", "Scene by scene: framing, action, image prompt, animation prompt and voice for each scene.", 5),
    References("References", "Character, place and prop references that keep every scene consistent.", 5),
    Images("Images", "One image per scene, made in Google Flow through the browser and matched to its scene by ID.", 6),
    Videos("Videos", "Each approved image animated into a clip, downloaded and checked before the next step.", 6),
    Voice("Voice", "Narration and dialogue from ElevenLabs, measured and assigned to scenes.", 7),
    Edit("Edit", "The Editing Brain builds a timeline suited to the niche; you can correct anything.", 7),
    Render("Render", "The timeline is validated and rendered on the phone or by an optional cloud service.", 8),
    Check("Check", "Automatic checks for missing scenes, black frames, sync, silence and loudness.", 8),
    Deliver("Deliver", "The final video, thumbnail, title, description, tags and checklist for your approval.", 9),
}

/**
 * The built-in example editing profiles (master prompt §8). They are editable examples in the
 * profile manager (Phase 4); a new project can start from one.
 */
enum class BuiltInProfile(
    val id: String,
    val title: String,
    val tagline: String,
    val highlights: List<String>,
    val defaultFormat: VideoFormat,
    val defaultDurationSeconds: Int,
) {
    LittleMelodyWorld(
        id = "little-melody-world",
        title = "Little Melody World",
        tagline = "Nursery rhymes for ages 2 to 5",
        highlights = listOf("Bright 3D cartoon look", "Beat-synced lyrics", "Large captions", "No flashing effects"),
        defaultFormat = VideoFormat.Landscape,
        defaultDurationSeconds = 60,
    ),
    IslamicContent(
        id = "islamic-content",
        title = "Islamic & Quran",
        tagline = "Calm and respectful, verified text only",
        highlights = listOf("Long, calm scene holds", "Accurate Arabic text", "No automatic music", "No invented quotations"),
        defaultFormat = VideoFormat.Landscape,
        defaultDurationSeconds = 180,
    ),
    CinematicStorytelling(
        id = "cinematic-storytelling",
        title = "Cinematic Storytelling",
        tagline = "Emotional pacing and motivated cuts",
        highlights = listOf("Varied framing", "Ambience and Foley", "Music and silence", "Restrained subtitles"),
        defaultFormat = VideoFormat.Landscape,
        defaultDurationSeconds = 60,
    ),
    ;

    companion object {
        fun byId(id: String?): BuiltInProfile? = entries.firstOrNull { it.id == id }
    }
}

/** A saved video project. */
data class Project(
    val id: String,
    val title: String,
    val idea: String,
    val profileId: String?,
    val format: VideoFormat,
    val durationSeconds: Int,
    val language: String,
    val state: ProjectState,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val referenceCount: Int = 0,
) {
    val profile: BuiltInProfile? get() = BuiltInProfile.byId(profileId)

    /** The step the project is on, or `null` when it is delivered or its position is unknown. */
    val currentStep: PipelineStep?
        get() = state.completedSteps?.let { PipelineStep.entries.getOrNull(it) }
}

/** What the New Video screen collects before a project is created. */
data class NewProjectRequest(
    val idea: String,
    val title: String = "",
    val profileId: String? = null,
    val format: VideoFormat = VideoFormat.Landscape,
    val durationSeconds: Int = 60,
    val language: String = Languages.first(),
)

/** Lengths offered on the New Video screen, in seconds. */
val DurationOptions: List<Int> = listOf(30, 60, 180, 300)

/** Languages offered on the New Video screen. */
val Languages: List<String> = listOf("English", "Urdu", "Arabic", "Hindi")

fun formatDuration(seconds: Int): String = when {
    seconds < 60 -> "$seconds s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds / 60} min ${seconds % 60} s"
}

/** Validation for new projects; the repository refuses requests with any error. */
object ProjectRules {
    const val MIN_IDEA_LENGTH = 8
    const val MAX_IDEA_LENGTH = 4000
    const val MAX_TITLE_LENGTH = 60
    val DurationRange = 10..1800

    enum class Problem(val message: String) {
        IdeaTooShort("Describe your video in a few more words."),
        IdeaTooLong("Keep the idea under $MAX_IDEA_LENGTH characters."),
        TitleTooLong("Keep the title under $MAX_TITLE_LENGTH characters."),
        DurationOutOfRange("Choose a length between 10 seconds and 30 minutes."),
        UnknownProfile("That style is not available."),
    }

    fun problems(request: NewProjectRequest): List<Problem> = buildList {
        val idea = request.idea.trim()
        if (idea.length < MIN_IDEA_LENGTH) add(Problem.IdeaTooShort)
        if (idea.length > MAX_IDEA_LENGTH) add(Problem.IdeaTooLong)
        if (request.title.trim().length > MAX_TITLE_LENGTH) add(Problem.TitleTooLong)
        if (request.durationSeconds !in DurationRange) add(Problem.DurationOutOfRange)
        if (request.profileId != null && BuiltInProfile.byId(request.profileId) == null) add(Problem.UnknownProfile)
    }

    /** The title to save: the one typed, or the opening words of the idea. */
    fun resolveTitle(request: NewProjectRequest): String {
        val typed = request.title.trim()
        if (typed.isNotEmpty()) return typed
        val words = request.idea.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val builder = StringBuilder()
        for (word in words) {
            val next = if (builder.isEmpty()) word else "$builder $word"
            if (next.length > 36) break
            builder.clear().append(next)
            if (builder.split(' ').size >= 6) break
        }
        val title = builder.toString().ifEmpty { request.idea.trim().take(36) }.trimEnd('.', ',', ';', ':')
        return title.replaceFirstChar { it.uppercase() }
    }
}

/** A reference image stored in a project's folder. */
data class ProjectReference(
    val id: String,
    val projectId: String,
    /** Absolute path inside the app's private storage. */
    val path: String,
    val mimeType: String,
    val sizeBytes: Long,
    val addedAtMillis: Long,
)
