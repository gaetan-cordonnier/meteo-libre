/*
 * Géométrie de Horizon Card (https://github.com/rejuvenate/lovelace-horizon-card, commit faed495),
 * MIT License, Copyright (c) 2021 AitorDB, Copyright (c) 2023 rejuvenate/lovelace-horizon-card.
 */
package fr.meteolibre.core.domain

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sign

const val LARGEUR_GRAPHE = 550.0
const val RAYON_LUNE = 14.0
const val RAYON_SOLEIL = 17.0
private const val HORIZON = 84.0

private data class Point(val x: Double, val y: Double)

/** Courbe M5,146 C103.334,146 176.666,20 275,20 S446.666,146 545,146, échantillonnée. */
private val courbe: List<Point> by lazy {
    val segments = listOf(
        listOf(Point(5.0, 146.0), Point(103.334, 146.0), Point(176.666, 20.0), Point(275.0, 20.0)),
        listOf(Point(275.0, 20.0), Point(373.334, 20.0), Point(446.666, 146.0), Point(545.0, 146.0)),
    )
    segments.flatMap { p ->
        (0..400).map { k ->
            val t = k / 400.0
            val u = 1 - t
            fun bezier(c: (Point) -> Double) =
                u * u * u * c(p[0]) + 3 * u * u * t * c(p[1]) + 3 * u * t * t * c(p[2]) + t * t * t * c(p[3])
            Point(bezier { it.x }, bezier { it.y })
        }
    }
}

/** Point de la courbe (aplatie par [echelle]) situé à [heures] du midi solaire, en longueur d'arc. */
private fun point(heures: Double, echelle: Double): Point {
    val points = courbe.map { Point(it.x, it.y * echelle) }
    val longueurs = points.zipWithNext().runningFold(0.0) { total, (a, b) -> total + hypot(b.x - a.x, b.y - a.y) }
    val cible = longueurs.last() * (0.5 + heures / 24)
    val i = longueurs.indexOfFirst { it >= cible }
    return if (i >= 0) points[i] else points.last()
}

/**
 * Coordonnées dans une zone de [LARGEUR_GRAPHE] de large, entre [haut] et [bas].
 * La courbe, l'horizon et le soleil sont à dessiner décalés de [decalage] en ordonnée.
 */
data class GeometrieSoleil(
    val echelle: Double,
    val horizon: Double,
    val decalage: Double,
    val xLever: Double,
    val xCoucher: Double,
    val soleilX: Double,
    val soleilY: Double,
    val luneX: Double,
    val luneY: Double,
) {
    val haut: Double get() = minOf(20 * echelle + decalage - RAYON_SOLEIL, luneY - RAYON_LUNE) - 2
    val bas: Double get() = maxOf(146 * echelle + decalage, luneY + RAYON_LUNE) + 2
}

/** Heures locales en nombre décimal ; angles de la lune en degrés. */
fun geometrieSoleil(
    lever: Double,
    coucher: Double,
    midi: Double,
    maintenant: Double,
    azimutLune: Double,
    elevationLune: Double,
): GeometrieSoleil {
    val horizonDansLaCourbe = point(lever - midi, 1.0).y - 20
    val echelle = 63 / (abs(horizonDansLaCourbe - 63) + 63)
    val leve = point(lever - midi, echelle)
    val soleil = point(maintenant - midi, echelle)
    val hauteur = ln(abs(elevationLune) / 2 + 1) / ln(46.0)
    return GeometrieSoleil(
        echelle = echelle,
        horizon = leve.y,
        decalage = HORIZON - leve.y,
        xLever = leve.x,
        xCoucher = point(coucher - midi, echelle).x,
        soleilX = soleil.x,
        soleilY = soleil.y,
        luneX = 5 + RAYON_LUNE + (LARGEUR_GRAPHE - 2 * (RAYON_LUNE + 5)) * azimutLune / 360,
        luneY = HORIZON - (HORIZON - RAYON_LUNE) * hauteur * (if (elevationLune == 0.0) 0.0 else sign(elevationLune)) * echelle,
    )
}
