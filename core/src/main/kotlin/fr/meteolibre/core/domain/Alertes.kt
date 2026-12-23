package fr.meteolibre.core.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

const val DEPARTEMENTS_SUIVIS_MAXIMUM = 5

enum class Decision { NOUVELLE, IDENTIQUE, AGGRAVEE, LEVEE, RIEN }

/** Phénomènes orange ou rouges du jour et du lendemain, au niveau le plus haut de chacun. */
fun phenomenesGraves(vigilance: Vigilance): Map<Int, Couleur> =
    vigilance.periodes.flatMap { it.phenomenes }
        .filter { it.couleur >= Couleur.ORANGE }
        .groupBy({ it.type }, { it.couleur })
        .mapValues { it.value.max() }

/** [dejaNotifie] : ce qui a été annoncé pour ce département. Une baisse de niveau ne sonne pas. */
fun decider(dejaNotifie: Map<Int, Couleur>, actuel: Map<Int, Couleur>): Decision = when {
    actuel.isEmpty() -> if (dejaNotifie.isEmpty()) Decision.RIEN else Decision.LEVEE
    dejaNotifie.isEmpty() -> Decision.NOUVELLE
    actuel.any { (type, couleur) -> dejaNotifie[type]?.let { couleur > it } ?: true } -> Decision.AGGRAVEE
    else -> Decision.IDENTIQUE
}

/** Position d'abord, puis les favoris, sans doublon. Métropole seulement. */
fun departementsSuivis(position: Lieu?, favoris: List<Lieu>): List<String> =
    (listOfNotNull(position) + favoris).filter { modules(it).servicesFrancais }.mapNotNull { it.departement }
        .distinct().take(DEPARTEMENTS_SUIVIS_MAXIMUM)

/** Délai jusqu'à la prochaine occurrence de [heure] à l'horloge du téléphone. */
fun delaiJusqua(heure: LocalTime, maintenant: ZonedDateTime): Duration {
    var cible = maintenant.with(heure)
    if (!cible.isAfter(maintenant)) cible = maintenant.toLocalDate().plusDays(1).atTime(heure).atZone(maintenant.zone)
    return Duration.between(maintenant, cible)
}
