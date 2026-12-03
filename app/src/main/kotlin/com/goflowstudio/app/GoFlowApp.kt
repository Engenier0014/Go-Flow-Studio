package com.goflowstudio.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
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
import com.goflowstudio.feature.project.NewVideoRoute
import com.goflowstudio.feature.project.NewVideoViewModel
import com.goflowstudio.feature.project.ProjectRoute
import com.goflowstudio.feature.project.ProjectViewModel
import com.goflowstudio.feature.settings.ComponentGalleryScreen
import com.goflowstudio.feature.settings.SettingsRoute
import com.goflowstudio.feature.settings.SettingsViewModel
import com.goflowstudio.feature.studio.StudioRoute
import com.goflowstudio.feature.studio.StudioViewModel
import java.util.UUID

/** The five destinations of the bottom navigation. */
enum class TopDestination(val label: String, val icon: ImageVector) {
    Home("Home", GoFlowIcons.Home),
    Studio("Studio", GoFlowIcons.Studio),
    Browser("Browser", GoFlowIcons.Browser),
    Library("Library", GoFlowIcons.Library),
    Settings("Settings", GoFlowIcons.Settings),
}

private val NavItems = TopDestination.entries.map { GlassNavItem(key = it.name, label = it.label, icon = it.icon) }

/**
 * Full-screen flows shown above the tabs, without the dock. Each opened route has its own [id],
 * which scopes its view models and saved state; both are dropped when the route is closed.
 */
@Immutable
sealed interface Route {
    val id: String

    data class NewVideo(override val id: String, val profileId: String?) : Route
    data class ProjectBoard(override val id: String, val projectId: String) : Route
    data class Gallery(override val id: String) : Route
}

internal fun Route.encode(): String = when (this) {
    is Route.NewVideo -> "new|$id|${profileId.orEmpty()}"
    is Route.ProjectBoard -> "project|$id|$projectId"
    is Route.Gallery -> "gallery|$id|"
}

internal fun decodeRoute(value: String): Route? {
    val parts = value.split('|')
    if (parts.size != 3 || parts[1].isEmpty()) return null
    val (kind, id, argument) = parts
    return when (kind) {
        "new" -> Route.NewVideo(id, argument.ifEmpty { null })
        "project" -> if (argument.isEmpty()) null else Route.ProjectBoard(id, argument)
        "gallery" -> Route.Gallery(id)
        else -> null
    }
}

private fun newRouteId(): String = UUID.randomUUID().toString()

private val RouteStackSaver = listSaver<SnapshotStateList<Route>, String>(
    save = { stack -> stack.map { it.encode() } },
    restore = { saved -> saved.mapNotNull(::decodeRoute).toMutableStateList() },
)

/** What fills the screen: a tab (depth 0) or an open route (depth 1 and up). */
@Immutable
private sealed interface Screen {
    val key: String
    val depth: Int

    data class Tab(val destination: TopDestination) : Screen {
        override val key: String get() = destination.name
        override val depth: Int get() = 0
    }

    data class Open(val route: Route, override val depth: Int) : Screen {
        override val key: String get() = route.id
    }
}

/** View model stores of open routes. Survives configuration changes, like the activity's own store. */
class RouteViewModelStores : ViewModel() {
    private val stores = mutableMapOf<String, ViewModelStore>()

    fun owner(id: String): ViewModelStoreOwner {
        val store = stores.getOrPut(id) { ViewModelStore() }
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    fun clear(id: String) {
        stores.remove(id)?.clear()
    }

    override fun onCleared() {
        stores.values.forEach { it.clear() }
        stores.clear()
    }
}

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
    val stack = rememberSaveable(saver = RouteStackSaver) { mutableStateListOf() }
    val screens = rememberSaveableStateHolder()
    val stores: RouteViewModelStores = viewModel()
    val reducedMotion = GoFlowTheme.reducedMotion

    val navigator = remember(stack) {
        object : Navigator {
            override fun open(route: Route) {
                stack.add(route)
            }

            override fun replaceTop(route: Route) {
                if (stack.isEmpty()) stack.add(route) else stack[stack.lastIndex] = route
            }

            override fun close() {
                stack.removeLastOrNull()
            }
        }
    }

    // Back closes the open route first, then returns to Home from any other tab.
    BackHandler(enabled = stack.isEmpty() && destination != TopDestination.Home) { destination = TopDestination.Home }
    BackHandler(enabled = stack.isNotEmpty()) { navigator.close() }

    val current: Screen = stack.lastOrNull()?.let { Screen.Open(it, stack.size) } ?: Screen.Tab(destination)

    GlassBackdrop(modifier.testTag("app_root")) {
        AnimatedContent(
            targetState = current,
            contentKey = { it.key },
            transitionSpec = { screenTransition(initialState, targetState, reducedMotion) },
            label = "screen",
        ) { screen ->
            screens.SaveableStateProvider(screen.key) {
                Box(Modifier.fillMaxSize()) {
                    when (screen) {
                        is Screen.Tab -> DestinationContent(
                            destination = screen.destination,
                            container = container,
                            navigate = { destination = it },
                            navigator = navigator,
                        )
                        is Screen.Open -> {
                            val route = screen.route
                            val owner = remember(route.id) { stores.owner(route.id) }
                            DisposableEffect(route.id) {
                                onDispose {
                                    // Closed (not merely recreated): drop its view models and saved state.
                                    if (stack.none { it.id == route.id }) {
                                        stores.clear(route.id)
                                        screens.removeState(route.id)
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                                RouteContent(route, container, navigator)
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = stack.isEmpty(),
            enter = if (reducedMotion) EnterTransition.None else slideInVertically(tween(200)) { it } + fadeIn(tween(200)),
            exit = if (reducedMotion) ExitTransition.None else slideOutVertically(tween(160)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            GlassBottomNavigation(
                items = NavItems,
                selectedKey = destination.name,
                onSelect = { item -> destination = TopDestination.valueOf(item.key) },
                modifier = Modifier.testTag("bottom_navigation"),
            )
        }
    }
}

/** Opens and closes full-screen routes. */
interface Navigator {
    fun open(route: Route)

    /** Replaces the top route, for example New Video with the project it created. */
    fun replaceTop(route: Route)

    fun close()
}

/** Tabs fade; routes slide in a little from the right when opened and back out when closed. */
private fun screenTransition(from: Screen, to: Screen, reduced: Boolean): ContentTransform = when {
    reduced -> EnterTransition.None togetherWith ExitTransition.None
    to.depth > from.depth -> (slideInHorizontally(tween(220)) { it / 6 } + fadeIn(tween(220))) togetherWith fadeOut(tween(160))
    to.depth < from.depth -> fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(180)))
    else -> fadeIn(tween(180)) togetherWith fadeOut(tween(180))
}

@Composable
private fun DestinationContent(
    destination: TopDestination,
    container: AppContainer,
    navigate: (TopDestination) -> Unit,
    navigator: Navigator,
) {
    val newVideo: (String?) -> Unit = { profileId -> navigator.open(Route.NewVideo(newRouteId(), profileId)) }
    val openProject: (String) -> Unit = { projectId -> navigator.open(Route.ProjectBoard(newRouteId(), projectId)) }
    when (destination) {
        TopDestination.Home -> HomeRoute(
            viewModel = viewModel(factory = HomeViewModel.factory(container.systemStatus, container.projects.projects)),
            onCreateVideo = newVideo,
            onOpenProject = openProject,
            onOpenStudio = { navigate(TopDestination.Studio) },
            onOpenBrowser = { navigate(TopDestination.Browser) },
            onOpenSettings = { navigate(TopDestination.Settings) },
        )
        TopDestination.Studio -> StudioRoute(
            viewModel = viewModel(factory = StudioViewModel.factory(container.projects.projects)),
            onNewProject = { newVideo(null) },
            onOpenProject = openProject,
        )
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
            onOpenGallery = { navigator.open(Route.Gallery(newRouteId())) },
        )
    }
}

@Composable
private fun RouteContent(route: Route, container: AppContainer, navigator: Navigator) {
    val resolver = LocalContext.current.contentResolver
    when (route) {
        is Route.NewVideo -> NewVideoRoute(
            viewModel = viewModel(factory = NewVideoViewModel.factory(container.projects, resolver, route.profileId)),
            onBack = navigator::close,
            onCreated = { projectId -> navigator.replaceTop(Route.ProjectBoard(newRouteId(), projectId)) },
        )
        is Route.ProjectBoard -> ProjectRoute(
            viewModel = viewModel(factory = ProjectViewModel.factory(container.projects, resolver, route.projectId)),
            onBack = navigator::close,
            onOpenProject = { projectId -> navigator.replaceTop(Route.ProjectBoard(newRouteId(), projectId)) },
            onClosed = navigator::close,
        )
        is Route.Gallery -> ComponentGalleryScreen(onBack = navigator::close)
    }
}
