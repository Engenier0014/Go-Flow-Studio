package com.goflowstudio.core.data

import com.goflowstudio.core.model.EnvironmentSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** The result of the latest device check, or a check in progress. */
sealed interface EnvironmentCheck {
    data object Checking : EnvironmentCheck

    /** @property checkedAtMillis Wall-clock time of the check, for "last checked" labels. */
    data class Done(val snapshot: EnvironmentSnapshot, val checkedAtMillis: Long) : EnvironmentCheck
}

/**
 * Runs the real device checks behind the Home and Browser status screens.
 *
 * Checks run again when connectivity changes and whenever [refresh] is called (for example when
 * the app returns to the foreground, so a newly installed browser is noticed).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SystemStatusRepository(
    private val connectivity: ConnectivitySource,
    private val browsers: BrowserAppSource,
    scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    /** Keeps "Checking…" visible long enough to notice; the checks themselves take milliseconds. */
    private val minimumCheckMillis: Long = 350,
) {
    private val refreshes = MutableSharedFlow<Unit>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        .also { it.tryEmit(Unit) }

    val check: StateFlow<EnvironmentCheck> = combine(connectivity.online, refreshes) { online, _ -> online }
        .flatMapLatest { online ->
            flow {
                emit(EnvironmentCheck.Checking)
                val started = nowMillis()
                val snapshot = withContext(ioDispatcher) {
                    val lemur = browsers.lemurVersion()
                    EnvironmentSnapshot(
                        online = online,
                        lemurInstalled = lemur != null,
                        lemurVersion = lemur?.takeIf { it.isNotBlank() },
                        otherBrowserAvailable = browsers.anyBrowserAvailable(),
                        extensionImported = false, // Extension import arrives in Phase 3.
                    )
                }
                val elapsed = nowMillis() - started
                if (elapsed < minimumCheckMillis) delay(minimumCheckMillis - elapsed)
                emit(EnvironmentCheck.Done(snapshot, nowMillis()))
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), EnvironmentCheck.Checking)

    /** Runs every check again. */
    fun refresh() {
        refreshes.tryEmit(Unit)
    }
}
