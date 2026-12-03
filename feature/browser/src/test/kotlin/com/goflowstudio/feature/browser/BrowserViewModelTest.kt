package com.goflowstudio.feature.browser

import com.goflowstudio.core.data.BrowserAppSource
import com.goflowstudio.core.data.ConnectivitySource
import com.goflowstudio.core.data.LaunchResult
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.BrowserIndicator
import com.goflowstudio.core.model.StatusKind
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelTest {

    private class RecordingActions : BrowserActions {
        val calls = mutableListOf<String>()
        var result: LaunchResult = LaunchResult.Opened(usedPreferredApp = true)
        override fun openFlow(preferLemur: Boolean): LaunchResult = result.also { calls += "openFlow(preferLemur=$preferLemur)" }
        override fun openLemurListing(): LaunchResult = result.also { calls += "openLemurListing" }
    }

    private val connectivity = object : ConnectivitySource {
        override val online: Flow<Boolean> = MutableStateFlow(true)
        override fun isOnlineNow() = true
    }
    private var lemur: String? = null
    private val browsers = object : BrowserAppSource {
        override fun lemurVersion() = lemur
        override fun anyBrowserAvailable() = true
    }
    private val actions = RecordingActions()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): BrowserViewModel {
        val repository = SystemStatusRepository(
            connectivity, browsers, backgroundScope,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            minimumCheckMillis = 0,
        )
        val clock = Clock.fixed(Instant.parse("2026-12-03T18:00:00Z"), ZoneOffset.UTC)
        return BrowserViewModel(repository, actions, clock).also { vm ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { } }
            settle()
        }
    }

    @Test
    fun productionIsNeverReadyWhileChecksAreUnverified() = runTest {
        lemur = "5.0"
        val state = viewModel().uiState.value

        assertEquals(BrowserIndicator.entries, state.indicators.map { it.indicator })
        val ready = state.indicators.single { it.indicator == BrowserIndicator.ProductionReady }
        assertEquals(StatusKind.NotReady, ready.kind)
        assertEquals(StatusKind.NotVerified, state.indicators.single { it.indicator == BrowserIndicator.UserSignedIn }.kind)
        assertTrue(state.indicators.none { it.kind == StatusKind.Connected })
    }

    @Test
    fun opensFlowInLemurWhenInstalled() = runTest {
        lemur = "5.0"
        val vm = viewModel()

        vm.openFlow()

        assertEquals(listOf("openFlow(preferLemur=true)"), actions.calls)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun warnsWhenFlowOpenedWithoutLemur() = runTest {
        actions.result = LaunchResult.Opened(usedPreferredApp = false)
        val vm = viewModel()

        vm.openFlow()

        assertEquals(listOf("openFlow(preferLemur=false)"), actions.calls)
        assertEquals(BrowserMessage.OpenedWithoutLemur, vm.uiState.value.message)
        vm.dismissMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun reportsWhenNothingCanOpenTheStore() = runTest {
        actions.result = LaunchResult.Failed("No app on this device can open web links.")
        val vm = viewModel()

        vm.getLemur()

        assertEquals(listOf("openLemurListing"), actions.calls)
        assertEquals(BrowserMessage.Failed("No app on this device can open web links."), vm.uiState.value.message)
    }
}

/**
 * Runs every task due within the next few seconds of virtual time, including work in
 * `backgroundScope` (which `advanceUntilIdle` leaves alone).
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.settle() {
    advanceTimeBy(5_000)
    runCurrent()
}
