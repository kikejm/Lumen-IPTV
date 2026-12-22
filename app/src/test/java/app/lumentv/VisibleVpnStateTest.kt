package app.lumentv

import app.lumentv.data.db.VpnServerEntity
import app.lumentv.vpn.VpnState
import app.lumentv.vpn.visibleVpnState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VisibleVpnStateTest {

    private val own = MutableStateFlow<VpnState>(VpnState.Disconnected)
    private val network = MutableStateFlow<String?>(null)

    private fun TestScope.collectStates(): List<VpnState> {
        val seen = mutableListOf<VpnState>()
        backgroundScope.launch { visibleVpnState(own, network).toList(seen) }
        runCurrent()
        return seen
    }

    @Test
    fun vpnFromAnotherApp_isShownAtOnceAndRemovedWhenItStops() = runTest {
        val seen = collectStates()
        network.value = "tun0"
        runCurrent()
        network.value = null
        runCurrent()
        assertEquals(listOf(VpnState.Disconnected, VpnState.External("tun0"), VpnState.Disconnected), seen)
    }

    @Test
    fun ownTunnel_isNeverTakenForAnotherApp() = runTest {
        val seen = collectStates()
        val failed = VpnState.Failed("x", null)
        own.value = failed
        runCurrent()
        own.value = VpnState.Disconnected
        runCurrent()
        assertEquals(listOf(VpnState.Disconnected, failed, VpnState.Disconnected), seen)
    }

    @Test
    fun failureOfOwnTunnel_isKeptWhileTheOtherVpnIsTheSame() = runTest {
        val seen = collectStates()
        network.value = "tun0"
        runCurrent()
        val failed = VpnState.Failed("x", null)
        own.value = failed
        runCurrent()
        assertEquals(failed, seen.last())
        network.value = "tun1"
        runCurrent()
        assertEquals(VpnState.External("tun1"), seen.last())
    }

    @Test
    fun afterDisconnectingOwnTunnel_waitsForAndroidToRemoveItsNetwork() = runTest {
        val connected = VpnState.Connected(TEST_SERVER, since = 0, appOnly = true)
        val seen = collectStates()
        own.value = connected
        runCurrent()
        network.value = "tun0"
        runCurrent()
        own.value = VpnState.Disconnected
        runCurrent()
        advanceTimeBy(500)
        network.value = null
        runCurrent()
        advanceTimeBy(5_000)
        assertEquals(listOf(VpnState.Disconnected, connected, VpnState.Disconnected), seen)
    }

    @Test
    fun anotherAppReplacingOwnTunnel_endsUpShown() = runTest {
        val seen = collectStates()
        own.value = VpnState.Connected(TEST_SERVER, since = 0, appOnly = true)
        runCurrent()
        network.value = "tun0"
        runCurrent()
        own.value = VpnState.Disconnected
        runCurrent()
        network.value = "tun1"
        runCurrent()
        assertEquals(VpnState.Disconnected, seen.last())
        advanceTimeBy(5_000)
        assertEquals(VpnState.External("tun1"), seen.last())
    }

    private companion object {
        val TEST_SERVER = VpnServerEntity(name = "NL-FREE#1", countryCode = "NL", endpoint = "", isFree = true, configEnc = "", source = "test")
    }
}
