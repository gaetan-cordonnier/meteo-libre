package fr.meteolibre.app.ui.reglages

import androidx.lifecycle.ViewModel
import fr.meteolibre.core.data.Reglages
import fr.meteolibre.core.data.StockageReglages
import fr.meteolibre.core.data.expirationCle
import fr.meteolibre.core.data.nettoyerCle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Instant

interface CoffreCle {
    fun lire(): String?

    /** null efface la clé. */
    fun ecrire(cle: String?)
}

data class EtatReglages(
    val reglages: Reglages = Reglages(),
    val cleRenseignee: Boolean = false,
    val expirationCle: Instant? = null,
    val cleRefusee: Boolean = false,
)

class ReglagesViewModel(
    private val stockage: StockageReglages,
    private val coffre: CoffreCle,
    private val replanifier: (Reglages) -> Unit = {},
) : ViewModel() {
    private val _etat = MutableStateFlow(etatInitial())
    val etat: StateFlow<EtatReglages> = _etat.asStateFlow()

    private fun etatInitial(): EtatReglages {
        val cle = coffre.lire()
        return EtatReglages(stockage.lire(), cle != null, cle?.let(::expirationCle))
    }

    fun modifier(reglages: Reglages) {
        val ancien = _etat.value.reglages
        stockage.ecrire(reglages)
        // Les unités et le thème ne décalent pas les notifications prévues.
        if (reglages.copy(temperature = ancien.temperature, vent = ancien.vent, theme = ancien.theme, couleurClaire = ancien.couleurClaire, couleurSombre = ancien.couleurSombre, tailleTexte = ancien.tailleTexte, monochrome = ancien.monochrome, contraste = ancien.contraste, photos = ancien.photos, iss = ancien.iss, saints = ancien.saints, tuiles = ancien.tuiles) != ancien) {
            replanifier(reglages)
        }
        _etat.update { it.copy(reglages = reglages) }
    }

    /** Une saisie invalide ne remplace pas la clé déjà enregistrée. */
    fun enregistrerCle(saisie: String) {
        val cle = nettoyerCle(saisie)
        if (cle == null) {
            _etat.update { it.copy(cleRefusee = true) }
        } else {
            coffre.ecrire(cle)
            _etat.update { it.copy(cleRenseignee = true, expirationCle = expirationCle(cle), cleRefusee = false) }
        }
    }

    fun effacerCle() {
        coffre.ecrire(null)
        _etat.update { it.copy(cleRenseignee = false, expirationCle = null, cleRefusee = false) }
    }
}
