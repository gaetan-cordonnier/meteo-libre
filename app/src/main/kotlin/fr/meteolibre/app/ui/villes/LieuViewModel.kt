package fr.meteolibre.app.ui.villes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.meteolibre.core.data.Villes
import fr.meteolibre.core.data.memeVille
import fr.meteolibre.core.data.proche
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.LieuInitial
import fr.meteolibre.core.domain.PositionDatee
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.SourceLieux
import fr.meteolibre.core.domain.lieuInitial
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

/** Lieu affiché sur l'accueil ; [initial] nul tant qu'on cherche la position. */
sealed interface Selection {
    data object EnCours : Selection
    data class DePosition(val initial: LieuInitial) : Selection
    data class Choisie(val lieu: Lieu) : Selection

    fun lieuAffiche(): Lieu? = when (this) {
        EnCours -> null
        is Choisie -> lieu
        is DePosition -> when (initial) {
            is LieuInitial.Actuel -> initial.lieu
            is LieuInitial.Ancien -> initial.position.lieu
            is LieuInitial.Aucun -> null
        }
    }
}

data class EtatVilles(
    val saisie: String = "",
    /** Null tant qu'aucune recherche n'a abouti. */
    val resultats: List<Lieu>? = null,
    val rechercheEchouee: Boolean = false,
    val favoris: List<Lieu> = emptyList(),
    val historique: List<Lieu> = emptyList(),
)

class LieuViewModel(
    private val villes: Villes,
    private val geocodage: SourceLieux,
    private val autorisee: () -> Boolean,
    private val localiser: suspend () -> Lieu?,
    private val horloge: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _selection = MutableStateFlow<Selection>(Selection.EnCours)
    val selection: StateFlow<Selection> = _selection.asStateFlow()
    private val _etat = MutableStateFlow(EtatVilles(favoris = villes.favoris, historique = villes.historique))
    val etat: StateFlow<EtatVilles> = _etat.asStateFlow()

    private var suivi: Job? = null
    private var recherche: Job? = null
    private var aReprendre = true

    /** Au lancement et à chaque retour au premier plan, la position redevient le lieu affiché. */
    fun premierPlan() {
        if (!aReprendre) return
        aReprendre = false
        suivrePosition()
    }

    fun arrierePlan() {
        aReprendre = true
    }

    fun suivrePosition() {
        suivi?.cancel()
        // Localisation coupée ou refusée : on ouvre sur la ville consultée en dernier, sinon un favori.
        if (!autorisee()) {
            (villes.historique.firstOrNull() ?: villes.favoris.firstOrNull())?.let {
                _selection.value = Selection.Choisie(it)
                return
            }
        }
        suivi = viewModelScope.launch {
            // La dernière position connue s'affiche sans attendre la nouvelle.
            villes.dernierePosition?.let { _selection.value = Selection.DePosition(LieuInitial.Actuel(it.lieu)) }
                ?: run { _selection.value = Selection.EnCours }
            val permise = autorisee()
            val connue = villes.dernierePosition?.lieu
            // À quelques centaines de mètres près, on garde les mêmes coordonnées, donc le même cache.
            val actuelle = (if (permise) localiser() else null)
                ?.let { if (connue != null && connue.memeVille(it) && connue.proche(it, 0.02)) connue else it }
            actuelle?.let { villes.retenirPosition(PositionDatee(it, horloge.instant())) }
            _selection.value = Selection.DePosition(lieuInitial(permise, actuelle, villes.dernierePosition))
        }
    }

    fun choisir(lieu: Lieu) {
        suivi?.cancel()
        villes.ajouterHistorique(lieu)
        _selection.value = Selection.Choisie(lieu)
        saisir("")
        rafraichirListes()
    }

    fun estFavori(lieu: Lieu) = villes.estFavori(lieu)

    fun basculerFavori(lieu: Lieu) {
        villes.basculerFavori(lieu)
        rafraichirListes()
    }

    fun deplacerFavori(lieu: Lieu, decalage: Int) {
        villes.deplacerFavori(lieu, decalage)
        rafraichirListes()
    }

    fun saisir(texte: String) {
        recherche?.cancel()
        _etat.update { it.copy(saisie = texte, resultats = null, rechercheEchouee = false) }
        if (texte.trim().length < 2) return
        recherche = viewModelScope.launch {
            delay(ANTI_REBOND)
            val r = geocodage.chercher(texte)
            _etat.update {
                when (r) {
                    is Resultat.Succes -> it.copy(resultats = r.valeur)
                    is Resultat.Echec -> it.copy(rechercheEchouee = true)
                }
            }
        }
    }

    private fun rafraichirListes() = _etat.update { it.copy(favoris = villes.favoris, historique = villes.historique) }

    private companion object {
        const val ANTI_REBOND = 350L
    }
}
