package fr.meteolibre.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.util.Base64

class ReglagesTest {
    @get:Rule val dossier = TemporaryFolder()

    private fun partie(texte: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(texte.toByteArray())
    private val cle = listOf(partie("""{"alg":"RS256"}"""), partie("""{"exp":1893456000}"""), "signature").joinToString(".")

    @Test fun cleVideOuInvalide() {
        assertNull(nettoyerCle(""))
        assertNull(nettoyerCle("   "))
        assertNull(nettoyerCle("bonjour"))
        assertNull(nettoyerCle(cle.substringBeforeLast('.')))
        assertNull(nettoyerCle("a.!!!.c"))
        assertNull(nettoyerCle(cle + "\u200B"))
        assertNull(nettoyerCle("\u2026" + cle))
    }

    @Test fun cleColleeAvecDesRetoursALaLigne() {
        assertEquals(cle, nettoyerCle(" ${cle.take(10)}\n${cle.drop(10)} "))
        assertEquals(Instant.ofEpochSecond(1893456000), expirationCle(cle))
    }

    @Test fun persistanceEtValeursParDefaut() {
        val stockage = StockageReglages(File(dossier.root, "reglages.json"))
        assertEquals(Reglages(), stockage.lire())
        stockage.ecrire(Reglages(UniteTemperature.FAHRENHEIT, UniteVent.NOEUDS, Theme.SOMBRE))
        assertEquals(Theme.SOMBRE, stockage.lire().theme)
    }

    @Test fun couleursBleuesParDefautEtConservees() {
        val fichier = File(dossier.root, "couleurs.json")
        // Un fichier d'avant le choix des couleurs passe au bleu.
        fichier.writeText("""{"theme":"SOMBRE"}""")
        val stockage = StockageReglages(fichier)
        assertEquals(TeinteClaire.BLEU, stockage.lire().couleurClaire)
        assertEquals(TeinteSombre.BLEU, stockage.lire().couleurSombre)
        stockage.ecrire(Reglages(couleurClaire = TeinteClaire.ROSE, couleurSombre = TeinteSombre.MARRON))
        assertEquals(TeinteClaire.ROSE, stockage.lire().couleurClaire)
        assertEquals(TeinteSombre.MARRON, stockage.lire().couleurSombre)
    }

    @Test fun localisationActiveParDefautEtConservee() {
        val fichier = File(dossier.root, "position.json")
        // Un fichier d'avant ce réglage garde la localisation active.
        fichier.writeText("""{"theme":"SOMBRE"}""")
        val stockage = StockageReglages(fichier)
        assertTrue(stockage.lire().localisation)
        stockage.ecrire(Reglages(localisation = false))
        assertFalse(stockage.lire().localisation)
    }

    @Test fun accessibiliteDesactiveeParDefaut() {
        val r = Reglages()
        assertEquals(TailleTexte.NORMALE, r.tailleTexte)
        assertFalse(r.monochrome)
        assertFalse(r.contraste)
    }

    @Test fun tailleDuTexteAjouteeACelleDuTelephone() {
        assertEquals(1.15f, TailleTexte.NORMALE.echelle(1.15f), 0.001f)
        assertEquals(1.3f, TailleTexte.GRANDE.echelle(1f), 0.001f)
        // Plafonnée à 2, sans jamais réduire le choix fait dans Android.
        assertEquals(2f, TailleTexte.TRES_GRANDE.echelle(1.5f), 0.001f)
        assertEquals(2.2f, TailleTexte.TRES_GRANDE.echelle(2.2f), 0.001f)
    }

    @Test fun conversions() {
        assertEquals(50.0, UniteTemperature.FAHRENHEIT.convertir(10.0), 0.001)
        assertEquals(10, UniteVent.MS.convertir(36.0))
        assertEquals(20, UniteVent.NOEUDS.convertir(37.04))
    }
}
