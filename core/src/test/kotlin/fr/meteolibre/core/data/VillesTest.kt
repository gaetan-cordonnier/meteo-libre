package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PositionDatee
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.time.ZoneId

class VillesTest {
    @get:Rule val dossier = TemporaryFolder()
    private val fichier get() = File(dossier.root, "villes.json")
    private fun lieu(nom: String) = Lieu(nom, 1.0, 2.0, "FR", "59", ZoneId.of("Europe/Paris"))

    @Test fun ajoutRetraitEtDoublons() {
        val v = Villes(fichier)
        v.basculerFavori(lieu("Lille"))
        assertEquals(1, v.favoris.size)
        v.basculerFavori(lieu("Lille").copy(latitude = 1.01))
        assertFalse(v.estFavori(lieu("Lille")))
    }

    @Test fun triEtPersistance() {
        val v = Villes(fichier)
        listOf("A", "B", "C").forEach { v.basculerFavori(lieu(it)) }
        v.deplacerFavori(lieu("C"), -1)
        v.deplacerFavori(lieu("A"), -1)
        v.retenirPosition(PositionDatee(lieu("P"), Instant.parse("2026-12-23T10:00:00Z")))
        val relu = Villes(fichier)
        assertEquals(listOf("A", "C", "B"), relu.favoris.map { it.nom })
        assertEquals("P", relu.dernierePosition!!.lieu.nom)
    }

    @Test fun historiqueBorneEtSansDoublon() {
        val v = Villes(fichier)
        (1..10).forEach { v.ajouterHistorique(lieu("V$it")) }
        v.ajouterHistorique(lieu("V5"))
        assertEquals(8, v.historique.size)
        assertEquals("V5", v.historique.first().nom)
    }

    @Test fun fichierAbime() {
        fichier.writeText("{illisible")
        assertEquals(emptyList<Lieu>(), Villes(fichier).favoris)
        assertNull(Villes(fichier).dernierePosition)
    }
}
