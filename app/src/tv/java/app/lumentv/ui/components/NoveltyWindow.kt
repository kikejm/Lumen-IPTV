package app.lumentv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lumentv.data.novelty.Novelty
import app.lumentv.ui.theme.Lumen
import app.lumentv.ui.theme.LumenDimens
import coil.compose.AsyncImage

/**
 * Ventana de novedades en la tele. Es un `Dialog`, así que el foco no puede salir a lo de detrás y
 * al cerrarla vuelve a donde estaba. Sin botón de cerrar: se cierra con Atrás.
 */
@Composable
fun NoveltyWindow(novelty: Novelty, onClose: (NoveltyClose) -> Unit) {
    val c = Lumen.colors
    val primary = remember { FocusRequester() }
    var index by rememberSaveable(novelty.id) { mutableIntStateOf(0) }
    val step = novelty.steps[index]
    val last = index == novelty.steps.lastIndex
    Dialog(
        onDismissRequest = { onClose(NoveltyClose.DISMISS) },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        DialogDim(0.6f)
        // El texto fija el alto: 340 dp, y si no cupiera crece hasta el margen de overscan en vez de cortarse.
        Box(Modifier.width(760.dp).clip(RoundedCornerShape(16.dp)).background(c.surface)) {
            Box(
                Modifier.matchParentSize().wrapContentWidth(Alignment.Start).width(IMAGE_WIDTH).fillMaxHeight()
                    .background(c.accent.copy(alpha = 0.35f))
                    .padding(start = 28.dp, top = 28.dp, bottom = 28.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                    .background(c.background),
            ) {
                // Coil decodifica la imagen al tamaño de este hueco: el Fire TV Stick tiene poca memoria.
                step.tvImage?.let {
                    AsyncImage(it, contentDescription = null, Modifier.fillMaxSize(), alignment = Alignment.TopStart, contentScale = ContentScale.Crop)
                }
            }
            Column(
                Modifier.padding(start = IMAGE_WIDTH).fillMaxWidth()
                    .heightIn(min = 340.dp, max = 540.dp - LumenDimens.safeVertical * 2)
                    .padding(32.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f, fill = false)) {
                    LText(
                        "NUEVO",
                        style = Lumen.type.headline.copy(fontSize = 14.sp, letterSpacing = 0.06.em),
                        color = c.accent,
                        modifier = Modifier.clip(CircleShape).background(c.accent.copy(alpha = 0.16f)).padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    LText(step.title, style = Lumen.type.title.copy(fontSize = 28.sp, lineHeight = 34.sp), color = c.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    LText(step.tvText ?: step.text, style = Lumen.type.body.copy(fontSize = 18.sp, lineHeight = 26.sp), color = c.textSecondary)
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (novelty.steps.size > 1) StepDots(index, novelty.steps.size)
                    Spacer(Modifier.weight(1f))
                    WindowButton("Más tarde", Color.Transparent, c.textSecondary, onClick = { onClose(NoveltyClose.LATER) }, style = Lumen.type.body)
                    Spacer(Modifier.width(16.dp)) // el anillo del foco sobresale 6 dp
                    WindowButton(
                        if (last) novelty.actionLabel else "Siguiente",
                        c.textPrimary,
                        c.background,
                        onClick = { if (last) onClose(NoveltyClose.OPEN) else index++ },
                        modifier = Modifier.focusRequester(primary),
                    )
                }
            }
        }
        LaunchedEffect(Unit) { runCatching { primary.requestFocus() } }
    }
}

private val IMAGE_WIDTH = 340.dp

/** Con foco: borde azul de 3 dp separado 3 dp y 105 % de tamaño, para distinguirlo desde el sofá. */
@Composable
private fun WindowButton(text: String, color: Color, textColor: Color, onClick: () -> Unit, modifier: Modifier = Modifier, style: TextStyle = Lumen.type.headline) {
    FocusSurface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        radius = 24.dp,
        containerColor = color,
        focusedContainerColor = color,
        contentColor = textColor,
        focusedContentColor = textColor,
        focusedScale = 1.05f,
        ringColor = Lumen.colors.accent,
        ringWidth = 3.dp,
        ringGap = 3.dp,
        showGlow = false,
    ) {
        LText(text, style = style.copy(fontSize = 18.sp), maxLines = 1, modifier = Modifier.align(Alignment.Center).padding(horizontal = 20.dp))
    }
}

/** Un punto por paso, el actual alargado. No recibe foco. */
@Composable
private fun StepDots(current: Int, count: Int) {
    val c = Lumen.colors
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "Paso ${current + 1} de $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { i ->
            Box(Modifier.size(width = if (i == current) 24.dp else 8.dp, height = 8.dp).clip(CircleShape).background(if (i == current) c.textPrimary else c.textTertiary))
        }
    }
}
