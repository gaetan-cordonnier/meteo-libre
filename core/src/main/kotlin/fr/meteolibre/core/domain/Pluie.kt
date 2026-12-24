package fr.meteolibre.core.domain

import java.time.Duration
import java.time.Instant

/*
 * Seuils par quart d'heure, déduits d'intensités horaires : faible sous 3 mm/h,
 * modérée sous 8 mm/h, forte au-delà. En dessous de 0,1 mm, on considère qu'il ne pleut pas.
 */
private const val SEUIL_PLUIE = 0.1
private const val SEUIL_MODEREE = 0.75
private const val SEUIL_FORTE = 2.0

enum class Intensite { SEC, FAIBLE, MODEREE, FORTE }

fun intensite(mm: Double): Intensite = when {
    mm < SEUIL_PLUIE -> Intensite.SEC
    mm < SEUIL_MODEREE -> Intensite.FAIBLE
    mm < SEUIL_FORTE -> Intensite.MODEREE
    else -> Intensite.FORTE
}

/** Hauteur sur le graphique : 0 sec, 1 faible, 2 modérée, 3 forte, linéaire entre les repères. */
fun niveau(mm: Double): Double = when {
    mm < SEUIL_PLUIE -> mm.coerceAtLeast(0.0) / SEUIL_PLUIE
    mm < SEUIL_MODEREE -> 1 + (mm - SEUIL_PLUIE) / (SEUIL_MODEREE - SEUIL_PLUIE)
    mm < SEUIL_FORTE -> 2 + (mm - SEUIL_MODEREE) / (SEUIL_FORTE - SEUIL_MODEREE)
    else -> 3.0
}

sealed interface ResumePluie {
    data object Sec : ResumePluie
    data class Attendue(val debut: Instant, val intensite: Intensite) : ResumePluie
    /** [fin] nulle : il pleut jusqu'au bout de la période. [reprise] : retour de la pluie après la fin. */
    data class EnCours(val intensite: Intensite, val fin: Instant?, val reprise: Instant? = null) : ResumePluie
}

data class PluieProchaine(val debuts: List<Instant>, val millimetres: List<Double>, val resume: ResumePluie)

private const val NOMBRE_DE_PAS = 5
private val QUART_D_HEURE: Duration = Duration.ofMinutes(15)

/** Quart d'heure en cours et les quatre suivants ; null si une donnée manque. */
fun pluieDansLHeure(pluie: PluieHeure, maintenant: Instant): PluieProchaine? {
    val pas = pluie.pas.filter { it.debut + QUART_D_HEURE > maintenant }.take(NOMBRE_DE_PAS)
    if (pas.size < NOMBRE_DE_PAS || pas.first().debut > maintenant) return null
    val mm = pas.map { it.millimetres ?: return null }
    val premiere = mm.indexOfFirst { intensite(it) != Intensite.SEC }
    val resume = when (premiere) {
        -1 -> ResumePluie.Sec
        0 -> {
            val fin = mm.indexOfFirst { intensite(it) == Intensite.SEC }
            val reprise = if (fin < 0) -1 else (fin until mm.size).firstOrNull { intensite(mm[it]) != Intensite.SEC } ?: -1
            ResumePluie.EnCours(intensite(mm[0]), pas.getOrNull(fin)?.debut, pas.getOrNull(reprise)?.debut)
        }
        else -> ResumePluie.Attendue(pas[premiere].debut, intensite(mm[premiere]))
    }
    return PluieProchaine(pas.map { it.debut }, mm, resume)
}

/** Pluie tombée dans l'heure qui s'achève à [heure]. */
data class TrancheHoraire(val heure: Instant, val millimetres: Double)

data class Pluie24h(val tranches: List<TrancheHoraire>) {
    val total: Double get() = tranches.sumOf { it.millimetres }

    /** Première heure aussi pluvieuse que ce que la vue d'une heure appelle de la pluie, sur quatre quarts d'heure. */
    val averse: TrancheHoraire? get() = tranches.firstOrNull { it.millimetres >= 4 * SEUIL_PLUIE }

    /** Au moins une trace de pluie. */
    val gouttes: Boolean get() = tranches.any { it.millimetres >= SEUIL_PLUIE }
}

private const val NOMBRE_D_HEURES = 24

/** Les 24 prochaines heures rondes, datées comme la bande horaire ; null s'il en manque une. */
fun pluie24h(heures: List<Heure>, maintenant: Instant): Pluie24h? {
    val aVenir = heures.filter { it.instant > maintenant }.take(NOMBRE_D_HEURES)
    if (aVenir.size < NOMBRE_D_HEURES || aVenir.first().instant > maintenant + Duration.ofHours(1)) return null
    return Pluie24h(aVenir.map { TrancheHoraire(it.instant, it.pluie ?: return null) })
}

/** Niveau sur le graphique d'un cumul horaire : les mêmes intensités que par quart d'heure. */
fun niveauHoraire(mm: Double): Double = niveau(mm / 4)

/** Hors de ces zones, Open-Meteo interpole les quarts d'heure à partir de valeurs horaires. */
fun pluieAffichable(lieu: Lieu): Boolean =
    (lieu.pays == "FR" && lieu.departement?.startsWith("97") != true) ||
        lieu.pays in setOf("BE", "LU", "CH", "DE", "NL", "AT", "US")

/** Pentes d'une courbe monotone (Fritsch-Carlson) : elle ne dépasse jamais les points qu'elle relie. */
fun pentes(valeurs: List<Double>): List<Double> {
    if (valeurs.size < 2) return valeurs.map { 0.0 }
    val d = valeurs.zipWithNext { a, b -> b - a }
    return valeurs.indices.map { i ->
        val avant = d.getOrNull(i - 1)
        val apres = d.getOrNull(i)
        when {
            avant == null -> apres!!
            apres == null -> avant
            avant * apres <= 0 -> 0.0
            else -> 2 * avant * apres / (avant + apres)
        }
    }
}
