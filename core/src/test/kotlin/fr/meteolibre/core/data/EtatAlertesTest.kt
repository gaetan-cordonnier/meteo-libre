package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Couleur
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class EtatAlertesTest {
    @get:Rule val dossier = TemporaryFolder()

    @Test fun persistanceParDepartement() {
        val fichier = File(dossier.root, "alertes.json")
        EtatAlertes(fichier).ecrire("59", mapOf(1 to Couleur.ORANGE))
        EtatAlertes(fichier).ecrire("62", mapOf(3 to Couleur.ROUGE))
        assertEquals(mapOf(1 to Couleur.ORANGE), EtatAlertes(fichier).lire("59"))
        assertEquals(emptyMap<Int, Couleur>(), EtatAlertes(fichier).lire("75"))
    }
}
