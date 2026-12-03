package com.goflowstudio.core.data

import com.goflowstudio.core.model.EnvironmentSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SystemStatusRepositoryTest {

    private class FakeConnectivity(initial: Boolean) : ConnectivitySource {
        val state = MutableStateFlow(initial)
        override val online: Flow<Boolean> = state
        override fun isOnlineNow(): Boolean = state.value
    }

    private class FakeBrowsers(var lemur: String? = null, var anyBrowser: Boolean = true) : BrowserAppSource {
        override fun lemurVersion(): String? = lemur
        override fun anyBrowserAvailable(): Boolean = anyBrowser
    }

    private val connectivity = FakeConnectivity(initial = true)
    private val browsers = FakeBrowsers(lemur = "3.1")

    private fun TestScope.repository() = SystemStatusRepository(
        connectivity = connectivity,
        browsers = browsers,
        scope = backgroundScope,
        ioDispatcher = StandardTestDispatcher(testScheduler),
        nowMillis = { testScheduler.currentTime },
        minimumCheckMillis = 350,
    )

    private fun TestScope.watch(repository: SystemStatusRepository): MutableList<EnvironmentCheck> {
        val seen = mutableListOf<EnvironmentCheck>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.check.toList(seen) }
        return seen
    }

    @Test
    fun showsCheckingThenTheRealSnapshot() = runTest {
        val seen = watch(repository())
        settle()

        assertEquals(EnvironmentCheck.Checking, seen.first())
        val done = seen.last() as EnvironmentCheck.Done
        assertEquals(
            EnvironmentSnapshot(online = true, lemurInstalled = true, lemurVersion = "3.1", otherBrowserAvailable = true, extensionImported = false),
            done.snapshot,
        )
        // "Checking…" stays up for the minimum time, so it is readable.
        assertEquals(350, done.checkedAtMillis)
    }

    @Test
    fun losingTheConnectionRunsTheChecksAgain() = runTest {
        val seen = watch(repository())
        settle()

        connectivity.state.value = false
        settle()

        val last = seen.last() as EnvironmentCheck.Done
        assertEquals(false, last.snapshot.online)
        assertEquals(2, seen.count { it is EnvironmentCheck.Done })
    }

    @Test
    fun refreshNoticesANewlyInstalledBrowser() = runTest {
        browsers.lemur = null
        val repository = repository()
        val seen = watch(repository)
        settle()
        assertEquals(false, (seen.last() as EnvironmentCheck.Done).snapshot.lemurInstalled)

        browsers.lemur = "1.0"
        repository.refresh()
        settle()

        val snapshot = (seen.last() as EnvironmentCheck.Done).snapshot
        assertTrue(snapshot.lemurInstalled)
        assertEquals("1.0", snapshot.lemurVersion)
    }

    @Test
    fun blankVersionNameIsNotShown() = runTest {
        browsers.lemur = ""
        val seen = watch(repository())
        settle()

        val snapshot = (seen.last() as EnvironmentCheck.Done).snapshot
        assertTrue(snapshot.lemurInstalled)
        assertNull(snapshot.lemurVersion)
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
