package app.lumentv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lumentv.data.novelty.Novelty
import app.lumentv.ui.navigation.LocalGraph
import app.lumentv.ui.navigation.MainTabs
import app.lumentv.ui.navigation.Navigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Cómo se cierra la ventana de novedades. */
enum class NoveltyClose {
    /** ×, tocar fuera o Atrás: vista. */
    DISMISS,

    /** «Más tarde»: sin ver; vuelve la próxima vez que se abra la app. */
    LATER,

    /** Botón del último paso: vista, y lleva a la función. */
    OPEN,
}

/**
 * Cuándo sale la ventana de novedades; cada UI la dibuja en [window].
 *
 * [onHome] = Inicio cargado y sin nada reproduciéndose: si deja de serlo, la ventana se quita sin
 * darla por vista. Para abrirse, además, la app tiene que estar en primer plano y sin ninguna otra
 * ventana encima (un diálogo, una hoja o el permiso de VPN le quitan el foco a la de la Activity).
 */
@Composable
fun NoveltyHost(nav: Navigator, onHome: Boolean, window: @Composable (Novelty, (NoveltyClose) -> Unit) -> Unit) {
    val graph = LocalGraph.current
    // Saveable: si Android recrea la Activity no vuelve a salir; al abrir la app de nuevo, sí.
    var handled by rememberSaveable { mutableStateOf(false) }
    var novelty by remember { mutableStateOf<Novelty?>(null) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val free = lifecycle == Lifecycle.State.RESUMED && LocalWindowInfo.current.isWindowFocused

    LaunchedEffect(onHome, free, handled) {
        if (!onHome || handled) novelty = null
        else if (free && novelty == null) {
            delay(NOVELTY_DELAY_MS)
            novelty = graph.novelties.pending()
            if (novelty == null) handled = true
        }
    }

    val current = novelty ?: return
    if (!onHome || handled) return
    window(current) { how ->
        handled = true
        if (how != NoveltyClose.LATER) graph.appScope.launch { graph.novelties.markSeen(current) }
        if (how == NoveltyClose.OPEN) {
            if (MainTabs.any { it.first == current.destination }) nav.replaceRoot(current.destination) else nav.go(current.destination)
        }
    }
}

private const val NOVELTY_DELAY_MS = 1_000L

/** Oscurecido de lo que hay detrás de un `Dialog` (se llama desde su contenido). */
@Composable
fun DialogDim(amount: Float) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setDimAmount(amount) }
}
