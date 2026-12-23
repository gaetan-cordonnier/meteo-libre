package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FondsTest {
    @Test fun leTempsChoisitLaPhoto() = assertEquals(
        listOf("soleil", "couvert", "brouillard", "pluie", "neige", "pluie", "neige", "orage"),
        listOf(0, 3, 45, 61, 73, 81, 85, 95).map { fondMeteo(it, true) },
    )

    @Test fun nuitEtInconnu() {
        assertEquals("nuit", fondMeteo(1, false))
        assertEquals("nuit_pluie", fondMeteo(63, false))
        assertEquals("nuit_pluie", fondMeteo(80, false))
        assertEquals("nuit_couverte", fondMeteo(3, false))
        assertNull(fondMeteo(null, true))
    }
}
