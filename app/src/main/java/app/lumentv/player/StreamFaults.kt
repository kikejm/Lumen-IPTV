package app.lumentv.player

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Respuestas HTTP que hablan de la cuenta (sin permiso, ya en uso) o del servidor entero, no del canal. */
private val NOT_THE_CHANNEL = setOf(401, 403, 407, 426, 429, 458, 502, 503, 504, 509)

/**
 * ¿El fallo es del canal (no emite, no existe, manda algo ilegible)? `false` si puede ser de la red, de la
 * cuenta, del servidor o de la capacidad del dispositivo: ahí fallarían también los canales buenos.
 * [error] es `null` si el stream se ha quedado cargando sin dar error o ha terminado sin más.
 */
@OptIn(UnstableApi::class)
fun isChannelFault(error: PlaybackException?): Boolean {
    error ?: return true
    val causes = generateSequence<Throwable>(error.cause) { it.cause }.take(10).toList()
    val http = causes.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
    return isChannelFault(error.errorCode, http, causes)
}

internal fun isChannelFault(errorCode: Int, httpCode: Int?, causes: List<Throwable>): Boolean = when {
    httpCode != null -> httpCode !in NOT_THE_CHANNEL
    // Sin red, sin DNS o servidor inalcanzable (ConnectException y NoRouteToHostException son SocketException).
    causes.any { it is UnknownHostException || it is SocketException || it is SocketTimeoutException } -> false
    // 2xxx = lectura, 3xxx = contenido ilegible. Lo demás (4xxx decodificador, 5xxx audio…) es del dispositivo.
    else -> errorCode in 2000..3999
}

/**
 * ¿Se está viendo de verdad el stream? Ha empezado a sonar y ha pintado imagen; si no trae pista de vídeo (radio),
 * basta con que suene. Un canal con audio pero sin imagen (códec no soportado, pantalla negra) no cuenta.
 */
internal fun isStreamSeen(playbackState: Int, firstFrameRendered: Boolean, hasTracks: Boolean, hasVideoTrack: Boolean): Boolean =
    playbackState == Player.STATE_READY && (firstFrameRendered || (hasTracks && !hasVideoTrack))
