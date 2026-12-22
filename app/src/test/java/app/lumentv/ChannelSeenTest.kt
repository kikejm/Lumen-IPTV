package app.lumentv

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import app.lumentv.player.isChannelFault
import app.lumentv.player.isStreamSeen
import app.lumentv.ui.components.scrollThumb
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Qué canales van al historial, cuáles se quitan de él y dónde se pinta la barra de desplazamiento. */
class ChannelSeenTest {

    @Test
    fun aChannelIsSeen_onlyWhenItPlaysWithPicture() {
        assertTrue(isStreamSeen(Player.STATE_READY, firstFrameRendered = true, hasTracks = true, hasVideoTrack = true))
        // Cargando, aunque haya pintado una imagen; o con sonido pero en negro.
        assertFalse(isStreamSeen(Player.STATE_BUFFERING, firstFrameRendered = true, hasTracks = true, hasVideoTrack = true))
        assertFalse(isStreamSeen(Player.STATE_READY, firstFrameRendered = false, hasTracks = true, hasVideoTrack = true))
        assertFalse(isStreamSeen(Player.STATE_READY, firstFrameRendered = false, hasTracks = false, hasVideoTrack = false))
    }

    @Test
    fun aRadioChannel_countsWithoutPicture() {
        assertTrue(isStreamSeen(Player.STATE_READY, firstFrameRendered = false, hasTracks = true, hasVideoTrack = false))
    }

    @Test
    fun channelFault_isToldApartFromAccountNetworkAndDevice() {
        val http = PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
        val connection = PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
        assertTrue(isChannelFault(null))
        assertTrue(isChannelFault(http, 404, emptyList()))
        assertTrue(isChannelFault(connection, null, listOf(IOException("unexpected end of stream"))))
        assertTrue(isChannelFault(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, null, emptyList()))
        // Cuenta en uso en otro sitio, servidor caído, sin red y sin decodificadores libres.
        assertFalse(isChannelFault(http, 403, emptyList()))
        assertFalse(isChannelFault(http, 503, emptyList()))
        assertFalse(isChannelFault(connection, null, listOf(IOException(), UnknownHostException())))
        assertFalse(isChannelFault(connection, null, listOf(ConnectException())))
        assertFalse(isChannelFault(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, null, listOf(SocketTimeoutException())))
        assertFalse(isChannelFault(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, null, emptyList()))
    }

    @Test
    fun scrollThumb_goesFromTopToBottom() {
        assertNull(scrollThumb(first = 0f, visible = 5f, total = 5))
        assertNull(scrollThumb(first = 0f, visible = 0f, total = 0))
        val top = scrollThumb(first = 0f, visible = 10f, total = 40)!!
        assertEquals(0f, top.start, 0.001f)
        assertEquals(0.25f, top.size, 0.001f)
        val middle = scrollThumb(first = 15f, visible = 10f, total = 40)!!
        assertEquals(0.5f, middle.start + middle.size / 2, 0.001f)
        // En listas enormes el indicador no desaparece y al final toca el fondo.
        val end = scrollThumb(first = 9_990f, visible = 10f, total = 10_000)!!
        assertTrue(end.size >= 0.05f)
        assertEquals(1f, end.start + end.size, 0.001f)
    }
}
