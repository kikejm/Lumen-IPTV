package app.lumentv.data.novelty

import app.lumentv.R
import app.lumentv.ui.navigation.Routes
import java.time.LocalDate

/**
 * Novedad de ejemplo para ver la ventana en la versión de desarrollo. No va en la release.
 * Las imágenes son capturas de `design/screenshots`.
 */
internal val DemoNovelty: Novelty? = Novelty(
    id = "ejemplo",
    date = LocalDate.of(2026, 12, 22),
    steps = listOf(
        NoveltyStep(
            title = "Título de la función",
            text = "Una o dos frases que dicen qué puede hacer ahora el usuario y dónde está.",
            tvImage = R.drawable.novelty_demo_guide,
            mobileImage = R.drawable.novelty_demo_animated,
        ),
        NoveltyStep(
            title = "Título de ejemplo más largo que ocupa dos líneas",
            text = "Una o dos frases que dicen qué puede hacer ahora el usuario y dónde está. Con este texto se comprueba que no se corta nada.",
            tvImage = R.drawable.novelty_demo_live,
            mobileImage = R.drawable.novelty_demo_live,
        ),
        NoveltyStep(
            title = "Último paso",
            text = "El botón principal lleva a la función.",
            tvImage = R.drawable.novelty_demo_guide,
            mobileImage = R.drawable.novelty_demo_guide,
        ),
    ),
    actionLabel = "Ver la guía",
    destination = Routes.GUIDE,
)
