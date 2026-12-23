package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class OpenMeteoTest {
    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val madrid = Lieu("Madrid", 40.42, -3.70, "ES", null, ZoneId.of("Europe/Madrid"))
    private val horloge = Clock.fixed(Instant.parse("2026-12-23T11:00:00Z"), ZoneOffset.UTC)

    private fun fixture(nom: String) = javaClass.getResource("/openmeteo/$nom.json")!!.readText()

    private fun lire(lieu: Lieu, statut: Int = 200, corps: String) = runBlocking {
        OpenMeteo({ _, _ -> ReponseHttp(statut, corps) }, horloge).previsions(lieu)
    }

    private fun succes(r: Resultat<Previsions>) = (r as Resultat.Succes).valeur

    @Test fun decodeLille() {
        val p = succes(lire(lille, corps = fixture("lille")))
        assertEquals(16, p.jours.size)
        assertEquals(384, p.heures.size)
        assertEquals(LocalDate.parse("2026-12-23"), p.jours.first().date)
        assertEquals(96, p.pluie.pas.size)
    }

    @Test fun cumulDateDuDebutDuQuartDHeure() {
        // Premier horodatage de la réponse : 12:15 à Paris, soit le quart d'heure commençant à 12:00.
        val premier = succes(lire(lille, corps = fixture("lille"))).pluie.pas.first()
        assertEquals(Instant.parse("2026-12-23T11:00:00Z"), premier.debut)
    }

    @Test fun moyenneDesModelesDeLEcheance() {
        // J0 : (MF 11.5 + Auto 10.9 + ECMWF 11.1 + ICON 11.7) / 4
        val jour = succes(lire(lille, corps = fixture("lille"))).jours.first()
        assertEquals(11.3, jour.temperatureMax!!, 0.001)
    }

    @Test fun modeleAbsentIgnore() {
        // Au-delà de 7 jours, MF et ICON n'ont plus de données : la moyenne reste définie.
        val jours = succes(lire(lille, corps = fixture("lille"))).jours
        assertTrue(jours.subList(8, 14).all { it.temperatureMax != null && it.risquePluie != null })
    }

    @Test fun valeurManquanteEstNulle() {
        // Dernier jour : le choix automatique s'arrête à 15 jours, seul GFS en couvre 16.
        val dernier = succes(lire(lille, corps = fixture("lille"))).jours.last()
        assertNull(dernier.rafales)
        // L'icône vient alors de GFS, pour ne pas afficher un tiret.
        assertNotNull(dernier.codeMeteo)
        assertEquals(dernier.temperatureMax!!, 4.3, 0.001)
    }

    @Test fun decodeMadridAvecLeSeulChoixAutomatique() {
        val p = succes(lire(madrid, corps = fixture("madrid")))
        assertEquals(12.2, p.jours.first().temperatureMax!!, 0.001)
        assertNull(p.jours.first().risquePluie)
        assertEquals(ZoneId.of("Europe/Madrid"), p.lieu.fuseau)
    }

    @Test fun unSeulModeleHorsDeMetropole() {
        val source = OpenMeteo({ _, _ -> ReponseHttp(200, "") })
        assertTrue(source.url(madrid).endsWith("&models=best_match"))
        assertTrue(source.url(lille.copy(departement = "974")).endsWith("&models=best_match"))
        assertTrue(source.url(lille).contains("meteofrance_seamless,best_match,ecmwf_ifs025"))
        assertEquals(listOf(Modele.AUTO), choisirModeles(3, metropole = false).temperature)
        assertFalse(madrid.enMetropole)
    }

    @Test fun risqueDePluieSelonLAccordDesModeles() {
        val demain = choisirModeles(1, metropole = true)
        assertEquals(1, demain.risquePluie(0, 6))
        assertEquals(95, demain.risquePluie(6, 6))
        assertEquals(46, demain.risquePluie(3, 6))
        assertEquals(63, choisirModeles(10, metropole = true).risquePluie(3, 3))
        assertNull(demain.risquePluie(0, 0))
    }

    @Test fun erreursTypees() {
        fun erreur(statut: Int, corps: String) = (lire(lille, statut, corps) as Resultat.Echec).erreur
        assertEquals(ErreurSource.Quota, erreur(429, ""))
        assertEquals(ErreurSource.Format, erreur(200, fixture("lille").take(500)))
        assertEquals(ErreurSource.Format, erreur(200, "{}"))
        val horsLigne = runBlocking { OpenMeteo({ _, _ -> throw IOException() }).previsions(lille) }
        assertEquals(Resultat.Echec(ErreurSource.Reseau), horsLigne)
    }
}
