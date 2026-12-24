package fr.meteolibre.core.domain

/** Nom de la photo (sans extension) qui illustre le temps du moment ; null sans information. */
fun fondMeteo(code: Int?, estJour: Boolean, voile: Boolean = false): String? {
    fun selon(jour: String, nuit: String) = if (estJour) jour else nuit
    if (voile && code != null && code in 0..2) return selon("ciel_voile", "nuit_nuageuse")
    return when (code) {
        null -> null
        95, 96, 97, 99 -> selon("orage", "nuit_orage")
        in 71..77, 85, 86 -> selon("neige", "nuit_neige")
        in 51..67, in 80..82 -> selon("pluie", "nuit_pluie")
        45, 48 -> selon("brouillard", "nuit_brouillard")
        3 -> selon("couvert", "nuit_couverte")
        2 -> selon("eclaircies", "nuit_nuageuse")
        1 -> selon("peu_nuageux", "nuit")
        else -> selon("soleil", "nuit")
    }
}
