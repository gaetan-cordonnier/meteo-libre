package fr.meteolibre.app.ui.vigilance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.meteolibre.core.data.ChargementVigilance
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Vigilance
import fr.meteolibre.core.domain.modules
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EtatVigilance {
    /** Pas de lieu, ou lieu hors métropole. */
    data object Indisponible : EtatVigilance
    data object EnCours : EtatVigilance

    /** Clé absente, refusée ou expirée. */
    data object SansCle : EtatVigilance
    data class Contenu(val vigilance: Vigilance, val erreur: ErreurSource?) : EtatVigilance
    data class Erreur(val erreur: ErreurSource) : EtatVigilance
}

class VigilanceViewModel(private val charger: suspend (String, Boolean) -> ChargementVigilance) : ViewModel() {
    private val _etat = MutableStateFlow<EtatVigilance>(EtatVigilance.Indisponible)
    val etat: StateFlow<EtatVigilance> = _etat.asStateFlow()
    private var departement: String? = null
    private var enCours: Job? = null

    fun afficher(lieu: Lieu?, forcer: Boolean = false) {
        val nouveau = lieu?.takeIf { modules(it).servicesFrancais }?.departement
        if (nouveau != departement) {
            departement = nouveau
            enCours?.cancel()
            // Ne jamais laisser la vigilance d'un autre département à l'écran.
            _etat.value = if (nouveau == null) EtatVigilance.Indisponible else EtatVigilance.EnCours
        } else if (enCours?.isActive == true) {
            return
        }
        if (nouveau == null) return
        enCours = viewModelScope.launch {
            val r = charger(nouveau, forcer)
            _etat.value = when {
                r.erreur == ErreurSource.Cle -> EtatVigilance.SansCle
                r.vigilance != null -> EtatVigilance.Contenu(r.vigilance!!, r.erreur)
                else -> EtatVigilance.Erreur(r.erreur ?: ErreurSource.Format)
            }
        }
    }
}
