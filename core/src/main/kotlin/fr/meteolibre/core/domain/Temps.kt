package fr.meteolibre.core.domain

enum class Icone {
    SOLEIL, NUIT, PEU_NUAGEUX, NUIT_PEU_NUAGEUSE, ECLAIRCIES, NUIT_NUAGEUSE, CIEL_VOILE, NUIT_VOILEE,
    COUVERT, BROUILLARD, BRUME_SOLEIL, BRUINE, PLUIE_FAIBLE, PLUIE, FORTE_PLUIE, VERGLAS,
    AVERSES, AVERSES_NUIT, ORAGE, GRELE, NEIGE, AVERSES_NEIGE, AVERSES_NEIGE_NUIT, INCONNU,
}

data class Temps(val libelle: String, val icone: Icone)

/**
 * Ciel voilé : des nuages hauts seuls, que le soleil traverse. Couvertures en %.
 * Règle propre à l'application, non mesurée : Open-Meteo n'a pas de code pour ce temps.
 */
fun cielVoile(bas: Double?, moyens: Double?, hauts: Double?): Boolean =
    bas != null && moyens != null && hauts != null && hauts >= 50 && bas < 25 && moyens < 25

/** Codes WMO documentés sur https://open-meteo.com/en/docs (relevés le 23/12/2026). */
fun temps(code: Int?, estJour: Boolean = true, voile: Boolean = false): Temps {
    fun selon(jour: Icone, nuit: Icone) = if (estJour) jour else nuit
    if (voile && code != null && code in 0..2) return Temps("Ciel voilé", selon(Icone.CIEL_VOILE, Icone.NUIT_VOILEE))
    val averses = selon(Icone.AVERSES, Icone.AVERSES_NUIT)
    val aversesNeige = selon(Icone.AVERSES_NEIGE, Icone.AVERSES_NEIGE_NUIT)
    return when (code) {
        0 -> Temps(if (estJour) "Ensoleillé" else "Ciel dégagé", selon(Icone.SOLEIL, Icone.NUIT))
        1 -> Temps("Peu nuageux", selon(Icone.PEU_NUAGEUX, Icone.NUIT_PEU_NUAGEUSE))
        2 -> Temps(if (estJour) "Éclaircies" else "Partiellement nuageux", selon(Icone.ECLAIRCIES, Icone.NUIT_NUAGEUSE))
        3 -> Temps("Couvert", Icone.COUVERT)
        45 -> Temps("Brouillard", Icone.BROUILLARD)
        48 -> Temps("Brouillard givrant", Icone.BROUILLARD)
        51 -> Temps("Bruine faible", Icone.BRUINE)
        53 -> Temps("Bruine", Icone.BRUINE)
        55 -> Temps("Bruine dense", Icone.BRUINE)
        56, 57 -> Temps("Bruine verglaçante", Icone.VERGLAS)
        61 -> Temps("Pluie faible", Icone.PLUIE_FAIBLE)
        63 -> Temps("Pluie", Icone.PLUIE)
        65 -> Temps("Forte pluie", Icone.FORTE_PLUIE)
        66, 67 -> Temps("Pluie verglaçante", Icone.VERGLAS)
        71 -> Temps("Neige faible", Icone.NEIGE)
        73 -> Temps("Neige", Icone.NEIGE)
        75 -> Temps("Fortes chutes de neige", Icone.NEIGE)
        77 -> Temps("Neige en grains", Icone.NEIGE)
        80 -> Temps("Averses faibles", averses)
        81 -> Temps("Averses", averses)
        82 -> Temps("Violentes averses", averses)
        85, 86 -> Temps("Averses de neige", aversesNeige)
        95 -> Temps("Orage", Icone.ORAGE)
        96 -> Temps("Orage et grêle", Icone.GRELE)
        97 -> Temps("Fort orage", Icone.ORAGE)
        99 -> Temps("Orage et forte grêle", Icone.GRELE)
        else -> Temps("Temps indéterminé", Icone.INCONNU)
    }
}
