package com.goflowstudio.feature.project

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goflowstudio.core.designsystem.art.LocalImage
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassChip
import com.goflowstudio.core.designsystem.component.GlassIconButton
import com.goflowstudio.core.designsystem.component.GlassIconButtonStyle
import com.goflowstudio.core.designsystem.component.GlassSegmentedControl
import com.goflowstudio.core.designsystem.component.GlassSpinner
import com.goflowstudio.core.designsystem.component.GlassTextField
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.glass.glass
import com.goflowstudio.core.designsystem.glass.glassContentSource
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GlassTone
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.BuiltInProfile
import com.goflowstudio.core.model.DurationOptions
import com.goflowstudio.core.model.Languages
import com.goflowstudio.core.model.ProjectRules
import com.goflowstudio.core.model.VideoFormat
import com.goflowstudio.core.model.formatDuration

@Composable
fun NewVideoRoute(
    viewModel: NewVideoViewModel,
    onBack: () -> Unit,
    onCreated: (projectId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val created by rememberUpdatedState(onCreated)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is NewVideoEvent.Created -> {
                    event.skipped?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                    created(event.projectId)
                }
            }
        }
    }

    val pickPictures = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICK)) { uris ->
        if (uris.isNotEmpty()) viewModel.addImages(uris)
    }
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(viewModel::addDictation)
        }
    }

    NewVideoScreen(
        state = state,
        idea = viewModel.idea,
        title = viewModel.title,
        onBack = onBack,
        onSelectProfile = viewModel::selectProfile,
        onSelectFormat = viewModel::selectFormat,
        onSelectDuration = viewModel::selectDuration,
        onSelectLanguage = viewModel::selectLanguage,
        onAddPictures = {
            pickPictures.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePicture = viewModel::removeImage,
        onDictate = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLanguageTag(state.language))
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe your video")
            try {
                dictate.launch(intent)
            } catch (e: ActivityNotFoundException) {
                viewModel.showNotice("Voice typing is not available on this phone. You can type your idea instead.")
            }
        },
        onUseExample = viewModel::useExample,
        onCreate = viewModel::create,
        modifier = modifier,
    )
}

/**
 * Describe it, then create (docs/UX_PLAN.md §4.2). Options scroll above a composer card that stays
 * on top of the keyboard, as in the reference's prompt card: the idea, its pictures and the dock
 * with add-pictures, dictate and the white create button.
 */
@Composable
fun NewVideoScreen(
    state: NewVideoUiState,
    idea: TextFieldState,
    title: TextFieldState,
    onBack: () -> Unit,
    onSelectProfile: (String?) -> Unit,
    onSelectFormat: (VideoFormat) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onAddPictures: () -> Unit,
    onRemovePicture: (Uri) -> Unit,
    onDictate: () -> Unit,
    onUseExample: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = GoFlowTheme.spacing
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4 } }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
    val screenPadding = Modifier.padding(horizontal = spacing.screen)

    Column(modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().glassContentSource().testTag("new_video_list"),
                contentPadding = PaddingValues(top = top, bottom = spacing.lg),
            ) {
                item(key = "headline") {
                    Text(
                        buildAnnotatedString {
                            append("What will you\n")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("create") }
                            append(" today?")
                        },
                        style = GoFlowTheme.typography.display,
                        color = GoFlowTheme.colors.textPrimary,
                        modifier = screenPadding.padding(top = spacing.sm).semantics { heading() },
                    )
                }
                item(key = "styles") {
                    Column(Modifier.padding(top = spacing.xl), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        FieldLabel("Style", screenPadding)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.screen),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            items(StyleOptions, key = { it?.id ?: "none" }) { profile ->
                                GlassChip(
                                    text = profile?.title ?: "Any idea",
                                    selected = state.profileId == profile?.id,
                                    onClick = { onSelectProfile(profile?.id) },
                                    role = androidx.compose.ui.semantics.Role.RadioButton,
                                    modifier = Modifier.testTag("style_${profile?.id ?: "none"}"),
                                )
                            }
                        }
                        Text(
                            state.profile?.let { "${it.tagline}. ${it.highlights.joinToString(" · ")}." }
                                ?: "No editing profile: the AI Director chooses the pacing and look from your idea.",
                            style = GoFlowTheme.typography.bodySmall,
                            color = GoFlowTheme.colors.textSecondary,
                            modifier = screenPadding,
                        )
                    }
                }
                if (idea.text.isEmpty()) {
                    item(key = "examples") {
                        Examples(examplesFor(state.profile), onUseExample, screenPadding.padding(top = spacing.xl))
                    }
                }
                item(key = "details") {
                    DetailsCard(state, title, onSelectFormat, onSelectDuration, onSelectLanguage, screenPadding.padding(top = spacing.xl))
                }
                item(key = "note") {
                    Text(
                        "Saved on this phone as a draft. The AI Director plans it once an AI provider is connected (Phase 5).",
                        style = GoFlowTheme.typography.bodySmall,
                        color = GoFlowTheme.colors.textTertiary,
                        modifier = screenPadding.padding(top = spacing.lg),
                    )
                }
            }

            GlassTopBar(
                scrolled = scrolled,
                title = "New video",
                navigationIcon = { GlassIconButton(GoFlowIcons.ArrowLeft, contentDescription = "Back", onClick = onBack) },
            )
        }

        Composer(
            state = state,
            idea = idea,
            onAddPictures = onAddPictures,
            onRemovePicture = onRemovePicture,
            onDictate = onDictate,
            onCreate = onCreate,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = spacing.md, end = spacing.md, bottom = spacing.sm),
        )
    }
}

private val StyleOptions: List<BuiltInProfile?> = BuiltInProfile.entries + null

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = GoFlowTheme.typography.overline, color = GoFlowTheme.colors.textSecondary, modifier = modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Examples(examples: List<String>, onUse: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(GoFlowTheme.spacing.sm)) {
        FieldLabel("Try an idea")
        examples.forEachIndexed { index, example ->
            GlassCard(
                onClick = { onUse(example) },
                onClickLabel = "Use this idea",
                shape = GoFlowTheme.shapes.medium,
                tone = GlassTone.Subtle,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth().testTag("example_$index"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.material3.Icon(GoFlowIcons.Bulb, null, Modifier.size(18.dp), tint = GoFlowTheme.colors.accent)
                    Text(example, style = GoFlowTheme.typography.body, color = GoFlowTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsCard(
    state: NewVideoUiState,
    title: TextFieldState,
    onSelectFormat: (VideoFormat) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = GoFlowTheme.spacing
    GlassCard(modifier.fillMaxWidth(), shape = GoFlowTheme.shapes.extraLarge, contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            FieldLabel("Format")
            GlassSegmentedControl(
                options = VideoFormat.entries,
                selected = state.format,
                onSelect = onSelectFormat,
                label = { it.label },
                modifier = Modifier.testTag("format"),
            )
            Text(state.format.description, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
        }
        Spacer(Modifier.height(spacing.xl))
        FieldLabel("Length")
        FlowRow(
            Modifier.padding(top = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            DurationOptions.forEach { seconds ->
                GlassChip(
                    text = formatDuration(seconds),
                    selected = state.durationSeconds == seconds,
                    onClick = { onSelectDuration(seconds) },
                    role = androidx.compose.ui.semantics.Role.RadioButton,
                    modifier = Modifier.testTag("duration_$seconds"),
                )
            }
        }
        Spacer(Modifier.height(spacing.xl))
        FieldLabel("Language")
        FlowRow(
            Modifier.padding(top = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Languages.forEach { language ->
                GlassChip(
                    text = language,
                    selected = state.language == language,
                    onClick = { onSelectLanguage(language) },
                    role = androidx.compose.ui.semantics.Role.RadioButton,
                )
            }
        }
        Spacer(Modifier.height(spacing.xl))
        FieldLabel("Title (optional)")
        GlassTextField(
            state = title,
            placeholder = "Made from your idea if left empty",
            modifier = Modifier.fillMaxWidth().padding(top = spacing.sm).testTag("title_field"),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}

@Composable
private fun Composer(
    state: NewVideoUiState,
    idea: TextFieldState,
    onAddPictures: () -> Unit,
    onRemovePicture: (Uri) -> Unit,
    onDictate: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GoFlowTheme.colors
    val typography = GoFlowTheme.typography
    Column(
        modifier
            .fillMaxWidth()
            .glass(GoFlowTheme.shapes.extraLarge, GlassTone.Raised)
            .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)
            .testTag("composer"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.pendingImages.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("pending_pictures")) {
                items(state.pendingImages, key = { it.toString() }) { uri ->
                    Box(Modifier.size(64.dp)) {
                        LocalImage(uri, contentDescription = "Reference picture", modifier = Modifier.fillMaxSize().clip(GoFlowTheme.shapes.small), maxSizePx = 192)
                        GlassIconButton(
                            GoFlowIcons.Close,
                            contentDescription = "Remove picture",
                            onClick = { onRemovePicture(uri) },
                            size = 24.dp,
                            modifier = Modifier.align(Alignment.TopEnd),
                        )
                    }
                }
            }
        }
        BasicTextField(
            state = idea,
            modifier = Modifier.fillMaxWidth().padding(end = 6.dp).testTag("idea_field").semantics { contentDescription = "Your idea" },
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 6),
            textStyle = typography.bodyLarge.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorator = { inner ->
                Box {
                    if (idea.text.isEmpty()) {
                        Text("Describe your video: the story, who it's for, the mood…", style = typography.bodyLarge, color = colors.textTertiary)
                    }
                    inner()
                }
            },
        )
        val message = state.problems.firstOrNull()?.message ?: state.notice
        if (message != null) {
            Text(
                message,
                style = typography.bodySmall,
                color = if (state.problems.isNotEmpty()) colors.critical else colors.warning,
                modifier = Modifier.testTag("composer_message"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconButton(GoFlowIcons.Image, contentDescription = "Add reference pictures", onClick = onAddPictures, size = 44.dp)
            GlassIconButton(GoFlowIcons.Mic, contentDescription = "Speak your idea", onClick = onDictate, size = 44.dp)
            Text(
                "${idea.text.length} / ${ProjectRules.MAX_IDEA_LENGTH}",
                style = typography.labelSmall,
                color = if (idea.text.length > ProjectRules.MAX_IDEA_LENGTH) colors.critical else colors.textTertiary,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            if (state.saving) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                    GlassSpinner(color = colors.onPrimary)
                }
            } else {
                GlassIconButton(
                    GoFlowIcons.SparkleFilled,
                    contentDescription = "Create video",
                    onClick = onCreate,
                    style = GlassIconButtonStyle.Primary,
                    size = 52.dp,
                    modifier = Modifier.testTag("create_project"),
                )
            }
        }
    }
}

/** The speech-recognition language for a project language. */
internal fun speechLanguageTag(language: String): String = when (language) {
    "Urdu" -> "ur-PK"
    "Arabic" -> "ar-SA"
    "Hindi" -> "hi-IN"
    else -> "en-US"
}

private const val MAX_PICK = 8
