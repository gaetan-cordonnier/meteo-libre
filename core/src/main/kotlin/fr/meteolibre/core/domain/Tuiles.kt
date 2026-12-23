package fr.meteolibre.core.domain

/** Les tuiles de l'accueil que l'on peut réordonner, dans l'ordre d'origine. La première carte reste en tête. */
enum class Tuile { HEURES, QUINZAINE, PLUIE, EAU, SOLEIL, EPHEMERIDE, ISS, SAINTS }

/** L'ordre enregistré, complété des tuiles qu'il ne cite pas ; les noms inconnus sont ignorés. */
fun ordreTuiles(noms: List<String>): List<Tuile> =
    (noms.mapNotNull { nom -> Tuile.entries.firstOrNull { it.name == nom } } + Tuile.entries).distinct()

/** Met [tuile] au rang [rang], les autres se décalant, et rend les noms à enregistrer. */
fun placer(ordre: List<Tuile>, tuile: Tuile, rang: Int): List<String> {
    val noms = ordre.map { it.name }.toMutableList()
    if (noms.remove(tuile.name)) noms.add(rang.coerceIn(0, noms.size), tuile.name)
    return noms
}
