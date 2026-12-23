package fr.meteolibre.core.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class EauForetsTest {
    @Test fun zonesReelles() {
        val zones = decoderZones(javaClass.getResource("/vigieau/zones.json")!!.readText())
        assertEquals(3, zones.size)
        assertEquals(RessourceEau.entries.take(3).toSet(), zones.map { it.ressource }.toSet())
        assertTrue(zones.all { it.gravite == Gravite.VIGILANCE && it.arrete != null })
        assertEquals("2026-12-31", zones.first().finValidite)
    }

    @Test fun zoneSansRestriction() = assertEquals(emptyList<ZoneEau>(), decoderZones("[]"))

    @Test fun niveauInconnuEtTriDuPlusGrave() {
        val zones = decoderZones("""[{"niveauGravite":"nouveau"},{"niveauGravite":"crise"},{"niveauGravite":"alerte_renforcee"}]""")
        assertEquals(listOf(Gravite.CRISE, Gravite.ALERTE_RENFORCEE, Gravite.INCONNUE), zones.map { it.gravite })
    }

    private fun forets(statut: Int?, cle: String? = "jeton") = runBlocking {
        SourceForets({ _, _ -> ReponseHttp(statut ?: throw IOException(), "") }, { cle }).etat()
    }

    @Test fun etatsDesForets() {
        assertEquals(EtatForets.HORS_SAISON, forets(404))
        assertEquals(EtatForets.PUBLIEE, forets(200))
        assertEquals(EtatForets.CLE, forets(401))
        assertEquals(EtatForets.CLE, forets(200, cle = null))
        assertEquals(EtatForets.INDISPONIBLE, forets(500))
        assertEquals(EtatForets.INDISPONIBLE, forets(null))
    }
}
