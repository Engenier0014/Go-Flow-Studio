package com.goflowstudio.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goflowstudio.core.designsystem.component.GlassBottomNavigation
import com.goflowstudio.core.designsystem.component.GlassNavItem
import com.goflowstudio.core.designsystem.glass.GlassBackdrop
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme
import com.goflowstudio.core.model.AppearanceSettings
import com.goflowstudio.feature.browser.BrowserRoute
import com.goflowstudio.feature.browser.BrowserViewModel
import com.goflowstudio.feature.home.HomeRoute
import com.goflowstudio.feature.home.HomeViewModel
import com.goflowstudio.feature.library.LibraryScreen
import com.goflowstudio.feature.settings.ComponentGalleryScreen
import com.goflowstudio.feature.settings.SettingsRoute
import com.goflowstudio.feature.settings.SettingsViewModel
import com.goflowstudio.feature.studio.StudioScreen

/** The five destinations of the bottom navigation. */
enum class TopDestination(val label: String, val icon: ImageVector) {
    Home("Home", GoFlowIcons.Home),
    Studio("Studio", GoFlowIcons.Studio),
    Browser("Browser", GoFlowIcons.Browser),
    Library("Library", GoFlowIcons.Library),
    Settings("Settings", GoFlowIcons.Settings),
}

private val NavItems = TopDestination.entries.map { GlassNavItem(key = it.name, label = it.label, icon = it.icon) }

/** What fills the screen: a tab, or the component gallery opened from Settings. */
private const val GalleryKey = "Gallery"

/**
 * Applies the saved appearance, then shows the app. Until the settings are read (a frame or two)
 * only the window background shows, so the glass never switches style in front of the user.
 */
@Composable
fun GoFlowRoot(container: AppContainer) {
    val appearance: AppearanceSettings? by container.appearance.settings
        .collectAsStateWithLifecycle(initialValue = null)
    val settings = appearance ?: return
    GoFlowTheme(blurMode = settings.blurMode, motionPreference = settings.motion) {
        GoFlowApp(container)
    }
}

@Composable
fun GoFlowApp(container: AppContainer, modifier: Modifier = Modifier) {
    var destination by rememberSaveable { mutableStateOf(TopDestination.Home) }
    var galleryOpen by rememberSaveable { mutableStateOf(false) }
    val screens = rememberSaveableStateHolder()
    val reducedMotion = GoFlowTheme.reducedMotion

    // Back closes the gallery first, then returns to Home from any other tab.
    BackHandler(enabled = !galleryOpen && destination != TopDestination.Home) { destination = TopDestination.Home }
    BackHandler(enabled = galleryOpen) { galleryOpen = false }

    GlassBackdrop(modifier.testTag("app_root")) {
        Crossfade(
            targetState = if (galleryOpen) GalleryKey else destination.name,
            animationSpec = if (reducedMotion) snap() else tween(durationMillis = 220),
            label = "destination",
        ) { key ->
            screens.SaveableStateProvider(key) {
                Box(Modifier.fillMaxSize()) {
                    when (key) {
                        GalleryKey -> ComponentGalleryScreen(onBack = { galleryOpen = false })
                        else -> DestinationContent(
                            destination = TopDestination.valueOf(key),
                            container = container,
                            navigate = { destination = it },
                            openGallery = { galleryOpen = true },
                        )
                    }
                }
            }
        }
        if (!galleryOpen) {
            GlassBottomNavigation(
                items = NavItems,
                selectedKey = destination.name,
                onSelect = { item -> destination = TopDestination.valueOf(item.key) },
                modifier = Modifier.align(Alignment.BottomCenter).testTag("bottom_navigation"),
            )
        }
    }
}

@Composable
private fun DestinationContent(
    destination: TopDestination,
    container: AppContainer,
    navigate: (TopDestination) -> Unit,
    openGallery: () -> Unit,
) {
    when (destination) {
        TopDestination.Home -> HomeRoute(
            viewModel = viewModel(factory = HomeViewModel.factory(container.systemStatus)),
            onOpenStudio = { navigate(TopDestination.Studio) },
            onOpenBrowser = { navigate(TopDestination.Browser) },
            onOpenSettings = { navigate(TopDestination.Settings) },
        )
        TopDestination.Studio -> StudioScreen()
        TopDestination.Browser -> BrowserRoute(
            viewModel = viewModel(factory = BrowserViewModel.factory(container.systemStatus, container.browserActions)),
        )
        TopDestination.Library -> LibraryScreen()
        TopDestination.Settings -> SettingsRoute(
            viewModel = viewModel(
                factory = SettingsViewModel.factory(container.appearance, container.storage, container.systemStatus),
            ),
            appVersion = container.appVersion,
            onOpenBrowser = { navigate(TopDestination.Browser) },
            onOpenGallery = openGallery,
        )
    }
}
