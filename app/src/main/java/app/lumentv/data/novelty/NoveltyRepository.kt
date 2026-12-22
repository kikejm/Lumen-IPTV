package app.lumentv.data.novelty

import android.content.Context
import app.lumentv.BuildConfig
import app.lumentv.data.settings.SettingsRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Decide qué novedad toca enseñar y guarda en este dispositivo la última vista. */
class NoveltyRepository(private val context: Context, private val settings: SettingsRepository) {

    /** La novedad por enseñar, o `null` si no hay ninguna nueva para este usuario. */
    suspend fun pending(): Novelty? = pendingNovelty(
        all = Novelties + listOfNotNull(DemoNovelty),
        lastSeenId = settings.load().lastSeenNovelty,
        installedOn = installedOn(),
        today = LocalDate.now(),
        device = if (BuildConfig.FLAVOR == "mobile") Device.MOBILE else Device.TV,
    )

    suspend fun markSeen(novelty: Novelty) = settings.setLastSeenNovelty(novelty.id)

    /**
     * En desarrollo no cuenta la fecha de instalación: cada APK debug de GitHub Actions lleva otra
     * firma, hay que desinstalar el anterior y nunca se vería ninguna novedad.
     */
    private fun installedOn(): LocalDate? {
        if (BuildConfig.DEBUG) return null
        val time = context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        return Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}

/**
 * Solo cuenta la más reciente: si ya se ha visto, o la app se instaló ese día o después, no se
 * enseña ninguna (tampoco una anterior). Se quitan los pasos que no son de este [device]. [installedOn] `null` = no se tiene en cuenta.
 */
internal fun pendingNovelty(
    all: List<Novelty>,
    lastSeenId: String,
    installedOn: LocalDate?,
    today: LocalDate,
    device: Device,
): Novelty? {
    val latest = all
        .map { n -> n.copy(steps = n.steps.filter { it.only == null || it.only == device }) }
        .filter { it.date <= today && it.steps.isNotEmpty() }
        .maxByOrNull { it.date } ?: return null
    return latest.takeIf { it.id != lastSeenId && (installedOn == null || installedOn < it.date) }
}
