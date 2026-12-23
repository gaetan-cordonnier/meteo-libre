package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CartesTest {
    private fun geometrie(maintenant: Double) = geometrieSoleil(8.8, 16.8, 12.8, maintenant, 180.0, 0.0)

    @Test fun soleilSurLHorizonAuLeverEtAuCoucher() {
        val lever = geometrie(8.8)
        assertEquals(lever.horizon, lever.soleilY, 0.5)
        assertEquals(lever.xLever, lever.soleilX, 0.5)
        val coucher = geometrie(16.8)
        assertEquals(coucher.horizon, coucher.soleilY, 0.5)
        assertEquals(coucher.xCoucher, coucher.soleilX, 0.5)
    }

    @Test fun soleilAuSommetAMidi() {
        val g = geometrie(12.8)
        assertEquals(LARGEUR_GRAPHE / 2, g.soleilX, 1.0)
        assertEquals(20 * g.echelle, g.soleilY, 0.5)
        assertTrue(g.soleilY < g.horizon)
    }

    @Test fun laZoneContientSoleilEtLune() {
        val g = geometrieSoleil(8.8, 16.8, 12.8, 12.8, 90.0, 60.0)
        assertTrue(g.luneY - RAYON_LUNE >= g.haut && g.luneY + RAYON_LUNE <= g.bas)
    }

    @Test fun fetes() {
        assertEquals(listOf("Armand"), fetesDu(LocalDate.parse("2026-12-23")))
        assertEquals(listOf("Auguste"), fetesDu(LocalDate.parse("2028-02-29")))
        assertFalse((0L..365).any { fetesDu(LocalDate.parse("2028-01-01").plusDays(it)).isEmpty() })
    }
}
