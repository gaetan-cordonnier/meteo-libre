package fr.meteolibre.app

import fr.meteolibre.app.ui.vigilance.EtatVigilance
import fr.meteolibre.app.ui.vigilance.VigilanceViewModel
import fr.meteolibre.core.data.ChargementVigilance
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PeriodeVigilance
import fr.meteolibre.core.domain.Vigilance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class VigilanceViewModelTest {
    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))

    @Before fun avant() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun apres() = Dispatchers.resetMain()

    private fun vigilance(couleur: Couleur) =
        Vigilance("59", Instant.EPOCH, listOf(PeriodeVigilance(Instant.EPOCH, Instant.EPOCH, couleur, emptyList())))

    private fun etat(reponse: ChargementVigilance, lieu: Lieu = lille): EtatVigilance {
        val m = VigilanceViewModel { _, _ -> reponse }
        m.afficher(lieu)
        return m.etat.value
    }

    @Test fun sansCle() = assertEquals(EtatVigilance.SansCle, etat(ChargementVigilance(null, ErreurSource.Cle)))

    @Test fun vertEtOrange() {
        for (couleur in listOf(Couleur.VERT, Couleur.ORANGE)) {
            assertEquals(EtatVigilance.Contenu(vigilance(couleur), null), etat(ChargementVigilance(vigilance(couleur))))
        }
    }

    @Test fun horsLigne() {
        assertEquals(
            EtatVigilance.Contenu(vigilance(Couleur.JAUNE), ErreurSource.Reseau),
            etat(ChargementVigilance(vigilance(Couleur.JAUNE), ErreurSource.Reseau)),
        )
        assertEquals(EtatVigilance.Erreur(ErreurSource.Reseau), etat(ChargementVigilance(null, ErreurSource.Reseau)))
    }

    @Test fun horsMetropole() = assertEquals(
        EtatVigilance.Indisponible,
        etat(ChargementVigilance(vigilance(Couleur.ROUGE)), lille.copy(pays = "ES", departement = null)),
    )
}
