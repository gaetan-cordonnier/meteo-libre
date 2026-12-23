package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MomentTest {
    private val paris = ZoneId.of("Europe/Paris")

    private fun heures(debut: String, nombre: Int) =
        (0 until nombre).map { Heure(Instant.parse(debut).plusSeconds(3600L * it)) }

    private fun tailles(heures: List<Heure>, zone: ZoneId, date: String) =
        grouperParMoment(heures, zone).filterKeys { it.date == LocalDate.parse(date) }
            .mapKeys { it.key.moment }.mapValues { it.value.size }

    @Test fun journeeOrdinaire() {
        // 2026-12-23 00:00 à Paris
        val t = tailles(heures("2026-12-22T23:00:00Z", 24), paris, "2026-12-23")
        assertEquals(mapOf(Moment.NUIT to 6, Moment.MATIN to 6, Moment.APRES_MIDI to 6, Moment.SOIR to 6), t)
    }

    @Test fun passageALHeureDEte() {
        val t = tailles(heures("2027-03-27T23:00:00Z", 23), paris, "2027-03-28")
        assertEquals(5, t[Moment.NUIT])
        assertEquals(6, t[Moment.SOIR])
    }

    @Test fun passageALHeureDHiver() {
        val t = tailles(heures("2026-10-24T22:00:00Z", 25), paris, "2026-10-25")
        assertEquals(7, t[Moment.NUIT])
        assertEquals(6, t[Moment.SOIR])
    }

    @Test fun fuseauDuLieuEtNonCeluiDuTelephone() {
        // 15:00 UTC = minuit à Tokyo, le lendemain
        val groupes = grouperParMoment(heures("2026-12-22T15:00:00Z", 1), ZoneId.of("Asia/Tokyo"))
        assertEquals(listOf(MomentDuJour(LocalDate.parse("2026-12-23"), Moment.NUIT)), groupes.keys.toList())
    }
}
