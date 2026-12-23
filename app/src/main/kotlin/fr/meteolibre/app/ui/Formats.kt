package fr.meteolibre.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fr.meteolibre.core.data.Reglages
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val date = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)
private val heureMinute = DateTimeFormatter.ofPattern("HH 'h' mm", Locale.FRANCE)

private val court = DateTimeFormatter.ofPattern("EEE d", Locale.FRANCE)

const val ABSENT = "–"

/** Unités choisies dans les paramètres ; un état Compose, pour redessiner au changement. */
var unites by mutableStateOf(Reglages())

fun degres(valeur: Double?): String = valeur?.let { "${unites.temperature.convertir(it).roundToInt()}°" } ?: ABSENT
fun vitesse(kmh: Double?): String = "${kmh?.let { unites.vent.convertir(it) } ?: ABSENT} ${unites.vent.symbole}"
fun entier(valeur: Double?): String = valeur?.roundToInt()?.toString() ?: ABSENT
fun dateLongue(jour: LocalDate): String = date.format(jour).replaceFirstChar { it.titlecase(Locale.FRANCE) }
fun jourCourt(jour: LocalDate): String = court.format(jour).replaceFirstChar { it.titlecase(Locale.FRANCE) }
fun heure(instant: Instant, fuseau: ZoneId): String = heureMinute.format(instant.atZone(fuseau))
