package fr.meteolibre.core.domain

import fr.meteolibre.core.data.PointIss
import fr.meteolibre.core.data.distanceAuSol
import fr.meteolibre.core.data.lireElements
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** Références : positions calculées par wheretheiss.at à partir des mêmes éléments orbitaux. */
class OrbiteTest {
    private fun texte(nom: String) = javaClass.getResource("/iss/$nom")!!.readText()
    private val elements = lireElements(texte("tle.json"))
    private val positions = Json { ignoreUnknownKeys = true }.decodeFromString<List<PointIss>>(texte("positions.json"))
    private val maintenant = Instant.ofEpochSecond(positions.first().timestamp)

    @Test fun positionsProchesDeLaReference() {
        positions.forEach { reference ->
            val instant = Instant.ofEpochSecond(reference.timestamp)
            val (latitude, longitude) = elements.auSol(instant)
            val ecart = distanceAuSol(latitude, longitude, reference)
            val heures = Duration.between(maintenant, instant).toHours()
            assertTrue("à $heures h : $ecart km", ecart < if (heures <= 48) 60.0 else 250.0)
        }
    }

    @Test fun passageTrouveAuDessusDUnPointDeReference() {
        val cible = positions.first { it.timestamp - maintenant.epochSecond == 24 * 3600L }
        val debut = Instant.ofEpochSecond(cible.timestamp - 1200)
        val passage = prochainPassage(elements, cible.latitude, cible.longitude, debut)!!
        assertEquals(cible.timestamp.toDouble(), passage.instant.epochSecond.toDouble(), 30.0)
        assertTrue("${passage.distance} km", passage.distance < 60)
    }

    @Test fun aucunPassageLoinDeLOrbite() {
        // L'orbite ne dépasse pas 51,6° de latitude.
        assertNull(prochainPassage(elements, 75.0, 0.0, maintenant))
    }

    @Test fun passageVisibleDeNuitStationEclairee() {
        val tous = prochainPassage(elements, 48.85, 2.35, maintenant)!!
        val visible = prochainPassage(elements, 48.85, 2.35, maintenant, visible = true)
        assertNotNull(tous)
        visible?.let {
            assertTrue(it.instant >= tous.instant)
            assertTrue(visibleALOeil(elements, 48.85, 2.35, it.instant))
        }
    }
}
