package fr.meteolibre.core.domain

import java.time.Instant

data class Coordonnees(val latitude: Double, val longitude: Double)

data class PositionDatee(val lieu: Lieu, val releve: Instant)

enum class RaisonSansPosition { REFUSEE, INDISPONIBLE }

/** Ce que l'application affiche à l'ouverture. */
sealed interface LieuInitial {
    data class Actuel(val lieu: Lieu) : LieuInitial
    data class Ancien(val position: PositionDatee, val raison: RaisonSansPosition) : LieuInitial
    data class Aucun(val raison: RaisonSansPosition) : LieuInitial
}

/** [actuelle] : lieu de la position fraîche, null si elle n'a pas pu être obtenue. */
fun lieuInitial(autorisee: Boolean, actuelle: Lieu?, derniere: PositionDatee?): LieuInitial {
    if (autorisee && actuelle != null) return LieuInitial.Actuel(actuelle)
    val raison = if (autorisee) RaisonSansPosition.INDISPONIBLE else RaisonSansPosition.REFUSEE
    return if (derniere != null) LieuInitial.Ancien(derniere, raison) else LieuInitial.Aucun(raison)
}
