package fr.meteolibre.core.domain

import kotlin.math.roundToInt

/** Au-delà, les prévisions se trompent trop pour distinguer intensités et nuances (docs/fiabilite.md). */
private const val ECHEANCE_PRECISE = 4
private const val RISQUE_MINIMAL = 40

/**
 * Le temps qui résume une journée, d'après les heures où il fait jour.
 * Le code quotidien d'Open-Meteo retient le plus marqué des 24 heures : une bruine de nuit suffisait
 * à annoncer un jour de pluie. [echeance] : nombre de jours après aujourd'hui.
 */
fun tempsDuJour(jour: Jour, heures: List<Heure>, echeance: Int): Temps {
    val precis = echeance <= ECHEANCE_PRECISE
    fun simple(code: Int?) = when {
        precis || code == null -> code
        code in 51..55 || code in 61..65 -> 63
        code in 71..77 -> 73
        code in 80..82 -> 81
        else -> code
    }
    val diurnes = heures.filter { it.estJour == true && it.codeMeteo != null }
    if (diurnes.isEmpty()) return temps(simple(jour.codeMeteo))
    val codes = diurnes.mapNotNull { it.codeMeteo }

    // L'orage, la neige et le verglas se signalent même brefs.
    val dangereux = codes.filter { it >= 95 || it in 71..77 || it in 85..86 || it in listOf(56, 57, 66, 67) }
    if (dangereux.isNotEmpty()) return temps(simple(dangereux.max()))

    val humides = codes.filter { it in 51..82 }
    // La pluie n'est annoncée que si le cumul du jour et son risque le confirment.
    val annoncee = (jour.pluvieux ?: (humides.size >= 3)) && (jour.risquePluie ?: 100) >= RISQUE_MINIMAL
    if (annoncee && humides.isNotEmpty()) {
        val frequent = humides.groupingBy { it }.eachCount().entries.maxWith(compareBy({ it.value }, { it.key })).key
        // Une pluie qui n'occupe qu'une petite part de la journée laisse place à des éclaircies.
        val passagere = humides.size * 3 <= codes.size && frequent in 61..65
        return temps(simple(if (passagere) frequent + 19 - (frequent - 61) / 2 else frequent))
    }

    val brume = codes.count { it == 45 || it == 48 }
    if (brume * 2 >= codes.size) return temps(45)
    val ciel = codes.filter { it <= 3 }
    val moyenne = if (ciel.isEmpty()) 3 else ciel.average().roundToInt()
    if (precis && brume >= 2 && moyenne <= 1) return Temps("Brume puis soleil", Icone.BRUME_SOLEIL)
    val voile = precis && diurnes.count { it.voile } * 2 > diurnes.size
    return temps(moyenne, voile = voile)
}
