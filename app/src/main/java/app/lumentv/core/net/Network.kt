package app.lumentv.core.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

private val Context.connectivity get() = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

/**
 * ¿La conexión activa es de pago por uso (datos móviles, punto de acceso del móvil)? Android lo
 * decide por la red, no por el tipo: un wifi marcado como «de uso medido» también cuenta.
 */
fun Context.isMeteredNetwork(): Boolean = runCatching { connectivity.isActiveNetworkMetered }.getOrDefault(false)

/** ¿El tráfico de esta app sale ahora mismo por una VPN, la haya puesto la app que la haya puesto? */
fun Context.isVpnActive(): Boolean = runCatching {
    connectivity.getNetworkCapabilities(connectivity.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
}.getOrDefault(false)

/**
 * La VPN del dispositivo, de cualquier app (Android solo permite una a la vez): un identificador que cambia si
 * la VPN se reconecta, o `null` si no hay ninguna. Android no dice qué app la ha puesto ni con qué servidor.
 */
fun Context.vpnNetwork(): Flow<String?> = callbackFlow {
    val cm = connectivity
    val up = LinkedHashMap<Network, String>()
    fun publish() { trySend(up.values.lastOrNull()) }
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { up[network] = "$network"; publish() }
        override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) {
            up[network] = "$network/${properties.interfaceName}"
            publish()
        }
        override fun onLost(network: Network) { up.remove(network); publish() }
    }
    trySend(null)
    // Por defecto las peticiones excluyen las VPN (NOT_VPN): hay que quitarlo para que avise de ellas.
    val request = NetworkRequest.Builder()
        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .build()
    val registered = runCatching { cm.registerNetworkCallback(request, callback) }.isSuccess
    awaitClose { if (registered) runCatching { cm.unregisterNetworkCallback(callback) } }
}.distinctUntilChanged()
