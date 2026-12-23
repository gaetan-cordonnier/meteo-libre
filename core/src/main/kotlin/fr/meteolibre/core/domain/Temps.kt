package fr.meteolibre.core.domain

enum class Icone { SOLEIL, NUIT, ECLAIRCIES, NUIT_NUAGEUSE, COUVERT, BROUILLARD, PLUIE, AVERSES, ORAGE, NEIGE, INCONNU }

data class Temps(val libelle: String, val icone: Icone)

/** Codes WMO documentés sur https://open-meteo.com/en/docs (relevés le 23/12/2026). */
fun temps(code: Int?, estJour: Boolean = true): Temps {
    val clair = if (estJour) Icone.SOLEIL else Icone.NUIT
    val voile = if (estJour) Icone.ECLAIRCIES else Icone.NUIT_NUAGEUSE
    return when (code) {
        0 -> Temps(if (estJour) "Ensoleillé" else "Ciel dégagé", clair)
        1 -> Temps("Peu nuageux", clair)
        2 -> Temps(if (estJour) "Éclaircies" else "Partiellement nuageux", voile)
        3 -> Temps("Couvert", Icone.COUVERT)
        45 -> Temps("Brouillard", Icone.BROUILLARD)
        48 -> Temps("Brouillard givrant", Icone.BROUILLARD)
        51 -> Temps("Bruine faible", Icone.PLUIE)
        53 -> Temps("Bruine", Icone.PLUIE)
        55 -> Temps("Bruine dense", Icone.PLUIE)
        56, 57 -> Temps("Bruine verglaçante", Icone.PLUIE)
        61 -> Temps("Pluie faible", Icone.PLUIE)
        63 -> Temps("Pluie", Icone.PLUIE)
        65 -> Temps("Forte pluie", Icone.PLUIE)
        66, 67 -> Temps("Pluie verglaçante", Icone.PLUIE)
        71 -> Temps("Neige faible", Icone.NEIGE)
        73 -> Temps("Neige", Icone.NEIGE)
        75 -> Temps("Fortes chutes de neige", Icone.NEIGE)
        77 -> Temps("Neige en grains", Icone.NEIGE)
        80 -> Temps("Averses faibles", Icone.AVERSES)
        81 -> Temps("Averses", Icone.AVERSES)
        82 -> Temps("Violentes averses", Icone.AVERSES)
        85, 86 -> Temps("Averses de neige", Icone.NEIGE)
        95 -> Temps("Orage", Icone.ORAGE)
        96 -> Temps("Orage et grêle", Icone.ORAGE)
        97 -> Temps("Fort orage", Icone.ORAGE)
        99 -> Temps("Orage et forte grêle", Icone.ORAGE)
        else -> Temps("Temps indéterminé", Icone.INCONNU)
    }
}
