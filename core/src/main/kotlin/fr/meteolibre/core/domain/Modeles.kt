package fr.meteolibre.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** [pays] : code ISO 3166-1 à deux lettres. [departement] : code INSEE, seulement en France. */
data class Lieu(
    val nom: String,
    val latitude: Double,
    val longitude: Double,
    val pays: String,
    val departement: String?,
    val fuseau: ZoneId,
)

/** Unités : °C, mm, %, km/h, degrés. [pluie] : cumul de l'heure précédente. Une donnée absente vaut null. */
data class Heure(
    val instant: Instant,
    val temperature: Double? = null,
    val ressenti: Double? = null,
    val pluie: Double? = null,
    val risquePluie: Int? = null,
    val codeMeteo: Int? = null,
    val vent: Double? = null,
    val rafales: Double? = null,
    val directionVent: Int? = null,
    val uv: Double? = null,
    val estJour: Boolean? = null,
    /** Seuls des nuages hauts voilent le ciel. */
    val voile: Boolean = false,
)

data class Jour(
    val date: LocalDate,
    val codeMeteo: Int? = null,
    val temperatureMin: Double? = null,
    val temperatureMax: Double? = null,
    val pluie: Double? = null,
    /** Le cumul dépasse le seuil retenu pour l'échéance (voir docs/fiabilite.md). */
    val pluvieux: Boolean? = null,
    val risquePluie: Int? = null,
    val vent: Double? = null,
    val rafales: Double? = null,
    val uv: Double? = null,
    val lever: Instant? = null,
    val coucher: Instant? = null,
)

/** Cumul sur les 15 minutes commençant à [debut]. */
data class PasPluie(val debut: Instant, val millimetres: Double?)

data class PluieHeure(val pas: List<PasPluie>)

data class Previsions(
    val lieu: Lieu,
    val releve: Instant,
    val heures: List<Heure>,
    val jours: List<Jour>,
    val pluie: PluieHeure,
)

enum class Couleur { VERT, JAUNE, ORANGE, ROUGE }

/** [type] : identifiant de phénomène de l'API Vigilance. */
data class Phenomene(val type: Int, val couleur: Couleur)

data class PeriodeVigilance(
    val debut: Instant,
    val fin: Instant,
    val couleur: Couleur,
    val phenomenes: List<Phenomene>,
    /** Couleur de chaque département de métropole, pour la carte. */
    val departements: Map<String, Couleur> = emptyMap(),
)

data class Vigilance(val departement: String, val releve: Instant, val periodes: List<PeriodeVigilance>) {
    /** Sans les périodes terminées ; null s'il n'en reste aucune. */
    fun valideA(instant: Instant): Vigilance? =
        periodes.filter { it.fin > instant }.takeIf { it.isNotEmpty() }?.let { copy(periodes = it) }
}
