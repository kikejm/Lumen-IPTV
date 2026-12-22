package app.lumentv.ui.components

import android.animation.ValueAnimator
import android.content.res.Resources
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lumentv.data.novelty.Novelty
import app.lumentv.data.novelty.NoveltyStep
import app.lumentv.ui.theme.Lumen
import coil.compose.AsyncImage
import kotlin.math.ceil
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ventana de novedades en el móvil. La imagen y el texto se desplazan si no caben (móvil en
 * horizontal, letra grande); los botones y la × están siempre a la vista. Tocar fuera y el gesto
 * Atrás la cierran.
 */
@Composable
fun NoveltyWindow(novelty: Novelty, onClose: (NoveltyClose) -> Unit) {
    var index by rememberSaveable(novelty.id) { mutableIntStateOf(0) }
    // Se mide aquí, en la pantalla de la app sin las barras del sistema, y no dentro del Dialog.
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
        val width = min(maxWidth - 32.dp, 520.dp)
        val maxHeight = maxHeight - 32.dp
        Dialog(
            onDismissRequest = { onClose(NoveltyClose.DISMISS) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            DialogDim(0.45f)
            WindowCard(novelty, index, width, maxHeight, onNext = { index++ }, onClose = onClose)
        }
    }
}

@Composable
private fun WindowCard(novelty: Novelty, index: Int, width: Dp, maxHeight: Dp, onNext: () -> Unit, onClose: (NoveltyClose) -> Unit) {
    val c = Lumen.colors
    val step = novelty.steps[index]
    val last = index == novelty.steps.lastIndex
    val scroll = rememberScrollState()
    LaunchedEffect(index) { scroll.scrollTo(0) }
    Box(Modifier.width(width).heightIn(max = maxHeight).clip(RoundedCornerShape(16.dp)).background(c.surface)) {
        Column {
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                // Móvil en horizontal: con los 220 dp el texto quedaba entero bajo el borde y no se veía que lo hubiera.
                StepImage(step, height = if (maxHeight < 480.dp) 120.dp else 220.dp)
                Column(Modifier.padding(start = 28.dp, end = 28.dp, top = 24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LText(
                            step.title,
                            style = Lumen.type.title.copy(fontSize = 24.sp, lineHeight = 30.sp),
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        LText(
                            "NUEVO",
                            style = Lumen.type.headline.copy(fontSize = 11.sp, letterSpacing = 0.06.em),
                            color = c.accent,
                            maxLines = 1,
                            modifier = Modifier.clip(CircleShape).background(c.accent.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LText(step.text, style = Lumen.type.body.copy(fontSize = 16.sp, lineHeight = 24.sp), color = c.textSecondary)
                }
            }
            Footer(
                index = index,
                count = novelty.steps.size,
                label = if (last) novelty.actionLabel else "Siguiente",
                onLater = { onClose(NoveltyClose.LATER) },
                onPrimary = { if (last) onClose(NoveltyClose.OPEN) else onNext() },
            )
        }
        CloseButton(onClick = { onClose(NoveltyClose.DISMISS) }, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
    }
}

/** Puntos a la izquierda y botones a la derecha; con letra muy grande, los botones bajan de línea en vez de cortarse. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Footer(index: Int, count: Int, label: String, onLater: () -> Unit, onPrimary: () -> Unit) {
    val c = Lumen.colors
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.height(48.dp).clearAndSetSemantics { if (count > 1) contentDescription = "Paso ${index + 1} de $count" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (count > 1) repeat(count) { i ->
                Box(Modifier.size(width = if (i == index) 20.dp else 6.dp, height = 6.dp).clip(CircleShape).background(if (i == index) c.textPrimary else c.textTertiary))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
            FooterButton("Más tarde", Color.Transparent, c.textSecondary, onLater, style = Lumen.type.body)
            FooterButton(label, c.textPrimary, c.background, onPrimary)
        }
    }
}

@Composable
private fun FooterButton(text: String, color: Color, textColor: Color, onClick: () -> Unit, style: TextStyle = Lumen.type.headline) {
    TapSurface(onClick = onClick, radius = 50.dp, color = color, modifier = Modifier.heightIn(min = 48.dp)) {
        LText(
            text,
            style = style.copy(fontSize = 15.sp),
            color = textColor,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** 40 dp a la vista y 48 dp de zona táctil. */
@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Lumen.colors
    val touches = remember { MutableInteractionSource() }
    Box(
        modifier.size(48.dp).clickable(touches, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(c.surfaceElevated).indication(touches, ripple(color = c.textPrimary)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = c.textPrimary, modifier = Modifier.size(22.dp)) }
    }
}

/** La captura asoma por abajo sobre el fondo azul. Se recorta por la parte de abajo, nunca por arriba. */
@Composable
private fun StepImage(step: NoveltyStep, height: Dp) {
    val c = Lumen.colors
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(height)
            .background(c.accent.copy(alpha = 0.35f).compositeOver(c.surface))
            .padding(start = 24.dp, top = 24.dp, end = 24.dp)
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .background(c.background),
    ) {
        val image = step.mobileImage ?: return@BoxWithConstraints
        // `areAnimatorsEnabled` es falso con «Quitar animaciones» en Accesibilidad.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && ValueAnimator.areAnimatorsEnabled()) {
            AnimatedStepImage(image, constraints.maxWidth, constraints.maxHeight)
        } else {
            AsyncImage(image, contentDescription = null, Modifier.fillMaxSize(), alignment = Alignment.TopCenter, contentScale = ContentScale.Crop)
        }
    }
}

/** WebP o GIF animado con el decodificador de Android (9 o posterior), sin librerías. Una imagen fija también vale. */
@RequiresApi(Build.VERSION_CODES.P)
@Composable
private fun AnimatedStepImage(image: Int, width: Int, height: Int) {
    val resources = LocalContext.current.resources
    val drawable by produceState<Drawable?>(null, image, width, height) {
        value = null
        value = withContext(Dispatchers.IO) { runCatching { decodeCovering(resources, image, width, height) }.getOrNull() }
    }
    val shown = drawable ?: return
    DisposableEffect(shown) {
        (shown as? AnimatedImageDrawable)?.start()
        onDispose { (shown as? AnimatedImageDrawable)?.stop() }
    }
    AndroidView(
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.MATRIX } },
        update = { view ->
            view.setImageDrawable(shown)
            val scale = max(width / shown.intrinsicWidth.toFloat(), height / shown.intrinsicHeight.toFloat())
            view.imageMatrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate((width - shown.intrinsicWidth * scale) / 2f, 0f)
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

/** Decodifica la imagen justo al tamaño que cubre el hueco. */
@RequiresApi(Build.VERSION_CODES.P)
private fun decodeCovering(resources: Resources, image: Int, width: Int, height: Int): Drawable =
    ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, image)) { decoder, info, _ ->
        val scale = max(width / info.size.width.toFloat(), height / info.size.height.toFloat())
        if (scale < 1f) decoder.setTargetSize(ceil(info.size.width * scale).toInt(), ceil(info.size.height * scale).toInt())
    }
