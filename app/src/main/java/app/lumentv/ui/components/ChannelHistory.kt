package app.lumentv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.exoplayer.ExoPlayer
import app.lumentv.data.db.ChannelEntity
import app.lumentv.data.db.PlaylistEntity
import app.lumentv.player.isChannelFault
import app.lumentv.ui.navigation.LocalGraph
import kotlinx.coroutines.launch

/**
 * Historial de canales de los vídeos pequeños (previsualización y multipantalla): [channel] se apunta cuando
 * [player] lo está mostrando de verdad (`PlayerFactory.seenUrl`), no al elegirlo. Así un canal que no emite, no
 * carga o no da imagen no aparece. El reproductor a pantalla completa hace lo mismo en `PlayerScreen`.
 *
 * [onUnavailable]: agotados los reintentos de [reconnect] sin que el canal llegara a verse, y siendo el fallo del
 * canal (`isChannelFault`): quien llama lo quita del historial si estaba de una vez anterior.
 */
@Composable
fun RecordSeenChannel(
    player: ExoPlayer,
    channel: ChannelEntity?,
    playlist: PlaylistEntity?,
    reconnect: StreamReconnect? = null,
    onUnavailable: (ChannelEntity) -> Unit = {},
) {
    val graph = LocalGraph.current
    val seenUrl by graph.players.seenUrl(player).collectAsState()
    var seenId by remember(player) { mutableStateOf<String?>(null) }
    LaunchedEffect(seenUrl, channel?.streamId, playlist?.id) {
        if (seenUrl == null || channel == null || playlist == null) return@LaunchedEffect
        // El reproductor puede estar aún con el canal anterior (o con otro, tras hacer zapping a pantalla completa).
        if (graph.streams.live(playlist, channel).url != seenUrl) return@LaunchedEffect
        seenId = channel.streamId
        graph.appScope.launch { graph.library.recordChannel(playlist.id, channel) }
    }
    val failed = reconnect?.failed == true
    LaunchedEffect(failed) {
        if (failed && channel != null && channel.streamId != seenId && isChannelFault(reconnect?.error)) onUnavailable(channel)
    }
}
