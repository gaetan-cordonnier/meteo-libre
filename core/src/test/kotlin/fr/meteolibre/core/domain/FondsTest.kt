package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FondsTest {
    private val codes = listOf(0, 1, 2, 3, 45, 61, 73, 81, 85, 95)

    @Test fun leTempsDeJourChoisitLaPhoto() = assertEquals(
        listOf("soleil", "peu_nuageux", "eclaircies", "couvert", "brouillard", "pluie", "neige", "pluie", "neige", "orage"),
        codes.map { fondMeteo(it, true) },
    )

    @Test fun etCelleDeNuit() = assertEquals(
        listOf("nuit", "nuit", "nuit_nuageuse", "nuit_couverte", "nuit_brouillard", "nuit_pluie", "nuit_neige", "nuit_pluie", "nuit_neige", "nuit_orage"),
        codes.map { fondMeteo(it, false) },
    )

    @Test fun cielVoile() {
        assertEquals("ciel_voile", fondMeteo(1, true, voile = true))
        assertEquals("nuit_nuageuse", fondMeteo(1, false, voile = true))
        assertEquals("couvert", fondMeteo(3, true, voile = true))
    }

    @Test fun inconnu() = assertNull(fondMeteo(null, true))
}
