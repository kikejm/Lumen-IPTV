package app.lumentv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lumentv.ui.theme.Lumen

/** El indicador no se hace más pequeño que esto (fracción de la barra) aunque la lista tenga miles de filas. */
private const val MIN_THUMB = 0.08f

/** Tramo de la barra (0–1) que ocupa el indicador. */
internal data class ScrollThumb(val start: Float, val size: Float)

/**
 * Indicador para una lista de [total] filas con [first] filas ya pasadas por arriba y [visible] a la vista (las dos
 * con decimales: filas a medias). `null` si la lista cabe entera y no hay nada que indicar.
 */
internal fun scrollThumb(first: Float, visible: Float, total: Int): ScrollThumb? {
    if (total <= 0 || visible <= 0f || visible >= total) return null
    val size = (visible / total).coerceAtLeast(MIN_THUMB)
    val progress = (first / (total - visible)).coerceIn(0f, 1f)
    return ScrollThumb(start = progress * (1f - size), size = size)
}

/**
 * Barra de desplazamiento: en qué parte de la lista se está. Solo informa (ni foco ni toques) y no se pinta si la
 * lista cabe entera. Lee el estado al dibujar, así que desplazar la lista no recompone nada.
 */
@Composable
fun ListScrollbar(state: LazyListState, modifier: Modifier = Modifier, width: Dp = 4.dp) {
    val track = Lumen.colors.surfaceElevated
    val thumbColor = Lumen.colors.textSecondary
    Canvas(modifier.width(width).fillMaxHeight()) {
        val info = state.layoutInfo
        val firstRow = info.visibleItemsInfo.firstOrNull() ?: return@Canvas
        val lastRow = info.visibleItemsInfo.last()
        val above = firstRow.index + (-firstRow.offset).coerceAtLeast(0).toFloat() / firstRow.size.coerceAtLeast(1)
        val end = lastRow.index + ((info.viewportEndOffset - lastRow.offset).toFloat() / lastRow.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        val thumb = scrollThumb(above, end - above, info.totalItemsCount) ?: return@Canvas
        val radius = CornerRadius(size.width / 2)
        drawRoundRect(track, cornerRadius = radius)
        drawRoundRect(thumbColor, Offset(0f, thumb.start * size.height), Size(size.width, thumb.size * size.height), radius)
    }
}
