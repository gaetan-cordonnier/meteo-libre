package fr.meteolibre.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test fun conversions() {
        assertEquals(50.0, UniteTemperature.FAHRENHEIT.convertir(10.0), 0.001)
        assertEquals(10, UniteVent.MS.convertir(36.0))
        assertEquals(20, UniteVent.NOEUDS.convertir(37.04))
    }
}
