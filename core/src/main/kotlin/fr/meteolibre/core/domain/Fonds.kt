package fr.meteolibre.core.domain

/** Nom de la photo (sans extension) qui illustre le temps du moment ; null sans information. */
fun fondMeteo(code: Int?, estJour: Boolean): String? = when (code) {
    null -> null
    95, 96, 99 -> "orage"
    in 71..77, 85, 86 -> "neige"
    in 51..67, in 80..82 -> if (estJour) "pluie" else "nuit_pluie"
    45, 48 -> "brouillard"
    else -> if (code == 3) { if (estJour) "couvert" else "nuit_couverte" } else if (estJour) "soleil" else "nuit"
}
