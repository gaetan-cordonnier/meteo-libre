package fr.meteolibre.core.domain

/** Nom de la photo (sans extension) qui illustre le temps du moment ; null sans information. */
fun fondMeteo(code: Int?, estJour: Boolean): String? = when (code) {
    null -> null
    95, 96, 99 -> "orage"
    in 71..77, 85, 86 -> "neige"
    in 51..67, in 80..82 -> "pluie"
    45, 48 -> "brouillard"
    else -> if (!estJour) "nuit" else if (code == 3) "couvert" else "soleil"
}
