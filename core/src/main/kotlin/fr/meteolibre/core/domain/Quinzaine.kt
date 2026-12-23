package fr.meteolibre.core.domain

import java.time.LocalDate
import java.time.ZoneId

/** Résumé d'une tranche de six heures : moyennes, et code météo le plus marqué. */
data class Tranche(
    val moment: Moment,
    val temperature: Double?,
    val ressenti: Double?,
    val vent: Double?,
    val codeMeteo: Int?,
)

data class DetailJour(val jour: Jour, val tranches: List<Tranche>)

/** Écart à partir duquel Météo-France n'entre plus dans la moyenne (voir docs/fiabilite.md). */
const val ECHEANCE_SANS_METEO_FRANCE = 5

/** La « nuit » d'un jour est celle qui le suit : de minuit à 6 h le lendemain. */
fun detaillerJours(previsions: Previsions, aujourdhui: LocalDate): List<DetailJour> {
    val groupes = grouperParMoment(previsions.heures, previsions.lieu.fuseau)
    fun tranche(date: LocalDate, moment: Moment): Tranche {
        val heures = groupes[MomentDuJour(if (moment == Moment.NUIT) date.plusDays(1) else date, moment)].orEmpty()
        fun moyenne(valeur: (Heure) -> Double?) = heures.mapNotNull(valeur).takeIf { it.isNotEmpty() }?.average()
        return Tranche(moment, moyenne { it.temperature }, moyenne { it.ressenti }, moyenne { it.vent }, heures.mapNotNull { it.codeMeteo }.maxOrNull())
    }
    val ordre = listOf(Moment.MATIN, Moment.APRES_MIDI, Moment.SOIR, Moment.NUIT)
    return previsions.jours.filter { it.date >= aujourdhui }.map { jour -> DetailJour(jour, ordre.map { tranche(jour.date, it) }) }
}
