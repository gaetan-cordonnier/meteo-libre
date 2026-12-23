package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** Références : U.S. Naval Observatory, https://aa.usno.navy.mil/api (relevé le 23/12/2026). */
class AstresTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val jour = LocalDate.parse("2026-12-23")

    private fun proche(attendu: String, obtenu: Instant?) {
        val ecart = Duration.between(Instant.parse(attendu), obtenu!!).abs()
        assertTrue("$obtenu au lieu de $attendu", ecart <= Duration.ofMinutes(2))
    }

    @Test fun soleilALille() {
        val h = heuresSolaires(jour, 50.63, 3.06, paris)
        proche("2026-12-23T07:08:00Z", h.aube)
        proche("2026-12-23T07:48:00Z", h.lever)
        proche("2026-12-23T11:47:00Z", h.midi)
        proche("2026-12-23T15:46:00Z", h.coucher)
        proche("2026-12-23T16:25:00Z", h.crepuscule)
    }

    @Test fun jourEtNuitPolaires() {
        for (date in listOf("2026-12-23", "2027-06-21")) {
            val h = heuresSolaires(LocalDate.parse(date), 78.2, 15.6, ZoneId.of("Arctic/Longyearbyen"))
            assertNull(h.lever)
            assertNull(h.coucher)
            assertNotNull(h.midi)
        }
    }

    @Test fun pleineLuneDeDecembre() {
        assertEquals(PhaseLune.GIBBEUSE_CROISSANTE, phaseDuJour(jour, paris))
        assertEquals(PhaseLune.PLEINE, phaseDuJour(jour.plusDays(1), paris))
        assertEquals(PhaseLune.GIBBEUSE_DECROISSANTE, phaseDuJour(jour.plusDays(2), paris))
        assertTrue(lune(Instant.parse("2026-12-23T11:00:00Z")).eclairee > 0.97)
    }

    @Test fun nouvelleLuneEtQuartiers() {
        assertEquals(PhaseLune.DERNIER_QUARTIER, phaseDuJour(LocalDate.parse("2026-12-01"), paris))
        assertEquals(PhaseLune.NOUVELLE, phaseDuJour(LocalDate.parse("2026-12-09"), paris))
        assertEquals(PhaseLune.PREMIER_QUARTIER, phaseDuJour(LocalDate.parse("2026-12-17"), paris))
    }

    @Test fun positionDeLaLune() {
        // Lever à 15 h 41 heure de Paris : la lune est alors sur l'horizon, vers le nord-est.
        val p = positionLune(Instant.parse("2026-12-23T14:41:00Z"), 50.63, 3.06)
        assertTrue("élévation ${p.elevation}", abs(p.elevation) < 2)
        assertTrue("azimut ${p.azimut}", p.azimut in 30.0..80.0)
    }
}
