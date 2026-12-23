package fr.meteolibre.core.domain

/** Les tuiles de l'accueil que l'on peut réordonner, dans l'ordre d'origine. La première carte reste en tête. */
enum class Tuile { HEURES, QUINZAINE, PLUIE, EAU, SOLEIL, EPHEMERIDE, ISS, SAINTS }

/** L'ordre enregistré, complété des tuiles qu'il ne cite pas ; les noms inconnus sont ignorés. */
fun ordreTuiles(noms: List<String>): List<Tuile> =
    (noms.mapNotNull { nom -> Tuile.entries.firstOrNull { it.name == nom } } + Tuile.entries).distinct()

/** Échange [tuile] avec sa voisine, avant (-1) ou après (1), et rend les noms à enregistrer. */
fun deplacer(ordre: List<Tuile>, tuile: Tuile, pas: Int): List<String> {
    val noms = ordre.map { it.name }.toMutableList()
    val i = ordre.indexOf(tuile)
    val j = i + pas
    if (i >= 0 && j in noms.indices) noms[i] = noms[j].also { noms[j] = noms[i] }
    return noms
}
