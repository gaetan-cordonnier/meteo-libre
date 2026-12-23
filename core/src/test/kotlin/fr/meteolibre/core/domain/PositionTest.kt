package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class PositionTest {
    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val ancienne = PositionDatee(lille.copy(nom = "Arras"), Instant.parse("2026-12-22T08:00:00Z"))

    @Test fun accordee() = assertEquals(LieuInitial.Actuel(lille), lieuInitial(true, lille, ancienne))

    @Test fun refuseeSansAncienne() =
        assertEquals(LieuInitial.Aucun(RaisonSansPosition.REFUSEE), lieuInitial(false, null, null))

    @Test fun indisponibleSansAncienne() =
        assertEquals(LieuInitial.Aucun(RaisonSansPosition.INDISPONIBLE), lieuInitial(true, null, null))

    @Test fun ancienneAvecSonHeure() {
        assertEquals(LieuInitial.Ancien(ancienne, RaisonSansPosition.INDISPONIBLE), lieuInitial(true, null, ancienne))
        assertEquals(LieuInitial.Ancien(ancienne, RaisonSansPosition.REFUSEE), lieuInitial(false, lille, ancienne))
    }
}
