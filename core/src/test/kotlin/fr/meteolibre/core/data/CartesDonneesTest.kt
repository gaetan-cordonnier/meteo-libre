package fr.meteolibre.core.data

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

    @Test fun urlWmsSelonLEmprise() {
        assertTrue(urlSatellite("0,1,2,3").contains("&bbox=0,1,2,3&"))
        assertTrue(urlSatellite().contains("bbox={bbox-epsg-3857}"))
    }

    @Test fun requeteGroupeeDesVilles() {
        val villes = GRANDES_VILLES.take(2)
        val temps = decoderVilles(fixture("villes"), villes)
        assertEquals(villes, temps.map { it.ville })
        assertTrue(temps.all { it.temperature != null })
    }

    @Test(expected = IllegalArgumentException::class)
    fun reponseIncompleteRefusee() {
        decoderVilles(fixture("villes"), GRANDES_VILLES)
    }
}
