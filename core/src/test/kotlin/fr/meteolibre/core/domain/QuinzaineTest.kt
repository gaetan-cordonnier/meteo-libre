package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class QuinzaineTest {
    private val lieu = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val minuit = Instant.parse("2026-12-22T23:00:00Z")
    private val jour1 = LocalDate.parse("2026-12-23")

    private fun previsions(heures: List<Heure>, jours: List<Jour>) =
        Previsions(lieu, minuit, heures, jours, PluieHeure(emptyList()))

    @Test fun tranchesEtNuitSuivante() {
        val heures = (0 until 48).map { Heure(minuit.plusSeconds(3600L * it), temperature = it.toDouble(), codeMeteo = if (it == 8) 61 else 3) }
        val d = detaillerJours(previsions(heures, listOf(Jour(jour1))), jour1).single()
        assertEquals(listOf(Moment.MATIN, Moment.APRES_MIDI, Moment.SOIR, Moment.NUIT), d.tranches.map { it.moment })
        assertEquals(8.5, d.tranches[0].temperature!!, 0.001)
        assertEquals(61, d.tranches[0].codeMeteo)
        assertEquals(26.5, d.tranches[3].temperature!!, 0.001)
    }

    @Test fun dernierJourIncomplet() {
        val heures = (0 until 12).map { Heure(minuit.plusSeconds(3600L * it)) }
        val d = detaillerJours(previsions(heures, listOf(Jour(jour1))), jour1).single()
        assertNull(d.tranches[0].temperature)
        assertNull(d.tranches[3].codeMeteo)
        assertNull(d.jour.temperatureMax)
    }

    @Test fun lesJoursPassesSontEcartes() {
        val jours = listOf(Jour(jour1.minusDays(1)), Jour(jour1))
        assertEquals(listOf(jour1), detaillerJours(previsions(emptyList(), jours), jour1).map { it.jour.date })
    }
}
