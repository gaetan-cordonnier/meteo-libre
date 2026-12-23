package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlertesTest {
    private val orange = mapOf(1 to Couleur.ORANGE)

    @Test fun decisions() {
        assertEquals(Decision.RIEN, decider(emptyMap(), emptyMap()))
        assertEquals(Decision.NOUVELLE, decider(emptyMap(), orange))
        assertEquals(Decision.IDENTIQUE, decider(orange, orange))
        assertEquals(Decision.AGGRAVEE, decider(orange, mapOf(1 to Couleur.ROUGE)))
        assertEquals(Decision.AGGRAVEE, decider(orange, orange + (3 to Couleur.ORANGE)))
        assertEquals(Decision.IDENTIQUE, decider(mapOf(1 to Couleur.ROUGE), orange))
        assertEquals(Decision.LEVEE, decider(orange, emptyMap()))
    }

    @Test fun cinqDepartementsAuPlusPositionEnTete() {
        fun lieu(dep: String, pays: String = "FR") = Lieu(dep, 0.0, 0.0, pays, dep, ZoneId.of("Europe/Paris"))
        val favoris = listOf("62", "59", "75", "13", "69", "33").map { lieu(it) } + lieu("28", "ES")
        assertEquals(listOf("59", "62", "75", "13", "69"), departementsSuivis(lieu("59"), favoris))
        assertEquals(emptyList<String>(), departementsSuivis(null, listOf(lieu("974"))))
    }

    @Test fun prochaineHeure() {
        val zone = ZoneId.of("Europe/Paris")
        fun a(texte: String) = ZonedDateTime.parse("$texte+01:00[Europe/Paris]").withZoneSameInstant(zone)
        assertEquals(Duration.ofMinutes(30), delaiJusqua(LocalTime.of(7, 30), a("2026-12-23T07:00:00")))
        assertEquals(Duration.ofHours(24), delaiJusqua(LocalTime.of(7, 30), a("2026-12-23T07:30:00")))
        assertEquals(Duration.ofHours(23), delaiJusqua(LocalTime.of(7, 30), a("2026-12-23T08:30:00")))
    }
}
