package com.goflowstudio.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.goflowstudio.core.data.AppearanceRepository
import com.goflowstudio.core.data.BrowserAppSource
import com.goflowstudio.core.data.ConnectivitySource
import com.goflowstudio.core.data.LaunchResult
import com.goflowstudio.core.data.StorageRepository
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.data.project.CreateResult
import com.goflowstudio.core.data.project.ProjectRepository
import com.goflowstudio.core.model.NewProjectRequest
import com.goflowstudio.core.model.Project
import com.goflowstudio.feature.browser.BrowserActions
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** A Pixel 7-sized phone: 411 × 914 dp at 420 dpi. */
const val PHONE = "w411dp-h914dp-normal-long-notround-any-420dpi-keyshidden-nonav"

class FakeConnectivity(initial: Boolean = true) : ConnectivitySource {
    val state = MutableStateFlow(initial)
    override val online: Flow<Boolean> = state
    override fun isOnlineNow(): Boolean = state.value
}

class FakeBrowsers(var installedLemur: String? = null, var anyBrowser: Boolean = true) : BrowserAppSource {
    override fun lemurVersion(): String? = installedLemur
    override fun anyBrowserAvailable(): Boolean = anyBrowser
}

class RecordingBrowserActions : BrowserActions {
    val calls = mutableListOf<String>()
    var result: LaunchResult = LaunchResult.Opened(usedPreferredApp = true)
    override fun openFlow(preferLemur: Boolean): LaunchResult = result.also { calls += "openFlow(preferLemur=$preferLemur)" }
    override fun openLemurListing(): LaunchResult = result.also { calls += "openLemurListing" }
}

/**
 * The real app wired to fakes. Device checks run on the main thread, so Compose's idling covers
 * them; settings are stored in [dir].
 */
class TestApp(
    dir: File,
    lemur: String? = null,
    online: Boolean = true,
    storageDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    val connectivity = FakeConnectivity(online)
    val browsers = FakeBrowsers(installedLemur = lemur)
    val actions = RecordingBrowserActions()
    val appearance = AppearanceRepository(
        PreferenceDataStoreFactory.create(scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)) {
            File(dir, "appearance.preferences_pb")
        },
    )
    val container = AppContainer(
        systemStatus = SystemStatusRepository(
            connectivity = connectivity,
            browsers = browsers,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            ioDispatcher = Dispatchers.Main.immediate,
            minimumCheckMillis = 0,
        ),
        appearance = appearance,
        storage = StorageRepository(ApplicationProvider.getApplicationContext(), storageDispatcher),
        browserActions = actions,
        projects = ProjectRepository.inMemory(ApplicationProvider.getApplicationContext(), File(dir, "files")),
        appVersion = "0.2.0 (2)",
    )
    val projects: ProjectRepository get() = container.projects

    /** Every saved project, read straight from the repository. */
    fun savedProjects(): List<Project> = runBlocking { projects.projects.first() }

    /** Saves a project as the New Video screen would, and returns its ID. */
    fun createProject(idea: String, title: String = "", profileId: String? = null): String = runBlocking {
        (projects.create(NewProjectRequest(idea = idea, title = title, profileId = profileId)) as CreateResult.Created).project.id
    }
}

typealias AppRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/**
 * Waits for [condition], running the main looper between checks. (`waitUntil` does not run it
 * under Robolectric, yet resumed coroutines and DataStore edits from the UI run there.)
 */
fun ComposeTestRule.await(timeoutMillis: Long = 10_000, describe: () -> String = { "condition" }, condition: () -> Boolean) {
    val deadline = System.nanoTime() + timeoutMillis * 1_000_000
    while (true) {
        waitForIdle()
        if (condition()) return
        if (System.nanoTime() > deadline) throw AssertionError("Timed out after $timeoutMillis ms waiting for ${describe()}")
        Thread.sleep(10)
    }
}

/**
 * Shows the app and waits until the saved appearance has been read, Home is on screen and its
 * saved projects have loaded (they change the layout below the fold).
 */
fun AppRule.launch(app: TestApp) {
    setContent { GoFlowRoot(app.container) }
    waitForTag("create_new_video")
    await(describe = { "the saved projects to load" }) { onAllNodesWithTag("continue_loading").fetchSemanticsNodes().isEmpty() }
}

/** A dock item. Only the selected item shows its label, so items are found by their spoken name. */
fun AppRule.navItem(label: String): SemanticsNodeInteraction =
    onNode(hasContentDescription(label) and hasAnyAncestor(hasTestTag("bottom_navigation")))

fun AppRule.pressBack() {
    activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    waitForIdle()
}

/** Runs the node's custom accessibility action named [label], as TalkBack would. */
@OptIn(ExperimentalTestApi::class)
fun SemanticsNodeInteraction.performCustomAction(label: String): SemanticsNodeInteraction = performCustomAccessibilityActionWithLabel(label)

/** Nodes whose test tag starts with [prefix]. */
fun hasTestTagPrefix(prefix: String): SemanticsMatcher =
    SemanticsMatcher("test tag starting with '$prefix'") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

fun ComposeTestRule.waitForTag(tag: String) =
    await(describe = { "a node tagged '$tag'" }) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

/**
 * Scrolls [list] until the node matching [matcher] sits in the middle of the screen. Lists run
 * under the floating top bar and bottom navigation, and a tap there would reach the bar instead.
 * Returns whether the list moved.
 */
fun AppRule.bringToCenter(list: String, matcher: SemanticsMatcher): Boolean {
    onNodeWithTag(list).performScrollToNode(matcher)
    waitForIdle()
    val listBounds = onNodeWithTag(list).fetchSemanticsNode().boundsInRoot
    val target = onNode(matcher).fetchSemanticsNode().boundsInRoot
    val delta = target.center.y - listBounds.center.y
    var moved = false
    if (abs(delta) > 1f) {
        onNodeWithTag(list).performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> moved = scroll(0f, delta) }
        waitForIdle()
    }
    return moved
}

/** Opens Settings and waits until app storage has been measured (the card sits below the fold). */
/**
 * Clicks through the node's click action instead of a simulated touch. Screenshot tests use it:
 * Robolectric never runs the platform ripple's exit animation, so a touched item would keep a
 * frozen highlight in the image. Behaviour tests use performClick, which also checks hit testing.
 */
fun SemanticsNodeInteraction.tap(): SemanticsNodeInteraction = performSemanticsAction(SemanticsActions.OnClick)

fun AppRule.openSettingsWithStorage(click: SemanticsNodeInteraction.() -> Unit = { performClick() }) {
    navItem("Settings").click()
    waitForTag("settings_list")
    bringToCenter("settings_list", hasTestTag("clear_cache"))
    waitForTag("storage_total")
}
