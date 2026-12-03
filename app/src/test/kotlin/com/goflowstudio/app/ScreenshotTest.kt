package com.goflowstudio.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.goflowstudio.core.data.project.CreateResult
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.NewProjectRequest
import com.goflowstudio.core.model.VideoFormat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every screen, page by page, for visual review. Images go to
 * app/build/outputs/roborazzi. Run with: ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ScreenshotTest {

    @get:Rule(order = 0)
    val folder = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun start(lemur: String? = null, online: Boolean = true, blur: GlassBlurMode = GlassBlurMode.Auto): TestApp {
        val app = TestApp(folder.newFolder(), lemur, online)
        if (blur != GlassBlurMode.Auto) runBlocking { app.appearance.setBlurMode(blur) }
        compose.launch(app)
        return app
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$OUT/$name.png")
    }

    /** Captures every window, so sheets and dialogs are included. */
    private fun screen(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("$OUT/$name.png")
    }

    /** Captures the list in [tag] from the top, one page at a time, overlapping by about a third. */
    private fun pages(tag: String, name: String, max: Int = 6) {
        shot("${name}_1")
        for (page in 2..max) {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            val range = node.config[SemanticsProperties.VerticalScrollAxisRange]
            if (range.value() >= range.maxValue() - 1f) return
            compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
                check(scroll(0f, node.size.height * 0.62f)) { "$tag did not scroll" }
            }
            shot("${name}_$page")
        }
    }

    private fun open(tab: String) {
        compose.navItem(tab).tap()
        compose.waitForIdle()
    }

    @Test
    fun home() {
        start()
        pages("home_list", "home")
    }

    @Test
    fun homeWithProjects() {
        val app = start(lemur = "4.2.0")
        app.createProject("A happy nursery rhyme about five little ducks learning to count", profileId = "little-melody-world")
        app.createProject("A calm explanation of the five pillars of Islam for children", profileId = "islamic-content")
        app.createProject("A lighthouse keeper finds a message in a bottle on a stormy night", title = "The Lighthouse", profileId = "cinematic-storytelling")
        compose.waitForTag("continue_row")
        compose.bringToCenter("home_list", hasTestTag("continue_row"))
        shot("home_with_projects")
    }

    @Test
    fun homeOffline() {
        start(online = false)
        compose.bringToCenter("home_list", hasText("You're offline"))
        shot("home_offline")
    }

    @Test
    fun homeWithBlurOff() {
        start(blur = GlassBlurMode.Off)
        shot("home_blur_off_1")
    }

    @Test
    fun homeDeckSwiped() {
        start()
        compose.onNodeWithTag("style_deck_front").performCustomAction("Next style")
        shot("home_deck_second_style")
    }

    @Test
    fun homeSheets() {
        start(lemur = "4.2.0")
        compose.bringToCenter("home_list", hasTestTag("readiness_card"))
        compose.onNodeWithTag("readiness_card").tap()
        compose.waitForTag("readiness_sheet")
        screen("sheet_readiness")
        compose.onNodeWithTag("status_FlowBrowser").tap()
        compose.waitForTag("component_sheet")
        screen("sheet_component_flow_browser")
        compose.onNodeWithContentDescription("Close").tap()
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Your studio").tap()
        screen("sheet_account")
    }

    @Test
    fun newVideo() {
        start()
        compose.onNodeWithTag("create_new_video").tap()
        compose.waitForTag("composer")
        pages("new_video_list", "new_video", max = 3)
        compose.onNodeWithTag("new_video_list").performScrollToIndex(0)
        compose.onNodeWithTag("idea_field").performTextInput("Ducks")
        compose.onNodeWithTag("create_project").tap()
        shot("new_video_refused")
    }

    @Test
    fun projectBoard() {
        val app = start()
        val id = app.createProject("A lighthouse keeper finds a message in a bottle on a stormy night", title = "The Lighthouse", profileId = "cinematic-storytelling")
        compose.waitForTag("project_$id")
        compose.onNodeWithTag("project_$id").tap()
        compose.waitForTag("project_title")
        pages("project_list", "project", max = 5)
        compose.onNodeWithTag("project_list").performScrollToIndex(0)
        compose.bringToCenter("project_list", hasTestTag("step_Plan"))
        compose.onNodeWithTag("step_Plan").tap()
        compose.waitForTag("step_sheet")
        screen("sheet_project_step")
        compose.onNodeWithContentDescription("Close").tap()
        compose.waitForIdle()
        compose.onNodeWithTag("project_menu").tap()
        compose.waitForTag("project_menu_sheet")
        screen("sheet_project_menu")
        compose.onNodeWithTag("menu_delete").tap()
        compose.waitForTag("delete_dialog")
        screen("dialog_delete_project")
    }

    @Test
    fun portraitProject() {
        val app = start()
        val id = runBlocking {
            (app.projects.create(NewProjectRequest("A bedtime song about the moon saying goodnight", profileId = "little-melody-world", format = VideoFormat.Portrait)) as CreateResult.Created).project.id
        }
        compose.waitForTag("project_$id")
        compose.onNodeWithTag("project_$id").tap()
        compose.waitForTag("project_title")
        shot("project_portrait")
    }

    @Test
    fun studioWithProjects() {
        val app = start()
        app.createProject("A happy nursery rhyme about five little ducks learning to count", profileId = "little-melody-world")
        app.createProject("A calm explanation of the five pillars of Islam for children", profileId = "islamic-content")
        app.createProject("A lighthouse keeper finds a message in a bottle on a stormy night", title = "The Lighthouse", profileId = "cinematic-storytelling")
        open("Studio")
        compose.await(describe = { "three posters" }) { compose.onAllNodes(hasTestTagPrefix("project_")).fetchSemanticsNodes().size == 3 }
        pages("studio_list", "studio_projects", max = 3)
    }

    @Test
    fun studio() {
        start()
        open("Studio")
        pages("studio_list", "studio")
    }

    @Test
    fun browserWithoutLemur() {
        start()
        open("Browser")
        pages("browser_list", "browser_no_lemur")
    }

    @Test
    fun browserWithLemur() {
        val app = start(lemur = "4.2.0")
        app.actions.result = com.goflowstudio.core.data.LaunchResult.Opened(usedPreferredApp = false)
        open("Browser")
        compose.onNodeWithTag("open_flow").tap()
        shot("browser_lemur_opened_elsewhere")
    }

    @Test
    fun library() {
        start()
        open("Library")
        pages("library_list", "library")
        compose.onNodeWithTag("library_list").performScrollToNode(hasTestTag("library_search"))
        compose.onNodeWithTag("library_search").performTextInput("zzz")
        shot("library_no_results")
    }

    @Test
    fun librarySheet() {
        start()
        open("Library")
        compose.onNodeWithTag("category_videos").tap()
        compose.waitForTag("category_sheet")
        screen("sheet_library_category")
    }

    @Test
    fun settings() {
        start()
        compose.openSettingsWithStorage { tap() }
        compose.onNodeWithTag("settings_list").performScrollToIndex(0)
        pages("settings_list", "settings")
    }

    @Test
    fun settingsOverlays() {
        start()
        compose.openSettingsWithStorage { tap() }
        compose.onNodeWithTag("clear_cache").tap()
        compose.onNode(hasText("Clear cache") and hasAnyAncestor(isDialog())).assertExists()
        screen("dialog_clear_cache")
        compose.onNode(hasText("Cancel") and hasAnyAncestor(isDialog())).tap()
        compose.waitForIdle()

        compose.onNodeWithText("Your Google account").tap()
        compose.waitForTag("settings_sheet")
        screen("sheet_google_account")
    }

    @Test
    fun gallery() {
        start()
        open("Settings")
        compose.bringToCenter("settings_list", hasTestTag("settings_gallery"))
        compose.onNodeWithTag("settings_gallery").tap()
        compose.waitForTag("gallery_list")
        pages("gallery_list", "gallery", max = 10)
    }

    private companion object {
        const val OUT = "build/outputs/roborazzi"
    }
}
