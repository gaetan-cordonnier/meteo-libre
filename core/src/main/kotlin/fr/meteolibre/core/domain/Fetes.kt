package fr.meteolibre.core.domain

import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale

/** Fêtes des prénoms : https://github.com/daniel-bocan/namedays, licence MIT (maquettes/tiers). */
private val fetes: Map<String, List<String>> by lazy {
    val texte = checkNotNull(object {}.javaClass.getResource("/fetes.json")).readText()
    Json.decodeFromString<Map<String, List<String>>>(texte)
}

fun fetesDu(date: LocalDate): List<String> =
    fetes[String.format(Locale.ROOT, "%02d-%02d", date.monthValue, date.dayOfMonth)].orEmpty()
