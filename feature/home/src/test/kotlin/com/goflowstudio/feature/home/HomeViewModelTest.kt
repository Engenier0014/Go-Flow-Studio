package com.goflowstudio.feature.home

import com.goflowstudio.core.data.BrowserAppSource
import com.goflowstudio.core.data.ConnectivitySource
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.ProductionComponent
import com.goflowstudio.core.model.Project
import com.goflowstudio.core.model.ProjectState
import com.goflowstudio.core.model.VideoFormat
import com.goflowstudio.core.model.StatusKind
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val connectivity = object : ConnectivitySource {
        val state = MutableStateFlow(true)
        override val online: Flow<Boolean> = state
        override fun isOnlineNow() = state.value
    }
    private var lemur: String? = null
    private val browsers = object : BrowserAppSource {
        override fun lemurVersion() = lemur
        override fun anyBrowserAvailable() = true
    }

    private val projects = MutableSharedFlow<List<Project>>(replay = 1)

    // 09:30 UTC
    private val clock = Clock.fixed(Instant.parse("2026-12-03T09:30:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): HomeViewModel {
        val repository = SystemStatusRepository(
            connectivity, browsers, backgroundScope,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            minimumCheckMillis = 0,
        )
        return HomeViewModel(repository, projects, clock).also { vm ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
        }
    }

    @Test
    fun nothingIsReportedConnectedInPhaseOne() = runTest {
        lemur = "5.0"
        val state = viewModel().also { settle() }.uiState.value

        assertFalse(state.checking)
        assertEquals("Good morning", state.greeting)
        assertTrue(state.lastChecked!!.startsWith("Checked at "))
        assertEquals(ProductionComponent.entries, state.components.map { it.component })
        assertTrue(state.components.none { it.kind == StatusKind.Connected })

        val byComponent = state.components.associateBy { it.component }
        assertEquals(StatusKind.Ready, byComponent.getValue(ProductionComponent.FlowBrowser).kind)
        assertTrue("extension support must not be claimed", byComponent.getValue(ProductionComponent.FlowBrowser).detail.contains("not tested"))
        assertEquals(StatusKind.NotConfigured, byComponent.getValue(ProductionComponent.FlowExtension).kind)
        assertEquals(StatusKind.NotConfigured, byComponent.getValue(ProductionComponent.AiDirector).kind)
        assertEquals(StatusKind.Planned, byComponent.getValue(ProductionComponent.EditingBrain).kind)
    }

    @Test
    fun recentProjectsAreUnknownUntilReadThenLimited() = runTest {
        val vm = viewModel().also { settle() }
        assertNull("projects must not look empty before they are read", vm.uiState.value.recentProjects)

        projects.emit(emptyList())
        settle()
        assertEquals(emptyList<Project>(), vm.uiState.value.recentProjects)

        projects.emit((1..12).map { project("p$it") })
        settle()
        assertEquals((1..HomeViewModel.RECENT_LIMIT).map { "p$it" }, vm.uiState.value.recentProjects!!.map { it.id })
        assertEquals(clock.millis(), vm.uiState.value.nowMillis)
    }

    @Test
    fun readyCountOnlyCountsVerifiedParts() = runTest {
        lemur = "5.0"
        val state = viewModel().also { settle() }.uiState.value
        assertEquals(state.components.count { it.kind == StatusKind.Ready || it.kind == StatusKind.Connected }, state.readyCount)
        assertTrue(state.readyCount < state.components.size)
    }

    @Test
    fun offlineIsShownAsOffline() = runTest {
        connectivity.state.value = false
        val state = viewModel().also { settle() }.uiState.value

        assertEquals(false, state.online)
        assertEquals(StatusKind.Offline, state.components.first { it.component == ProductionComponent.FlowBrowser }.kind)
    }

    @Test
    fun greetingFollowsTheTimeOfDay() {
        assertEquals("Working late", greetingFor(LocalTime.of(4, 59)))
        assertEquals("Good morning", greetingFor(LocalTime.of(5, 0)))
        assertEquals("Good morning", greetingFor(LocalTime.of(11, 59)))
        assertEquals("Good afternoon", greetingFor(LocalTime.of(12, 0)))
        assertEquals("Good evening", greetingFor(LocalTime.of(17, 0)))
        assertEquals("Good evening", greetingFor(LocalTime.of(21, 59)))
        assertEquals("Working late", greetingFor(LocalTime.of(22, 0)))
    }
}

private fun project(id: String) = Project(
    id = id,
    title = "Project $id",
    idea = "An idea for $id",
    profileId = null,
    format = VideoFormat.Landscape,
    durationSeconds = 60,
    language = "English",
    state = ProjectState.Draft,
    createdAtMillis = 0,
    updatedAtMillis = 0,
)

/**
 * Runs every task due within the next few seconds of virtual time, including work in
 * `backgroundScope` (which `advanceUntilIdle` leaves alone).
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.settle() {
    advanceTimeBy(5_000)
    runCurrent()
}
