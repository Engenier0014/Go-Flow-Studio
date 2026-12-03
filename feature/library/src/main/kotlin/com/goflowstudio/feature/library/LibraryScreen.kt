package com.goflowstudio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassChip
import com.goflowstudio.core.designsystem.component.GlassEmptyState
import com.goflowstudio.core.designsystem.component.GlassIconTile
import com.goflowstudio.core.designsystem.component.GlassScreen
import com.goflowstudio.core.designsystem.component.GlassScreenHeader
import com.goflowstudio.core.designsystem.component.GlassTextField
import com.goflowstudio.core.designsystem.component.GlassTopBar
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

enum class LibraryGroup(val label: String) {
    All("All"),
    Projects("Projects"),
    Visuals("Visuals"),
    Audio("Audio"),
    Exports("Exports"),
}

data class LibraryCategory(
    val key: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val group: LibraryGroup,
    val phase: Int,
)

val LibraryCategories: List<LibraryCategory> = listOf(
    LibraryCategory("projects", "Projects", "Every video project and its approvals", GoFlowIcons.Folder, LibraryGroup.Projects, 2),
    LibraryCategory("scripts", "Scripts and storyboards", "Approved scripts, scene lists and prompts", GoFlowIcons.Document, LibraryGroup.Projects, 5),
    LibraryCategory("images", "Generated images", "Images downloaded from Google Flow", GoFlowIcons.Image, LibraryGroup.Visuals, 6),
    LibraryCategory("videos", "Generated videos", "Clips downloaded from Google Flow", GoFlowIcons.Video, LibraryGroup.Visuals, 6),
    LibraryCategory("references", "Reference images", "Characters, places and styles you add", GoFlowIcons.Layers, LibraryGroup.Visuals, 5),
    LibraryCategory("voice", "Voice-overs", "Narration made with ElevenLabs", GoFlowIcons.Mic, LibraryGroup.Audio, 7),
    LibraryCategory("music", "Music and sound", "Tracks and effects you import", GoFlowIcons.Music, LibraryGroup.Audio, 7),
    LibraryCategory("renders", "Renders", "Finished videos that passed quality checks", GoFlowIcons.Film, LibraryGroup.Exports, 8),
    LibraryCategory("delivery", "Delivery packages", "Video, thumbnail, title and description", GoFlowIcons.Package, LibraryGroup.Exports, 9),
)

/** Categories matching [group] and a case-insensitive [query] on title or description. */
fun filterCategories(categories: List<LibraryCategory>, group: LibraryGroup, query: String): List<LibraryCategory> {
    val q = query.trim()
    return categories.filter { category ->
        (group == LibraryGroup.All || category.group == group) &&
            (q.isEmpty() || category.title.contains(q, ignoreCase = true) || category.description.contains(q, ignoreCase = true))
    }
}

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    val spacing = GoFlowTheme.spacing
    val screenPadding = Modifier.padding(horizontal = spacing.screen)
    val query = rememberTextFieldState()
    var group by rememberSaveable { mutableStateOf(LibraryGroup.All) }
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val results = filterCategories(LibraryCategories, group, query.text.toString())

    GlassScreen(
        modifier = modifier,
        testTag = "library_list",
        topBar = { scroll -> GlassTopBar(scrolled = scroll.scrolled, title = if (scroll.pastHeader) "Library" else null) },
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = "Library",
                subtitle = "Everything your projects produce, in one place.",
                modifier = screenPadding.padding(top = spacing.sm),
            )
        }
        item(key = "search") {
            GlassTextField(
                state = query,
                placeholder = "Search the library",
                leadingIcon = GoFlowIcons.Search,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = { focus.clearFocus() },
                clearLabel = "Clear search",
                modifier = screenPadding.padding(top = spacing.xl).fillMaxWidth().testTag("library_search"),
            )
        }
        item(key = "groups") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.screen),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.padding(top = spacing.md),
            ) {
                items(LibraryGroup.entries, key = { it.name }) { option ->
                    GlassChip(text = option.label, selected = option == group, onClick = { group = option })
                }
            }
        }
        if (results.isEmpty()) {
            item(key = "no_results") {
                GlassCard(modifier = screenPadding.padding(top = spacing.xl)) {
                    GlassEmptyState(
                        icon = GoFlowIcons.Search,
                        title = "No matches",
                        message = "Nothing in the library matches “${query.text}”.",
                        action = {
                            GlassButton(
                                "Clear search",
                                onClick = { query.clearText(); group = LibraryGroup.All },
                                style = GlassButtonStyle.Secondary,
                            )
                        },
                    )
                }
            }
        } else {
            results.chunked(2).forEachIndexed { rowIndex, row ->
                item(key = "row_$rowIndex" + row.joinToString { it.key }) {
                    // Tiles in a row share one height, so their titles line up along the bottom.
                    Row(
                        screenPadding.padding(top = if (rowIndex == 0) spacing.xl else spacing.md).height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        row.forEach { category ->
                            CategoryTile(
                                category,
                                onClick = { openKey = category.key },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    LibraryCategories.firstOrNull { it.key == openKey }?.let { category ->
        GlassBottomSheet(onDismissRequest = { openKey = null }, title = category.title, modifier = Modifier.testTag("category_sheet")) {
            GlassEmptyState(
                icon = category.icon,
                title = "Nothing here yet",
                message = "${category.description}. They appear here once Phase ${category.phase} adds them.",
            )
        }
    }
}

@Composable
private fun CategoryTile(category: LibraryCategory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.defaultMinSize(minHeight = TileMinHeight).testTag("category_${category.key}"),
        onClick = onClick,
        onClickLabel = "Open ${category.title}",
        contentPadding = PaddingValues(14.dp),
    ) {
        GlassIconTile(category.icon, size = 42.dp)
        Spacer(Modifier.weight(1f).heightIn(min = 14.dp))
        Text(category.title, style = GoFlowTheme.typography.titleSmall, color = GoFlowTheme.colors.textPrimary)
        Text(
            "Empty · Phase ${category.phase}",
            style = GoFlowTheme.typography.bodySmall,
            color = GoFlowTheme.colors.textSecondary,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** Fits the icon, a two-line title and the subtitle, so every tile is the same height at the default font size. */
private val TileMinHeight = 146.dp
