package fr.meteolibre.core.domain

import java.time.LocalDate
import java.time.ZoneId

/** Tranches de six heures, dans l'ordre à partir de minuit. */
enum class Moment { NUIT, MATIN, APRES_MIDI, SOIR }

data class MomentDuJour(val date: LocalDate, val moment: Moment)

fun grouperParMoment(heures: List<Heure>, fuseau: ZoneId): Map<MomentDuJour, List<Heure>> =
    heures.groupBy {
        val locale = it.instant.atZone(fuseau)
        MomentDuJour(locale.toLocalDate(), Moment.entries[locale.hour / 6])
    }
