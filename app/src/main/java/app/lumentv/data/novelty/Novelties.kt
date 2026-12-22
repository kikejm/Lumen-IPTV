package app.lumentv.data.novelty

import java.time.LocalDate

/**
 * Novedades que anuncia la ventana de Inicio (TV y móvil). Añadir una es añadir un bloque aquí:
 *
 * ```
 * Novelty(
 *     id = "guia-por-categorias",          // único y para siempre: es lo que se guarda como «vista»
 *     date = LocalDate.of(2027, 1, 15),    // día en que se publica la versión que la trae
 *     steps = listOf(
 *         NoveltyStep(
 *             title = "Título corto",      // en la tele, dos líneas como mucho
 *             text = "Una o dos frases.",
 *             tvText = "…",                // solo si en la tele hay que decirlo de otra forma
 *             tvImage = R.drawable.novedad_guia_tv,         // siempre fija
 *             mobileImage = R.drawable.novedad_guia_movil,  // puede ser un WebP o GIF animado
 *         ),
 *     ),
 *     actionLabel = "Ver la guía",         // botón del último paso: un verbo, 18 caracteres como mucho
 *     destination = Routes.GUIDE,          // tiene que existir en la TV y en el móvil
 * )
 * ```
 *
 * Las imágenes van en `res/drawable-nodpi`. Solo se enseña la novedad más reciente; las anteriores
 * pueden quedarse aquí o borrarse.
 */
val Novelties: List<Novelty> = listOf()

/** Una novedad: uno o varios pasos y la pantalla a la que lleva el último. */
data class Novelty(
    val id: String,
    val date: LocalDate,
    val steps: List<NoveltyStep>,
    val actionLabel: String,
    val destination: String,
)

data class NoveltyStep(
    val title: String,
    val text: String,
    /** Texto en la tele si no es el mismo, como al contar algo que solo está en la app del móvil. */
    val tvText: String? = null,
    val tvImage: Int? = null,
    val mobileImage: Int? = null,
)
