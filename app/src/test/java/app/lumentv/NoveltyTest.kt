package app.lumentv

import app.lumentv.data.novelty.Device
import app.lumentv.data.novelty.Novelties
import app.lumentv.data.novelty.Novelty
import app.lumentv.data.novelty.NoveltyStep
import app.lumentv.data.novelty.pendingNovelty
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoveltyTest {
    private val today = LocalDate.of(2027, 2, 1)
    private val old = novelty("vieja", LocalDate.of(2027, 1, 1))
    private val new = novelty("nueva", LocalDate.of(2027, 1, 20))
    private val longAgo = LocalDate.of(2026, 1, 1)

    private fun novelty(id: String, date: LocalDate) =
        Novelty(id, date, listOf(NoveltyStep("t", "x")), actionLabel = "Ver", destination = "guide")

    private fun pending(seen: String = "", installed: LocalDate? = longAgo, all: List<Novelty> = listOf(new, old)) =
        pendingNovelty(all, seen, installed, today, Device.TV)?.id

    @Test fun `solo sale la mas reciente`() = assertEquals("nueva", pending())

    @Test fun `con la mas reciente vista no salen las atrasadas`() = assertNull(pending(seen = "nueva"))

    @Test fun `haber visto una anterior no impide ver la nueva`() = assertEquals("nueva", pending(seen = "vieja"))

    @Test fun `en una instalacion nueva no sale ninguna`() {
        assertNull(pending(installed = today))
        // Instalada el mismo día, o entre las dos: tampoco sale la anterior.
        assertNull(pending(installed = new.date))
        assertEquals("nueva", pending(installed = new.date.minusDays(1)))
    }

    @Test fun `una con fecha futura espera a su dia`() =
        assertEquals("nueva", pending(all = listOf(new, novelty("futura", today.plusDays(1)))))

    @Test fun `cada aparato ve solo sus pasos`() {
        val both = new.copy(steps = listOf(NoveltyStep("los dos", "x"), NoveltyStep("movil", "x", only = Device.MOBILE)))
        fun titles(n: Novelty, d: Device) = pendingNovelty(listOf(n), "", longAgo, today, d)?.steps?.map { it.title }
        assertEquals(listOf("los dos"), titles(both, Device.TV))
        assertEquals(listOf("los dos", "movil"), titles(both, Device.MOBILE))
        // Si no le queda ningún paso, para ese aparato no hay novedad.
        assertNull(titles(both.copy(steps = both.steps.drop(1)), Device.TV))
    }

    @Test fun `sin novedades no hay nada que enseñar`() = assertNull(pending(all = emptyList()))

    @Test fun `las novedades publicadas estan completas`() {
        assertEquals(Novelties.size, Novelties.map { it.id }.toSet().size)
        Novelties.forEach { n ->
            assertTrue(n.id, n.id.isNotBlank() && n.steps.isNotEmpty())
            assertTrue("${n.id}: el botón no cabe en la tele", n.actionLabel.length in 1..18)
        }
    }
}
