/*
 * Portage Kotlin de SunCalc 1.9.0 (https://github.com/mourner/suncalc),
 * Copyright (c) 2014, Vladimir Agafonkin, licence BSD à deux clauses
 * (texte dans maquettes/tiers/suncalc-LICENSE.txt).
 */
package fr.meteolibre.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

private const val RAD = PI / 180
private const val JOUR_MS = 86_400_000.0
private const val J2000 = 2_451_545.0
private const val OBLIQUITE = RAD * 23.4397

private fun jours(instant: Instant) = instant.toEpochMilli() / JOUR_MS - 0.5 + 2_440_588 - J2000
private fun instantJulien(j: Double) = Instant.ofEpochMilli(((j + 0.5 - 2_440_588) * JOUR_MS).toLong())

private class Equatoriales(val ascension: Double, val declinaison: Double, val distance: Double = 0.0)

private fun equatoriales(l: Double, b: Double, distance: Double = 0.0) = Equatoriales(
    atan2(sin(l) * cos(OBLIQUITE) - tan(b) * sin(OBLIQUITE), cos(l)),
    asin(sin(b) * cos(OBLIQUITE) + cos(b) * sin(OBLIQUITE) * sin(l)),
    distance,
)

private fun anomalieSolaire(d: Double) = RAD * (357.5291 + 0.98560028 * d)

private fun longitudeSolaire(m: Double): Double {
    val centre = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
    return m + centre + RAD * 102.9372 + PI
}

private fun soleil(d: Double) = equatoriales(longitudeSolaire(anomalieSolaire(d)), 0.0)

private fun lune(d: Double): Equatoriales {
    val l = RAD * (218.316 + 13.176396 * d)
    val m = RAD * (134.963 + 13.064993 * d)
    val f = RAD * (93.272 + 13.229350 * d)
    return equatoriales(l + RAD * 6.289 * sin(m), RAD * 5.128 * sin(f), 385001 - 20905 * cos(m))
}

/** Instants du jour ; null quand le soleil ne franchit pas la hauteur voulue (jour ou nuit polaire). */
data class HeuresSolaires(
    val aube: Instant?,
    val lever: Instant?,
    val midi: Instant,
    val coucher: Instant?,
    val crepuscule: Instant?,
)

fun heuresSolaires(date: LocalDate, latitude: Double, longitude: Double, fuseau: ZoneId): HeuresSolaires {
    val ouest = RAD * -longitude
    val phi = RAD * latitude
    val d = jours(date.atTime(12, 0).atZone(fuseau).toInstant())
    val j0 = 0.0009
    val n = round(d - j0 - ouest / (2 * PI))
    fun transit(angle: Double) = j0 + (angle + ouest) / (2 * PI) + n
    val ds = transit(0.0)
    val m = anomalieSolaire(ds)
    val l = longitudeSolaire(m)
    val declinaison = equatoriales(l, 0.0).declinaison
    fun julien(ds: Double) = J2000 + ds + 0.0053 * sin(m) - 0.0069 * sin(2 * l)
    val midi = julien(ds)

    fun passages(hauteur: Double): Pair<Instant, Instant>? {
        val cosinus = (sin(hauteur * RAD) - sin(phi) * sin(declinaison)) / (cos(phi) * cos(declinaison))
        if (cosinus !in -1.0..1.0) return null
        val soir = julien(transit(acos(cosinus)))
        return instantJulien(midi - (soir - midi)) to instantJulien(soir)
    }
    val horizon = passages(-0.833)
    val civil = passages(-6.0)
    return HeuresSolaires(civil?.first, horizon?.first, instantJulien(midi), horizon?.second, civil?.second)
}

/** Degrés ; azimut compté depuis le nord vers l'est. */
data class PositionAstre(val azimut: Double, val elevation: Double)

private fun position(d: Double, c: Equatoriales, latitude: Double, longitude: Double): PositionAstre {
    val phi = RAD * latitude
    val angleHoraire = RAD * (280.16 + 360.9856235 * d) - RAD * -longitude - c.ascension
    val azimut = atan2(sin(angleHoraire), cos(angleHoraire) * sin(phi) - tan(c.declinaison) * cos(phi))
    val elevation = asin(sin(phi) * sin(c.declinaison) + cos(phi) * cos(c.declinaison) * cos(angleHoraire))
    return PositionAstre((azimut / RAD + 180).mod(360.0), elevation / RAD)
}

fun positionLune(instant: Instant, latitude: Double, longitude: Double): PositionAstre {
    val d = jours(instant)
    val brute = position(d, lune(d), latitude, longitude)
    // Réfraction atmosphérique (Meeus, formule 16.4).
    val h = (brute.elevation * RAD).coerceAtLeast(0.0)
    val refraction = 0.0002967 / tan(h + 0.00312536 / (h + 0.08901179))
    return brute.copy(elevation = brute.elevation + refraction / RAD)
}

enum class PhaseLune(val libelle: String) {
    NOUVELLE("Nouvelle lune"),
    PREMIER_CROISSANT("Premier croissant"),
    PREMIER_QUARTIER("Premier quartier"),
    GIBBEUSE_CROISSANTE("Lune gibbeuse croissante"),
    PLEINE("Pleine lune"),
    GIBBEUSE_DECROISSANTE("Lune gibbeuse décroissante"),
    DERNIER_QUARTIER("Dernier quartier"),
    DERNIER_CROISSANT("Dernier croissant"),
}

/** [eclairee] : part visible éclairée, de 0 à 1. [cycle] : 0 nouvelle lune, 0,5 pleine lune. */
data class Lune(val eclairee: Double, val cycle: Double)

fun lune(instant: Instant): Lune {
    val d = jours(instant)
    val s = soleil(d)
    val m = lune(d)
    val distanceSoleil = 149_598_000.0
    val phi = acos(
        sin(s.declinaison) * sin(m.declinaison) +
            cos(s.declinaison) * cos(m.declinaison) * cos(s.ascension - m.ascension),
    )
    val inclinaison = atan2(distanceSoleil * sin(phi), m.distance - distanceSoleil * cos(phi))
    val angle = atan2(
        cos(s.declinaison) * sin(s.ascension - m.ascension),
        sin(s.declinaison) * cos(m.declinaison) -
            cos(s.declinaison) * sin(m.declinaison) * cos(s.ascension - m.ascension),
    )
    return Lune((1 + cos(inclinaison)) / 2, 0.5 + 0.5 * inclinaison * (if (angle < 0) -1 else 1) / PI)
}

/** Une phase principale n'est annoncée que le jour (heure locale) où elle se produit. */
fun phaseDuJour(date: LocalDate, fuseau: ZoneId): PhaseLune {
    val debut = lune(date.atStartOfDay(fuseau).toInstant()).cycle * 4
    val fin = lune(date.plusDays(1).atStartOfDay(fuseau).toInstant()).cycle * 4
    val quart = floor(debut).toInt()
    // La fin revient sous le début quand la nouvelle lune tombe dans la journée.
    return if (floor(fin).toInt() != quart || fin < debut) PhaseLune.entries[(quart + 1) % 4 * 2]
    else PhaseLune.entries[quart * 2 + 1]
}
