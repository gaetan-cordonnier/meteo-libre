package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class RappelCleTest {
    private val maintenant = Instant.parse("2026-12-23T12:00:00Z")
    private fun dans(jours: Long, refusee: Boolean = false) =
        alerteCle(maintenant.plus(Duration.ofDays(jours)).plusSeconds(60), refusee, maintenant)

    @Test fun preavis() {
        assertNull(dans(30))
        assertEquals(AlerteCle.Bientot(29), dans(29))
        assertEquals(AlerteCle.Bientot(0), dans(0))
    }

    @Test fun expireeOuRefusee() {
        assertEquals(AlerteCle.Expiree, dans(-1))
        assertEquals(AlerteCle.Refusee, dans(300, refusee = true))
        assertNull(alerteCle(null, true, maintenant))
    }

    @Test fun paliers() = assertEquals(
        listOf("30", "30", "7", "7", "0"),
        listOf(29, 7, 6, 1, 0).map { palierRappel(AlerteCle.Bientot(it)) },
    )
}
