package fr.meteolibre.app

import fr.meteolibre.app.ui.reglages.CoffreCle
import fr.meteolibre.app.ui.reglages.ReglagesViewModel
import fr.meteolibre.core.data.Reglages
import fr.meteolibre.core.data.StockageReglages
import fr.meteolibre.core.data.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Base64

class ReglagesViewModelTest {
    @get:Rule val dossier = TemporaryFolder()

    private val coffre = object : CoffreCle {
        var valeur: String? = null
        override fun lire() = valeur
        override fun ecrire(cle: String?) { valeur = cle }
    }
    private val cle = "a." + Base64.getUrlEncoder().encodeToString("""{"exp":1893456000}""".toByteArray()) + ".c"

    private fun modele() = ReglagesViewModel(StockageReglages(File(dossier.root, "r.json")), coffre)

    @Test fun cleInvalideSignaleeSansEcraserLAncienne() {
        val m = modele()
        m.enregistrerCle("")
        assertTrue(m.etat.value.cleRefusee)
        assertNull(coffre.valeur)
        m.enregistrerCle(cle)
        m.enregistrerCle("n'importe quoi")
        assertEquals(cle, coffre.valeur)
        assertTrue(m.etat.value.cleRenseignee && m.etat.value.cleRefusee)
    }

    @Test fun replanificationSeulementPourLesNotifications() {
        val planifies = mutableListOf<Reglages>()
        val m = ReglagesViewModel(StockageReglages(File(dossier.root, "r.json")), coffre) { planifies += it }
        m.modifier(Reglages(theme = Theme.SOMBRE))
        assertTrue(planifies.isEmpty())
        m.modifier(Reglages(theme = Theme.SOMBRE, resumeQuotidien = true))
        assertEquals(1, planifies.size)
    }

    @Test fun effacement() {
        val m = modele()
        m.enregistrerCle(cle)
        m.effacerCle()
        assertNull(coffre.valeur)
        assertFalse(m.etat.value.cleRenseignee)
    }
}
