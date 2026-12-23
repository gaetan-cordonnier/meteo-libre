package fr.meteolibre.core.domain

import java.time.Duration
import java.time.Instant

sealed interface AlerteCle {
    /** [jours] entiers restants : 0 le dernier jour. */
    data class Bientot(val jours: Int) : AlerteCle
    data object Expiree : AlerteCle
    data object Refusee : AlerteCle
}

private const val PREAVIS_JOURS = 30

/** Rien à signaler si aucune clé n'a été saisie. [refusee] : Météo-France l'a rejetée. */
fun alerteCle(expiration: Instant?, refusee: Boolean, maintenant: Instant): AlerteCle? {
    if (expiration == null) return null
    if (expiration <= maintenant) return AlerteCle.Expiree
    if (refusee) return AlerteCle.Refusee
    val jours = Duration.between(maintenant, expiration).toDays()
    return if (jours < PREAVIS_JOURS) AlerteCle.Bientot(jours.toInt()) else null
}

/** Palier de notification : un seul envoi à 30 jours, à 7 jours, le dernier jour, puis à l'expiration ou au refus. */
fun palierRappel(alerte: AlerteCle): String = when (alerte) {
    is AlerteCle.Bientot -> if (alerte.jours >= 7) "30" else if (alerte.jours >= 1) "7" else "0"
    AlerteCle.Expiree -> "expiree"
    AlerteCle.Refusee -> "refusee"
}
