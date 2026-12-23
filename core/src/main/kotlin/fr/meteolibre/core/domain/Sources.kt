package fr.meteolibre.core.domain

sealed interface ErreurSource {
    data object Reseau : ErreurSource
    data object Quota : ErreurSource
    /** Clé absente, refusée ou expirée. */
    data object Cle : ErreurSource
    data object Format : ErreurSource
}

sealed interface Resultat<out T> {
    data class Succes<T>(val valeur: T) : Resultat<T>
    data class Echec(val erreur: ErreurSource) : Resultat<Nothing>
}

interface SourcePrevisions {
    suspend fun previsions(lieu: Lieu): Resultat<Previsions>
}

interface SourceVigilance {
    suspend fun vigilance(departement: String): Resultat<Vigilance>
}

interface SourceLieux {
    suspend fun chercher(texte: String): Resultat<List<Lieu>>
}
