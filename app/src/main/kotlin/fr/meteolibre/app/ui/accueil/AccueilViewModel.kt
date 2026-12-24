package fr.meteolibre.app.ui.accueil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.meteolibre.core.data.Chargement
import fr.meteolibre.core.data.memeVille
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Heure
import fr.meteolibre.core.domain.Jour
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PluieProchaine
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.Pluie24h
import fr.meteolibre.core.domain.pluie24h
import fr.meteolibre.core.domain.pluieAffichable
import fr.meteolibre.core.domain.pluieDansLHeure
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant

sealed interface EtatAccueil {
    data object EnCours : EtatAccueil

    /** [erreur] non nulle : les prévisions affichées viennent du cache. */
    data class Contenu(
        val previsions: Previsions,
        val maintenant: Heure?,
        val aujourdhui: Jour?,
        val prochaines: List<Heure>,
        val erreur: ErreurSource?,
        val pluie: PluieProchaine? = null,
        /** Heure du calcul, pour placer le soleil et la lune. */
        val instant: Instant = previsions.releve,
        /** Heure par heure : disponible partout, contrairement au quart d'heure. */
        val pluie24: Pluie24h? = null,
    ) : EtatAccueil

    data class Erreur(val erreur: ErreurSource) : EtatAccueil
}

class AccueilViewModel(
    private val charger: suspend (Lieu, Boolean) -> Chargement,
    private val horloge: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _etat = MutableStateFlow<EtatAccueil>(EtatAccueil.EnCours)
    val etat: StateFlow<EtatAccueil> = _etat.asStateFlow()
    private var enCours: Job? = null
    private var lieu: Lieu? = null

    fun afficher(nouveau: Lieu) {
        val ancien = lieu
        if (nouveau != ancien) {
            lieu = nouveau
            enCours?.cancel()
            enCours = null
            // La même ville, un peu déplacée : on garde l'affichage pendant l'actualisation.
            if (ancien == null || !ancien.memeVille(nouveau)) _etat.value = EtatAccueil.EnCours
        }
        actualiser()
    }

    fun actualiser(forcer: Boolean = false) {
        val lieu = lieu ?: return
        if (enCours?.isActive == true) return
        if (_etat.value is EtatAccueil.Erreur) _etat.value = EtatAccueil.EnCours
        enCours = viewModelScope.launch { _etat.value = etat(charger(lieu, forcer)) }
    }

    private fun etat(chargement: Chargement): EtatAccueil {
        val p = chargement.previsions ?: return EtatAccueil.Erreur(chargement.erreur ?: ErreurSource.Format)
        val instant = horloge.instant()
        val aVenir = p.heures.filter { it.instant > instant.minus(Duration.ofHours(1)) }
        val jour = instant.atZone(p.lieu.fuseau).toLocalDate()
        return EtatAccueil.Contenu(
            p, aVenir.firstOrNull(), p.jours.firstOrNull { it.date == jour }, aVenir.take(24), chargement.erreur,
            if (pluieAffichable(p.lieu)) pluieDansLHeure(p.pluie, instant) else null,
            instant,
            pluie24 = pluie24h(p.heures, instant),
        )
    }
}
