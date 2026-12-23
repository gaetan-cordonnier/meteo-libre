package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.cos

class MareesTest {
    @get:Rule val dossier = TemporaryFolder()

    private fun texte(nom: String) = javaClass.getResource("/marees/$nom.json")!!.readText()

    @Test fun etalesReellesProchesDuShom() {
        val etales = decoderEtales(texte("brest"))
        assertTrue(etales.first().pleineMer)
        // SHOM, Brest, 23/12/2026 : pleine mer à 03 h 49.
        assertTrue(kotlin.math.abs(etales.first().instant.epochSecond - Instant.parse("2026-12-23T02:49:00Z").epochSecond) < 300)
        assertEquals(83, etales.first().coefficient)
    }

    private val minuit = Instant.parse("2026-12-23T00:00:00Z")

    /** Marée de période 12 h, pleine mer à 3 h puis 15 h. */
    private fun modele(amplitude: Double?) = (-96 until 96).map { minuit.epochSecond + it * 900L }.let { temps ->
        val niveaux = temps.map { t -> amplitude?.let { it * cos(2 * PI * (t - minuit.epochSecond - 3 * 3600) / (12 * 3600.0)) } }
        """{"minutely_15":{"time":$temps,"sea_level_height_msl":$niveaux}}"""
    }

    private fun marees(latitude: Double, longitude: Double, amplitude: Double? = 2.0) = runBlocking {
        val source = SourceMarees(
            { url, _ ->
                ReponseHttp(200, when {
                    url.endsWith("lieux.json") -> texte("lieux")
                    "coefmaree" in url -> texte("brest")
                    else -> modele(amplitude)
                })
            },
            File(dossier.root, "ports.json"),
            Clock.fixed(minuit.plusSeconds(43200), ZoneOffset.UTC),
        )
        (source.marees(Lieu("x", latitude, longitude, "FR", null, ZoneOffset.UTC)) as Resultat.Succes).valeur
    }

    @Test fun portLePlusProche() = assertEquals("brest", (marees(48.39, -4.49) as Marees.DunPort).port.slug)

    @Test fun ailleursLeModeleDonneLesHeuresDuJour() {
        val etales = (marees(40.71, -74.01) as Marees.Approximatives).etales
        assertEquals(listOf(3, 9, 15, 21), etales.map { it.instant.atZone(ZoneOffset.UTC).hour })
        assertEquals(listOf(true, false, true, false), etales.map { it.pleineMer })
        assertNull(etales.first().hauteur)
    }

    @Test fun mediterraneeEtTerres() {
        assertEquals(Marees.TropFaibles, marees(43.3, 5.37, amplitude = 0.2))
        assertEquals(Marees.SansMer, marees(50.63, 3.06, amplitude = null))
    }

    @Test fun leNordAUnLienVersLeShom() {
        assertTrue(marees(50.726, 1.60) is Marees.Approximatives)
        assertEquals(PortNord.BOULOGNE, portNordProche(50.726, 1.60))
        assertNull(portNordProche(50.63, 3.06))
    }
}
