package com.goflowstudio.core.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AndroidConnectivitySourceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    private fun capabilities(internet: Boolean): NetworkCapabilities =
        ShadowNetworkCapabilities.newInstance().also {
            if (internet) shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

    @Test
    fun onlineOnlyWhenTheActiveNetworkHasInternet() {
        val source = AndroidConnectivitySource(context)

        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities(internet = true))
        assertTrue(source.isOnlineNow())

        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities(internet = false))
        assertFalse(source.isOnlineNow())
    }

    @Test
    fun followsDefaultNetworkChangesAndUnregistersWhenDone() = runTest {
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities(internet = true))
        val source = AndroidConnectivitySource(context)
        val seen = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { source.online.toList(seen) }

        val callback = shadowOf(manager).networkCallbacks.single()
        val network = ShadowNetwork.newInstance(42)
        callback.onLost(network)
        callback.onCapabilitiesChanged(network, capabilities(internet = true))
        callback.onCapabilitiesChanged(network, capabilities(internet = true)) // no change, no emission

        assertEquals(listOf(true, false, true), seen)

        job.cancel()
        assertTrue(shadowOf(manager).networkCallbacks.isEmpty())
    }
}
