package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class MontagneMerTest {
    @get:Rule val dossier = TemporaryFolder()

    private fun texte(chemin: String) = javaClass.getResource(chemin)!!.readText()

    @Test fun massifContenantUnPoint() {
        val massifs = decoderMassifs(texte("/meteofrance/massifs.geojson"))
        assertEquals(35, massifs.size)
        val cinto = massifs.first { it.code == 40 }
        assertTrue(cinto.contient(42.329575, 8.982527))
        assertTrue(massifs.none { it.contient(50.63, 3.06) })
    }

    @Test fun bulletinReel() {
        val b = decoderBulletin(texte("/meteofrance/bra_massif_1.xml"))
        assertEquals("Chablais", b.massif)
        assertEquals(3, b.risqueMaxi)
        assertEquals(3, b.risqueDemain)
        assertEquals(Instant.parse("2026-12-23T17:00:00Z"), b.validite)
        assertEquals("plaques à vent dans la neige récente", b.declenchements)
    }

    private fun bulletin(statut: Int, corps: String = "") = runBlocking {
        SourceMontagne({ _, _ -> ReponseHttp(statut, corps) }, { "jeton" }, File(dossier.root, "m")).bulletin(1)
    }

    @Test fun massifSansBulletinOuHorsSaison() = assertEquals(ReponseBulletin.Absent, bulletin(404))

    @Test fun erreursDeBulletin() {
        assertEquals(ReponseBulletin.Echec(ErreurSource.Cle), bulletin(401))
        assertEquals(ReponseBulletin.Echec(ErreurSource.Format), bulletin(200, "pas du xml"))
        assertEquals(ReponseBulletin.Echec(ErreurSource.Format), bulletin(200, "<a/>"))
    }

    @Test fun listeDesMassifsGardeeSansReseau() = runBlocking {
        val fichier = File(dossier.root, "m")
        var appels = 0
        val source = SourceMontagne(
            { _, _ -> appels++; ReponseHttp(200, texte("/meteofrance/massifs.geojson")) }, { "jeton" }, fichier,
        )
        source.massifs()
        assertEquals(35, (source.massifs() as Resultat.Succes).valeur.size)
        assertEquals(1, appels)
    }

    @Test fun cote() {
        val mer = decoderMer(texte("/marine/cote.json"))!!
        assertEquals(1.54, mer.hauteur!!, 0.001)
        assertEquals(5, mer.jours.size)
    }

    @Test fun pointTerrestre() = assertNull(decoderMer(texte("/marine/terre.json")))
}
