package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class PluieTest {
    private val debut = Instant.parse("2026-12-23T11:00:00Z")
    private val maintenant = debut.plusSeconds(5 * 60)
    private fun quart(i: Int) = debut.plusSeconds(900L * i)
    private fun pluie(vararg mm: Double?) = PluieHeure(mm.mapIndexed { i, v -> PasPluie(quart(i), v) })
    private fun resume(vararg mm: Double?) = pluieDansLHeure(pluie(*mm), maintenant)?.resume

    @Test fun secSurLHeure() = assertEquals(ResumePluie.Sec, resume(0.0, 0.0, 0.05, 0.0, 0.0, 3.0))

    @Test fun averseAVenir() =
        assertEquals(ResumePluie.Attendue(quart(2), Intensite.MODEREE), resume(0.0, 0.0, 1.0, 0.2, 0.0))

    @Test fun pluieEnCours() {
        assertEquals(ResumePluie.EnCours(Intensite.FAIBLE, quart(3)), resume(0.2, 0.3, 0.2, 0.0, 0.0))
        assertEquals(ResumePluie.EnCours(Intensite.FORTE, null), resume(2.5, 1.0, 1.0, 1.0, 1.0))
    }

    @Test fun pluieQuiReprend() =
        assertEquals(ResumePluie.EnCours(Intensite.FAIBLE, quart(1), quart(2)), resume(0.2, 0.0, 0.2, 0.1, 0.0))

    @Test fun donneesAbsentesOuIncompletes() {
        assertNull(resume(0.0, null, 0.0, 0.0, 0.0))
        assertNull(resume(0.0, 0.0, 0.0))
        assertNull(pluieDansLHeure(pluie(0.0, 0.0, 0.0, 0.0, 0.0), debut.minusSeconds(60)))
    }

    @Test fun lesPasDejaEcoulesSontIgnores() {
        val p = pluieDansLHeure(pluie(9.0, 0.0, 0.0, 0.0, 0.0, 0.0), debut.plusSeconds(16 * 60))!!
        assertEquals(quart(1), p.debuts.first())
        assertEquals(ResumePluie.Sec, p.resume)
    }

    @Test fun niveaux() {
        assertEquals(0.0, niveau(0.0), 0.001)
        assertEquals(1.0, niveau(0.1), 0.001)
        assertEquals(2.0, niveau(0.75), 0.001)
        assertEquals(3.0, niveau(12.0), 0.001)
    }

    @Test fun laCourbeResteEntreLesPointsVoisins() {
        val y = listOf(0.0, 0.0, 3.0, 2.9, 0.0)
        val m = pentes(y)
        for (i in 0 until y.lastIndex) {
            val bas = minOf(y[i], y[i + 1]) - 1e-9
            val haut = maxOf(y[i], y[i + 1]) + 1e-9
            for (k in 0..20) {
                val t = k / 20.0
                val u = 1 - t
                val v = u * u * u * y[i] + 3 * u * u * t * (y[i] + m[i] / 3) +
                    3 * u * t * t * (y[i + 1] - m[i + 1] / 3) + t * t * t * y[i + 1]
                assertTrue("segment $i, t=$t : $v", v in bas..haut)
            }
        }
    }

    @Test fun masqueeQuandLaDonneeEstInterpolee() {
        val lieu = Lieu("x", 0.0, 0.0, "FR", "59", ZoneId.of("Europe/Paris"))
        assertTrue(pluieAffichable(lieu))
        assertTrue(pluieAffichable(lieu.copy(pays = "BE", departement = null)))
        assertFalse(pluieAffichable(lieu.copy(pays = "ES", departement = null)))
        assertFalse(pluieAffichable(lieu.copy(departement = "972")))
    }

    private fun heures(vararg mm: Double?) =
        mm.mapIndexed { i, v -> Heure(instant = debut.plusSeconds(3600L * i), pluie = v) }

    @Test fun vingtQuatreHeuresAuxMemesHeuresQueLaBandeHoraire() {
        val mm = Array<Double?>(30) { 0.0 }.also { it[0] = 9.0; it[1] = 0.2; it[3] = 1.5 }
        val p = pluie24h(heures(*mm), maintenant)!!
        assertEquals(24, p.tranches.size)
        // Le cumul donné à 12 h est celui de l'heure qui s'achève ; celui de 11 h est passé.
        assertEquals(debut.plusSeconds(3600), p.tranches.first().heure)
        assertEquals(debut.plusSeconds(3 * 3600), p.averse!!.heure)
        assertEquals(1.7, p.total, 0.001)
    }

    @Test fun vingtQuatreHeuresSeches() {
        val p = pluie24h(heures(*Array<Double?>(30) { 0.05 }), maintenant)!!
        assertNull(p.averse)
        assertFalse(p.gouttes)
    }

    @Test fun quelquesGouttesNeSontPasUneAverse() {
        // Sous 0,4 mm en une heure, la vue d'une heure affiche « sec ».
        val p = pluie24h(heures(*Array<Double?>(30) { if (it == 4) 0.3 else 0.0 }), maintenant)!!
        assertNull(p.averse)
        assertTrue(p.gouttes)
    }

    @Test fun vingtQuatreHeuresIncompletes() {
        assertNull(pluie24h(heures(*Array<Double?>(20) { 0.0 }), maintenant))
        assertNull(pluie24h(heures(*Array<Double?>(30) { if (it == 5) null else 0.0 }), maintenant))
    }

    @Test fun niveauDUneHeure() {
        assertEquals(0.0, niveauHoraire(0.0), 0.0)
        assertTrue(niveauHoraire(0.1) > 0.0)
        // Aux seuils d'une heure : faible sous 3 mm, modérée sous 8 mm, forte au-delà.
        assertEquals(2.0, niveauHoraire(3.0), 0.001)
        assertEquals(3.0, niveauHoraire(12.0), 0.001)
    }
}
