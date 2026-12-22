package app.lumentv.vpn

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest

/** Lo que tarda Android en retirar la red del túnel propio tras desconectarlo. */
private const val OWN_TEARDOWN_MS = 2_000L

/**
 * Junta el estado del túnel propio con la VPN que Android dice que hay ([network], ver `Context.vpnNetwork`): si hay
 * una y no es la nuestra, la ha puesto otra app ([VpnState.External]). El túnel propio también aparece en [network],
 * así que manda siempre su estado y, al desconectarlo, se espera a que Android retire su red. Un error anterior del
 * túnel propio deja de mostrarse cuando otra app conecta la suya después.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun visibleVpnState(own: Flow<VpnState>, network: Flow<String?>): Flow<VpnState> = flow {
    var ownWasUp = false
    var failure: VpnState.Failed? = null
    var networkAtFailure: String? = null
    emitAll(
        combine(own, network) { state, net -> state to net }.transformLatest { (state, net) ->
            if (state is VpnState.Failed && state !== failure) networkAtFailure = net
            failure = state as? VpnState.Failed
            val inUse = when (state) {
                VpnState.Disconnected -> false
                is VpnState.Failed -> net == networkAtFailure
                else -> true
            }
            if (state is VpnState.Connecting || state is VpnState.Connected) ownWasUp = true
            if (inUse || net == null) {
                emit(state)
            } else {
                if (ownWasUp) {
                    emit(state)
                    delay(OWN_TEARDOWN_MS)
                    ownWasUp = false
                }
                emit(VpnState.External(net))
            }
        },
    )
}.distinctUntilChanged()
