package fr.meteolibre.app

import fr.meteolibre.app.ui.villes.LieuViewModel
import fr.meteolibre.app.ui.villes.Selection
import fr.meteolibre.core.data.Villes
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.LieuInitial
import fr.meteolibre.core.domain.RaisonSansPosition
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.SourceLieux
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class LieuViewModelTest {
    @get:Rule val dossier = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val madrid = Lieu("Madrid", 40.42, -3.70, "ES", null, ZoneId.of("Europe/Madrid"))
    private val recherches = mutableListOf<String>()
    private var permise = true
    private var position: Lieu? = lille

    @Before fun avant() = Dispatchers.setMain(dispatcher)
    @After fun apres() = Dispatchers.resetMain()

    private fun modele() = LieuViewModel(
        Villes(File(dossier.root, "villes.json")),
        object : SourceLieux {
            override suspend fun chercher(texte: String): Resultat<List<Lieu>> {
                recherches += texte
                return Resultat.Succes(listOf(madrid))
            }
        },
        { permise },
        { position },
    )

    private fun test(bloc: suspend TestScope.() -> Unit) = runTest(dispatcher) { bloc() }

    @Test fun laVilleConsulteeNeRemplacePasLaPosition() = test {
        val m = modele()
        m.premierPlan(); advanceUntilIdle()
        m.choisir(madrid)
        // Simple reprise (fenêtre de permission, rotation) : la ville reste.
        m.premierPlan(); advanceUntilIdle()
        assertEquals(Selection.Choisie(madrid), m.selection.value)
        m.arrierePlan()
        m.premierPlan(); advanceUntilIdle()
        assertEquals(Selection.DePosition(LieuInitial.Actuel(lille)), m.selection.value)
    }

    @Test fun refusSansPositionConnue() = test {
        permise = false
        val m = modele()
        m.premierPlan(); advanceUntilIdle()
        assertEquals(Selection.DePosition(LieuInitial.Aucun(RaisonSansPosition.REFUSEE)), m.selection.value)
    }

    @Test fun sansPositionOnOuvreSurLaDerniereVilleConsultee() = test {
        val m = modele()
        m.premierPlan(); advanceUntilIdle()
        m.choisir(madrid)
        // Localisation coupée : la position connue (Lille) ne revient pas.
        permise = false
        val relance = modele()
        relance.premierPlan(); advanceUntilIdle()
        assertEquals(Selection.Choisie(madrid), relance.selection.value)
    }

    @Test fun sansPositionNiHistoriqueOnOuvreSurUnFavori() = test {
        permise = false
        val m = modele()
        m.basculerFavori(madrid)
        m.premierPlan(); advanceUntilIdle()
        assertEquals(Selection.Choisie(madrid), m.selection.value)
    }

    @Test fun positionPerdueLaDerniereEstReprise() = test {
        val m = modele()
        m.premierPlan(); advanceUntilIdle()
        position = null
        m.suivrePosition(); advanceUntilIdle()
        assertEquals("Lille", m.selection.value.lieuAffiche()!!.nom)
        assert((m.selection.value as Selection.DePosition).initial is LieuInitial.Ancien)
    }

    @Test fun antiRebondEtDeuxCaracteresMinimum() = test {
        val m = modele()
        m.saisir("m"); advanceUntilIdle()
        m.saisir("ma"); advanceTimeBy(100)
        m.saisir("mad"); advanceUntilIdle()
        assertEquals(listOf("mad"), recherches)
        assertEquals(listOf(madrid), m.etat.value.resultats)
    }
}
