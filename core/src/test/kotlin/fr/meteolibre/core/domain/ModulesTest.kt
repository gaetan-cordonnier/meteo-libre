package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ModulesTest {
    private fun lieu(pays: String, departement: String?, fuseau: String) =
        Lieu("x", 0.0, 0.0, pays, departement, ZoneId.of(fuseau))

    @Test fun elementsVisibles() {
        assertEquals(Modules(true, true, false), modules(lieu("FR", "59", "Europe/Paris")))
        assertEquals(Modules(false, false, true), modules(lieu("ES", null, "Europe/Madrid")))
        assertEquals(Modules(false, false, false), modules(lieu("JP", null, "Asia/Tokyo")))
        assertEquals(Modules(false, false, false), modules(lieu("FR", "974", "Indian/Reunion")))
    }

    @Test fun heureDuLieu() {
        val instant = Instant.parse("2026-12-23T11:00:00Z")
        fun heure(fuseau: String) = instant.atZone(ZoneId.of(fuseau)).hour
        assertEquals(12, heure("Europe/Madrid"))
        assertEquals(20, heure("Asia/Tokyo"))
        assertEquals(15, heure("Indian/Reunion"))
    }
}
