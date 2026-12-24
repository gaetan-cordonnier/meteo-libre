package fr.meteolibre.core.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class CartesDonneesTest {
    private fun fixture(nom: String) = javaClass.getResource("/cartes/$nom.json")!!.readText()

    @Test fun imagesRadarReelles() {
        val images = decoderRadar(fixture("weather-maps"))
        assertTrue(images.size >= 6)
        assertEquals(Instant.ofEpochSecond(1798020000), images.first().instant)
        assertEquals("https://tilecache.rainviewer.com/v2/radar/11377ae1c6cc/256/{z}/{x}/{y}/2/1_1.png", images.first().tuiles)
    }

    @Test fun radarSansImage() =
        assertEquals(emptyList<ImageRadar>(), decoderRadar("""{"host":"h","radar":{"past":[],"nowcast":[]}}"""))

    @Test fun urlWmsSelonLEmpriseEtLHeure() {
        // Sans heure, EUMETSAT rend des tuiles figées à des moments différents : l'image se coupe.
        val instant = Instant.parse("2026-12-24T12:00:00Z")
        assertTrue(urlSatellite(instant, "0,1,2,3").contains("&bbox=0,1,2,3&"))
        assertTrue(urlSatellite(instant).contains("bbox={bbox-epsg-3857}"))
        assertTrue(urlSatellite(instant).endsWith("&time=2026-12-24T12:00:00Z"))
    }

    @Test fun heureDeLaDerniereImageSatellite() = assertEquals(
        Instant.parse("2026-12-24T12:30:00Z"),
        decoderSatellite(javaClass.getResource("/cartes/satellite-capacites.xml")!!.readText()),
    )

    @Test(expected = IllegalArgumentException::class)
    fun satelliteSansHeureRefuse() {
        decoderSatellite("<WMS_Capabilities/>")
    }

    @Test fun requeteGroupeeDesVilles() {
        val villes = GRANDES_VILLES.take(2)
        val temps = decoderVilles(fixture("villes"), villes)
        assertEquals(villes, temps.map { it.ville })
        assertTrue(temps.all { it.temperature != null })
    }

    @Test fun tempsDesVillesGardeUnQuartDHeure() = runBlocking {
        var appels = 0
        var maintenant = Instant.EPOCH
        val source = SourceCartes({ _, _ -> appels++; ReponseHttp(200, fixture("villes")) }, { maintenant })
        val villes = GRANDES_VILLES.take(2)
        repeat(2) { source.villes(villes) }
        assertEquals(1, appels)
        maintenant = maintenant.plusSeconds(15 * 60)
        source.villes(villes)
        assertEquals(2, appels)
    }

    @Test fun villesDeLaCarte() {
        assertEquals(12, GRANDES_VILLES.count { it.rang == 0 })
        assertEquals(32, GRANDES_VILLES.count { it.rang == 1 })
        assertTrue(GRANDES_VILLES.count { it.rang == 2 } > 80)
        assertEquals(GRANDES_VILLES.size, GRANDES_VILLES.map { it.latitude to it.longitude }.toSet().size)
        assertTrue(GRANDES_VILLES.all { it.latitude in 41.0..51.5 && it.longitude in -5.5..10.0 })
    }

    @Test(expected = IllegalArgumentException::class)
    fun reponseIncompleteRefusee() {
        decoderVilles(fixture("villes"), GRANDES_VILLES)
    }
}
