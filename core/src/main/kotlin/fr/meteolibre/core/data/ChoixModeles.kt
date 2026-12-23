package fr.meteolibre.core.data

/** Modèles d'Open-Meteo. Réglages issus de docs/reference/modeles.md. */
enum class Modele(val id: String) {
    MF("meteofrance_seamless"),
    AUTO("best_match"),
    ECMWF("ecmwf_ifs025"),
    ICON("icon_seamless"),
    UKMO("ukmo_seamless"),
    GFS("gfs_seamless"),
}

/** [frequences] : % de jours de pluie observés selon le nombre de modèles qui l'annoncent (de 0 à tous). */
data class Choix(
    val temperature: List<Modele>,
    val vent: List<Modele>,
    val pluie: List<Modele>,
    val seuilPluie: Double,
    val frequences: List<Int>?,
) {
    fun risquePluie(annoncent: Int, total: Int): Int? {
        if (total == 0) return null
        val table = frequences ?: return null
        return table[Math.round(annoncent.toDouble() / total * table.lastIndex).toInt()]
    }
}

/** [echeance] : nombre de jours après aujourd'hui. Seule la métropole a été mesurée. */
fun choisirModeles(echeance: Int, metropole: Boolean): Choix {
    if (!metropole) {
        val auto = listOf(Modele.AUTO)
        return Choix(auto, auto, auto, 1.0, null)
    }
    val mf = Modele.MF; val auto = Modele.AUTO; val ecmwf = Modele.ECMWF
    val icon = Modele.ICON; val ukmo = Modele.UKMO; val gfs = Modele.GFS
    return when {
            echeance <= 1 -> Choix(listOf(mf, auto, ecmwf, icon), listOf(icon, gfs), listOf(auto, ecmwf, ukmo, gfs), 1.5, listOf(1, 11, 26, 46, 55, 70, 95))
            echeance == 2 -> Choix(listOf(mf, auto, ecmwf, icon, gfs), listOf(ecmwf, gfs), listOf(mf, auto, ecmwf, gfs), 1.5, listOf(2, 19, 27, 44, 52, 89))
            echeance <= 4 -> Choix(listOf(mf, ecmwf, icon, gfs), listOf(ecmwf, icon, gfs), listOf(auto, ecmwf, icon, gfs), 1.5, listOf(2, 19, 34, 41, 54, 87))
            echeance <= 6 -> Choix(listOf(ecmwf, icon, gfs), listOf(ecmwf, ukmo, gfs), listOf(ecmwf, icon, gfs), 1.0, listOf(5, 24, 31, 55, 78))
            else -> Choix(listOf(ecmwf, gfs), listOf(ecmwf, gfs), listOf(auto, ecmwf, gfs), 0.5, listOf(10, 26, 39, 63))
    }
}
