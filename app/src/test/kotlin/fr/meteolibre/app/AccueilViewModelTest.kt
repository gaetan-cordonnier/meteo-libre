package fr.meteolibre.app

import fr.meteolibre.app.ui.accueil.AccueilViewModel
import fr.meteolibre.app.ui.accueil.EtatAccueil
import fr.meteolibre.core.data.Chargement
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Heure
import fr.meteolibre.core.domain.Jour
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PluieHeure
import fr.meteolibre.core.domain.Previsions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class AccueilViewModelTest {
    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val maintenant = Instant.parse("2026-12-23T11:30:00Z")
    private val debut = Instant.parse("2026-12-22T23:00:00Z")
    private val previsions = Previsions(
        lille, maintenant,
        List(48) { Heure(debut.plusSeconds(3600L * it)) },
        listOf(Jour(LocalDate.parse("2026-12-23")), Jour(LocalDate.parse("2026-12-24"))),
        PluieHeure(emptyList()),
    )

    @Before fun avant() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun apres() = Dispatchers.resetMain()

    private fun modele(reponse: () -> Chargement) =
        AccueilViewModel({ _, _ -> reponse() }, Clock.fixed(maintenant, ZoneOffset.UTC))

    @Test fun chargementAvantLaPremiereReponse() =
        assertEquals(EtatAccueil.EnCours, modele { Chargement(previsions) }.etat.value)

    @Test fun contenuAvecLHeureEnCoursEtVingtQuatreHeures() {
        val m = modele { Chargement(previsions) }
        m.afficher(lille)
        val contenu = m.etat.value as EtatAccueil.Contenu
        assertEquals(Instant.parse("2026-12-23T11:00:00Z"), contenu.maintenant!!.instant)
        assertEquals(24, contenu.prochaines.size)
        assertEquals(LocalDate.parse("2026-12-23"), contenu.aujourdhui!!.date)
        assertEquals(null, contenu.erreur)
    }

    @Test fun erreurSansCachePuisReprise() {
        var reponse = Chargement(null, ErreurSource.Reseau)
        val m = modele { reponse }
        m.afficher(lille)
        assertEquals(EtatAccueil.Erreur(ErreurSource.Reseau), m.etat.value)
        reponse = Chargement(previsions)
        m.actualiser()
        assert(m.etat.value is EtatAccueil.Contenu)
    }

    @Test fun positionLegerementDeplaceeSansEcranDeChargement() {
        val m = modele { Chargement(previsions) }
        m.afficher(lille)
        val vus = mutableListOf<EtatAccueil>()
        val suivi = CoroutineScope(Dispatchers.Main).launch { m.etat.toList(vus) }
        m.afficher(lille.copy(latitude = 50.64))
        assert(EtatAccueil.EnCours !in vus)
        m.afficher(lille.copy(nom = "Arras", latitude = 50.29))
        assert(EtatAccueil.EnCours in vus)
        suivi.cancel()
    }

    @Test fun horsLigneAvecCache() {
        val m = modele { Chargement(previsions, ErreurSource.Reseau) }
        m.afficher(lille)
        assertEquals(ErreurSource.Reseau, (m.etat.value as EtatAccueil.Contenu).erreur)
    }
}
