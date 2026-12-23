package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Lieu
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class DernierJourTest {
    @Test fun icôneDuSeulModèleQuiVaJusquAuBout() {
        val releve = Instant.parse("2026-12-23T00:00:00Z")
        val jour = releve.plusSeconds(15 * 86400L).epochSecond
        val corps = """{"timezone":"UTC","utc_offset_seconds":0,"hourly":{"time":[]},"minutely_15":{"time":[]},
            "daily":{"time":[$jour],"weather_code_best_match":[null],"weather_code_gfs_seamless":[3]}}"""
        val lieu = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneOffset.UTC)
        assertEquals(3, decoder(corps, lieu, releve).jours.single().codeMeteo)
    }
}
