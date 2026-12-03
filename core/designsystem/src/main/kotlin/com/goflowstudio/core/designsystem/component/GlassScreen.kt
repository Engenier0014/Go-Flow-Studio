package com.goflowstudio.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import com.goflowstudio.core.designsystem.glass.glassContentSource

/** Scroll facts a top bar needs. */
class GlassScreenScroll internal constructor(private val state: LazyListState) {
    /** Content has moved under the top bar. */
    val scrolled: Boolean by derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 4 }

    /** The first item (usually the large title) has scrolled away. */
    val pastHeader: Boolean by derivedStateOf {
        state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 96
    }
}

/**
 * Layout for a top-level screen: scrolling content registered as a glass source, with a pinned
 * [topBar] floating above it and room left for the bottom navigation.
 */
@Composable
fun GlassScreen(
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    bottomPadding: Dp = GlassBottomNavigationDefaults.ContentPadding,
    testTag: String = "screen_list",
    topBar: @Composable (GlassScreenScroll) -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val scroll = remember(listState) { GlassScreenScroll(listState) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + GlassTopBarHeight
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + bottomPadding
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().glassContentSource().testTag(testTag),
            contentPadding = PaddingValues(top = top, bottom = bottom),
            content = content,
        )
        topBar(scroll)
    }
}
