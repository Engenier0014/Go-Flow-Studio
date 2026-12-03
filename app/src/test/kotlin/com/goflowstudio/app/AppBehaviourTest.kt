package com.goflowstudio.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.goflowstudio.core.data.LaunchResult
import com.goflowstudio.core.model.AppearanceSettings
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference
import com.goflowstudio.core.model.ProjectState
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every visible control either works or is plainly disabled, and no status is invented. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class AppBehaviourTest {

    @get:Rule(order = 0)
    val folder = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun start(
        lemur: String? = null,
        online: Boolean = true,
        storageDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): TestApp = TestApp(folder.newFolder(), lemur, online, storageDispatcher).also { compose.launch(it) }

    /** Opens the production readiness sheet from its card on Home. */
    private fun openReadiness() {
        compose.bringToCenter("home_list", hasTestTag("readiness_card"))
        compose.onNodeWithTag("readiness_card").performClick()
        compose.waitForTag("readiness_sheet")
    }

    /** Checks the summary on the readiness card, which sits below the fold. */
    private fun assertReadiness(summary: String) {
        compose.bringToCenter("home_list", hasTestTag("readiness_card"))
        compose.onNode(hasTestTag("readiness_card") and hasText(summary, substring = true)).assertExists()
    }

    @Test
    fun homeShowsOnlyRealStatuses() {
        start()
        compose.navItem("Home").assertIsSelected()
        assertReadiness("0 of 6 ready")
        openReadiness()
        compose.onNode(hasTestTag("status_FlowBrowser") and hasContentDescription("Status: Not configured")).assertExists()
        compose.onNode(hasTestTag("status_AiDirector") and hasContentDescription("Status: Not configured")).assertExists()
        compose.onNode(hasTestTag("status_EditingBrain") and hasContentDescription("Status: Planned")).assertExists()
        compose.onAllNodesWithContentDescription("Status: Connected").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Status: Ready").assertCountEquals(0)
    }

    @Test
    fun installedLemurIsReadyButExtensionSupportIsNotClaimed() {
        start(lemur = "4.2.0")
        assertReadiness("1 of 6 ready")
        openReadiness()
        compose.onNode(hasTestTag("status_FlowBrowser") and hasContentDescription("Status: Ready")).assertExists()
        compose.onNodeWithText("Lemur Browser 4.2.0 is installed · extension support not tested yet").assertExists()
        compose.onNode(hasTestTag("status_FlowExtension") and hasContentDescription("Status: Not configured")).assertExists()
    }

    @Test
    fun offlineDeviceShowsTheOfflineBanner() {
        start(online = false)
        compose.bringToCenter("home_list", hasText("You're offline"))
        compose.onNodeWithText("You're offline").assertExists()
        openReadiness()
        compose.onNode(hasTestTag("status_FlowBrowser") and hasContentDescription("Status: Offline")).assertExists()
    }

    @Test
    fun statusRowOpensItsDetails() {
        start()
        openReadiness()
        compose.onNodeWithTag("status_FlowExtension").performClick()
        compose.waitForTag("component_sheet")
        compose.onNodeWithText("Phase 3").assertExists()
    }

    @Test
    fun slideToCreateSavesAProjectAndOpensItsBoard() {
        val app = start()
        compose.onNodeWithTag("create_new_video").performClick()
        compose.waitForTag("composer")
        compose.onNodeWithTag("bottom_navigation").assertDoesNotExist()
        // The front style card (Little Melody World) is chosen for the new video.
        compose.onNodeWithTag("style_little-melody-world").assertIsSelected()

        compose.onNodeWithTag("idea_field").performTextInput("A happy song about five little ducks learning to count")
        compose.onNodeWithTag("create_project").performClick()
        compose.waitForTag("project_title")
        compose.onNodeWithText("A happy song about five little").assertExists()
        compose.onNode(hasTestTag("step_Plan") and hasStateDescription("Next step")).assertExists()

        val saved = app.savedProjects()
        assertEquals(1, saved.size)
        assertEquals("little-melody-world", saved.single().profileId)
        assertEquals(ProjectState.Draft, saved.single().state)

        // Back returns to Home, where the project waits in Continue.
        compose.pressBack()
        compose.waitForTag("continue_row")
        compose.onNodeWithTag("project_${saved.single().id}").assertExists()
    }

    @Test
    fun aTooShortIdeaIsRefusedWithAReason() {
        val app = start()
        compose.onNodeWithTag("create_new_video").performClick()
        compose.waitForTag("composer")
        compose.onNodeWithTag("idea_field").performTextInput("Ducks")
        compose.onNodeWithTag("create_project").performClick()
        compose.onNodeWithText("Describe your video in a few more words.").assertExists()
        assertEquals(0, app.savedProjects().size)
        compose.pressBack()
        compose.waitForTag("home_list")
    }

    @Test
    fun theStyleDeckChoosesTheStyle() {
        start()
        compose.onNodeWithTag("style_deck_front").performCustomAction("Next style")
        compose.waitForIdle()
        compose.onNode(hasText("Islamic & Quran") and hasAnyAncestor(hasTestTag("style_deck_front"))).assertExists()
        compose.onNodeWithTag("style_deck_front").onChildren().filterToOne(hasClickAction()).performClick()
        compose.waitForTag("composer")
        compose.onNodeWithTag("style_islamic-content").assertIsSelected()
        // The Islamic profile's usual length is 3 minutes.
        compose.onNodeWithTag("duration_180").assertIsSelected()
    }

    @Test
    fun projectsCanBeRenamedDuplicatedAndDeleted() {
        val app = start()
        val id = app.createProject("A lighthouse keeper finds a message in a bottle", title = "Lighthouse")
        compose.waitForTag("project_$id")
        compose.bringToCenter("home_list", hasTestTag("project_$id"))
        compose.onNodeWithTag("project_$id").performClick()
        compose.waitForTag("project_title")

        compose.onNodeWithTag("project_menu").performClick()
        compose.onNodeWithTag("menu_rename").performClick()
        compose.waitForTag("rename_field")
        compose.onNodeWithTag("rename_field").performTextClearance()
        compose.onNodeWithTag("rename_field").performTextInput("The Lighthouse")
        compose.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()
        compose.await(describe = { "the new name" }) { compose.onAllNodesWithText("The Lighthouse").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithTag("project_menu").performClick()
        compose.onNodeWithTag("menu_duplicate").performClick()
        compose.await(describe = { "the copy's board" }) { compose.onAllNodesWithText("The Lighthouse (copy)").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(2, app.savedProjects().size)

        compose.onNodeWithTag("project_menu").performClick()
        compose.onNodeWithTag("menu_delete").performClick()
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        compose.waitForTag("home_list")
        compose.await(describe = { "the copy to be deleted" }) { app.savedProjects().size == 1 }
        assertEquals("The Lighthouse", app.savedProjects().single().title)
    }

    @Test
    fun studioListsAndFiltersProjects() {
        val app = start()
        app.createProject("A calm explanation of the five pillars for children", profileId = "islamic-content")
        app.createProject("A bedtime song about the moon and the farm animals")
        compose.navItem("Studio").performClick()
        compose.waitForTag("studio_filters")
        compose.await(describe = { "two posters" }) {
            compose.onAllNodes(hasTestTagPrefix("project_")).fetchSemanticsNodes().size == 2
        }
        compose.onNodeWithTag("filter_Delivered").performClick()
        compose.waitForTag("studio_empty")
        compose.onNodeWithText("No delivered projects").assertExists()
        compose.onNodeWithTag("filter_Drafts").performClick()
        compose.await(describe = { "the drafts" }) { compose.onAllNodes(hasTestTagPrefix("project_")).fetchSemanticsNodes().size == 2 }
        compose.onNodeWithTag("new_project_button").assertIsEnabled().performClick()
        compose.waitForTag("composer")
    }

    @Test
    fun headerButtonsOpenTheirSheets() {
        start()
        compose.onNodeWithContentDescription("Notifications").performClick()
        compose.onNodeWithText("No notifications yet").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Your studio").performClick()
        compose.onNodeWithText("Privacy and settings").performClick()
        compose.waitForIdle()
        compose.navItem("Settings").assertIsSelected()
    }

    @Test
    fun bottomNavigationAndBack() {
        start()
        for (label in listOf("Studio", "Browser", "Library", "Settings")) {
            compose.navItem(label).performClick()
            compose.waitForIdle()
            compose.navItem(label).assertIsSelected()
        }
        compose.pressBack()
        compose.navItem("Home").assertIsSelected()
        compose.onNodeWithTag("create_new_video").assertIsDisplayed()
    }

    @Test
    fun browserTabOffersLemurAndNeverClaimsProductionReady() {
        val app = start()
        compose.navItem("Browser").performClick()
        compose.waitForTag("lemur_card")

        compose.bringToCenter("browser_list", hasTestTag("get_lemur"))
        compose.onNodeWithTag("get_lemur").performClick()
        compose.bringToCenter("browser_list", hasTestTag("open_flow"))
        compose.onNodeWithTag("open_flow").performClick()
        assertEquals(listOf("openLemurListing", "openFlow(preferLemur=false)"), app.actions.calls)

        compose.onNodeWithTag("browser_list").performScrollToNode(hasTestTag("indicator_ProductionReady"))
        compose.onNode(hasTestTag("indicator_ProductionReady") and hasContentDescription("Status: Not ready")).assertExists()
        compose.onAllNodesWithContentDescription("Status: Connected").assertCountEquals(0)
    }

    @Test
    fun browserTabShowsWhyAnAppCouldNotOpen() {
        val app = start(lemur = "4.2.0")
        app.actions.result = LaunchResult.Failed("No app on this device can open web links.")
        compose.navItem("Browser").performClick()
        compose.waitForTag("open_flow")
        compose.bringToCenter("browser_list", hasTestTag("open_flow"))
        compose.onNodeWithTag("open_flow").performClick()
        compose.onNodeWithText("No app on this device can open web links.", substring = true).assertExists()
        assertEquals(listOf("openFlow(preferLemur=true)"), app.actions.calls)
    }

    @Test
    fun librarySearchFiltersAndClears() {
        start()
        compose.navItem("Library").performClick()
        compose.waitForTag("library_search")
        compose.onNodeWithTag("library_search").performTextInput("voice")
        compose.waitForIdle()
        compose.onNodeWithTag("category_voice").assertExists()
        compose.onNodeWithTag("category_images").assertDoesNotExist()

        compose.onNodeWithTag("library_search").performTextInput("zzz")
        compose.onNodeWithText("No matches").assertExists()
        compose.onNodeWithText("Clear search").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("category_images").assertExists()
    }

    @Test
    fun libraryCategoryOpensItsSheet() {
        start()
        compose.navItem("Library").performClick()
        compose.waitForTag("category_renders")
        compose.bringToCenter("library_list", hasTestTag("category_renders"))
        compose.onNodeWithTag("category_renders").performClick()
        compose.waitForTag("category_sheet")
        compose.onNodeWithText("Nothing here yet").assertExists()
    }

    @Test
    fun appearanceChoicesAreSaved() {
        val app = start()
        // Collect off the main thread: DataStore runs each edit in the caller's context, which is
        // the main thread here, so the test must not block it.
        val latest = AtomicReference<AppearanceSettings?>(null)
        val watcher = CoroutineScope(Dispatchers.IO).launch { app.appearance.settings.collect { latest.set(it) } }

        compose.navItem("Settings").performClick()
        compose.waitForTag("settings_list")
        compose.bringToCenter("settings_list", hasTestTag("blur_mode"))
        compose.onNode(hasText("Off") and hasAnyAncestor(hasTestTag("blur_mode"))).performClick()
        compose.bringToCenter("settings_list", hasTestTag("motion_mode"))
        compose.onNode(hasText("Reduced") and hasAnyAncestor(hasTestTag("motion_mode"))).performClick()

        val expected = AppearanceSettings(GlassBlurMode.Off, MotionPreference.Reduced)
        compose.await(describe = { "saved settings $expected, last seen ${latest.get()}" }) { latest.get() == expected }
        compose.onNode(hasText("Off") and hasAnyAncestor(hasTestTag("blur_mode"))).assertIsSelected()
        compose.onNode(hasText("Reduced") and hasAnyAncestor(hasTestTag("motion_mode"))).assertIsSelected()
        watcher.cancel()
    }

    @Test
    fun clearCacheAsksFirstThenReports() {
        start()
        compose.openSettingsWithStorage()
        compose.onNodeWithTag("clear_cache").assertIsEnabled().performClick()
        compose.onNodeWithText("Clear the cache?").assertExists()
        compose.onNode(hasText("Clear cache") and hasAnyAncestor(isDialog())).performClick()
        compose.await(describe = { "the cache result message" }) {
            compose.onAllNodesWithText("The cache was already empty").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Freed", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun clearCacheWaitsForTheStorageMeasurement() {
        val measuring = StandardTestDispatcher()
        start(storageDispatcher = measuring)
        compose.navItem("Settings").performClick()
        compose.waitForTag("settings_list")
        compose.bringToCenter("settings_list", hasTestTag("clear_cache"))
        compose.onNodeWithText("Measuring…").assertExists()
        compose.onNodeWithTag("clear_cache").assertIsNotEnabled()

        measuring.scheduler.advanceUntilIdle()
        compose.waitForTag("storage_total")
        compose.onNodeWithTag("clear_cache").assertIsEnabled()
    }

    @Test
    fun galleryOpensFromSettingsAndBackCloses() {
        start()
        compose.navItem("Settings").performClick()
        compose.waitForTag("settings_list")
        compose.bringToCenter("settings_list", hasTestTag("settings_gallery"))
        compose.onNodeWithTag("settings_gallery").performClick()
        compose.waitForTag("gallery_list")
        compose.onNodeWithTag("bottom_navigation").assertDoesNotExist()
        compose.pressBack()
        compose.waitForTag("settings_list")
        compose.navItem("Settings").assertIsSelected()
    }
}
