package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TempsDuJourTest {
    private val date = LocalDate.parse("2026-12-23")

    /** Une heure par code : la nuit de 0 h à 7 h et après 18 h. */
    private fun heures(vararg codes: Pair<IntRange, Int>, autre: Int = 3, voile: Boolean = false) = (0..23).map { h ->
        val code = codes.firstOrNull { h in it.first }?.second ?: autre
        Heure(Instant.EPOCH.plusSeconds(3600L * h), codeMeteo = code, estJour = h in 8..17, voile = voile)
    }

    private fun jour(pluvieux: Boolean, risque: Int? = null, code: Int = 61) =
        Jour(date, codeMeteo = code, pluvieux = pluvieux, risquePluie = risque)

    private fun icone(jour: Jour, heures: List<Heure>, echeance: Int = 1) = tempsDuJour(jour, heures, echeance).icone

    @Test fun uneBruineSansCumulNeFaitPasUnJourDePluie() =
        assertEquals(Icone.COUVERT, icone(jour(false), heures(9..10 to 51)))

    @Test fun laPluieDeNuitNeChangePasLIconeDuJour() =
        assertEquals(Icone.SOLEIL, icone(jour(true, 90), heures(0..5 to 63, autre = 0)))

    @Test fun pluieDeJourAnnoncee() =
        assertEquals(Icone.PLUIE, icone(jour(true, 90), heures(8..15 to 63)))

    @Test fun quelquesHeuresDePluieSontDesAverses() =
        assertEquals(Icone.AVERSES, icone(jour(true, 70), heures(9..11 to 61, autre = 2)))

    @Test fun risqueTropFaiblePourAfficherLaPluie() =
        assertEquals(Icone.COUVERT, icone(jour(true, 30), heures(8..15 to 63)))

    @Test fun orageDeJourToujoursSignale() =
        assertEquals(Icone.ORAGE, icone(jour(false), heures(14..14 to 95)))

    @Test fun cielMoyen() {
        assertEquals(Icone.ECLAIRCIES, icone(jour(false), heures(8..12 to 0, autre = 3)))
        assertEquals(Icone.PEU_NUAGEUX, icone(jour(false), heures(autre = 1)))
    }

    @Test fun brumeLeMatinPuisSoleil() =
        assertEquals(Icone.BRUME_SOLEIL, icone(jour(false), heures(8..10 to 45, autre = 0)))

    @Test fun cielVoile() =
        assertEquals(Icone.CIEL_VOILE, icone(jour(false), heures(autre = 2, voile = true)))

    @Test fun auLoinNiIntensiteNiNuance() {
        assertEquals(Icone.PLUIE, icone(jour(true, 63), heures(8..17 to 65), echeance = 8))
        assertEquals(Icone.SOLEIL, icone(jour(false), heures(8..10 to 45, autre = 0), echeance = 8))
    }

    @Test fun sansHeuresOnGardeLeCodeDuJour() =
        assertEquals(Icone.PLUIE_FAIBLE, icone(jour(true), emptyList()))

    @Test fun intensitesEtVariantes() {
        assertEquals(Icone.BRUINE, temps(53).icone)
        assertEquals(Icone.PLUIE_FAIBLE, temps(61).icone)
        assertEquals(Icone.FORTE_PLUIE, temps(65).icone)
        assertEquals(Icone.VERGLAS, temps(66).icone)
        assertEquals(Icone.GRELE, temps(96).icone)
        assertEquals(Icone.AVERSES_NUIT, temps(81, estJour = false).icone)
        assertEquals(Icone.AVERSES_NEIGE, temps(85).icone)
        assertEquals(Icone.NUIT_PEU_NUAGEUSE, temps(1, estJour = false).icone)
        assertEquals(Icone.CIEL_VOILE, temps(2, voile = true).icone)
        // Un voile ne masque ni la pluie ni le ciel couvert.
        assertEquals(Icone.COUVERT, temps(3, voile = true).icone)
    }

    @Test fun voileSeulementAvecDesNuagesHauts() {
        assertEquals(true, cielVoile(bas = 10.0, moyens = 0.0, hauts = 80.0))
        assertEquals(false, cielVoile(bas = 60.0, moyens = 0.0, hauts = 80.0))
        assertEquals(false, cielVoile(bas = 0.0, moyens = 0.0, hauts = 20.0))
        assertEquals(false, cielVoile(null, null, null))
    }
}
