package fr.meteolibre.core.domain

import kotlin.math.roundToInt

/**
 * Couleur d'une rafale en km/h, ou null si elle n'a rien de notable.
 * Seuils propres à l'application : ceux de la vigilance officielle changent d'un département à l'autre.
 */
fun niveauRafales(kmh: Double?): Couleur? {
    val vitesse = kmh?.roundToInt() ?: return null
    return when {
        vitesse >= 100 -> Couleur.ROUGE
        vitesse >= 80 -> Couleur.ORANGE
        vitesse >= 50 -> Couleur.JAUNE
        else -> null
    }
}

/** Secteur de 0 (nord) à 7 (nord-ouest), dans le sens des aiguilles d'une montre. */
fun secteurVent(degres: Int): Int = (degres / 45.0).roundToInt().mod(8)
