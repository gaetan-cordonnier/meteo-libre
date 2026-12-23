package fr.meteolibre.core.domain

import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val DEGRE = PI / 180
private const val MU = 398600.4418
private const val RAYON_TERRE = 6378.137
private const val RAYON_MOYEN = 6371.0
private const val J2 = 1.08262668e-3
private const val PAS = 20L

/** Éléments orbitaux d'un satellite en orbite presque circulaire. Angles en radians. */
data class Elements(
    val epoque: Instant,
    val inclinaison: Double,
    val noeud: Double,
    /** Argument du périgée plus anomalie moyenne. */
    val argument: Double,
    /** En radians par seconde. */
    val moyenMouvement: Double,
    /** Terme de freinage d'un TLE, en tours par jour au carré. */
    val freinage: Double,
)

/** Passage au plus près d'un lieu ; [distance] est mesurée au sol, en kilomètres. */
data class Survol(val instant: Instant, val distance: Double)

private class Vecteur(val x: Double, val y: Double, val z: Double) {
    fun scalaire(o: Vecteur) = x * o.x + y * o.y + z * o.z
}

/** Jours écoulés depuis le 1er janvier 2000 à midi. */
private fun jours2000(t: Instant) = (t.epochSecond - 946728000L) / 86400.0

private fun tempsSideral(t: Instant) = (280.46061837 + 360.98564736629 * jours2000(t)) * DEGRE

/** Direction unitaire et rayon de l'orbite : dérive due à l'aplatissement de la Terre (J2) seulement. */
private fun Elements.direction(t: Instant): Pair<Vecteur, Double> {
    val dt = (t.epochSecond - epoque.epochSecond).toDouble()
    val a = (MU / (moyenMouvement * moyenMouvement)).pow(1.0 / 3)
    val k = 1.5 * J2 * (RAYON_TERRE / a).pow(2) * moyenMouvement
    val omega = noeud - k * cos(inclinaison) * dt
    val jours = dt / 86400
    val u = argument + (moyenMouvement + k * (2 - 2.5 * sin(inclinaison).pow(2))) * dt + 2 * PI * freinage * jours * jours
    return Vecteur(
        cos(u) * cos(omega) - sin(u) * cos(inclinaison) * sin(omega),
        cos(u) * sin(omega) + sin(u) * cos(inclinaison) * cos(omega),
        sin(u) * sin(inclinaison),
    ) to a
}

/** Latitude et longitude, en degrés, du point survolé. */
fun Elements.auSol(t: Instant): Pair<Double, Double> {
    val (d, _) = direction(t)
    // Latitude géodésique, celle des cartes.
    val latitude = atan(tan(asin(d.z)) / (1 - 1 / 298.257).pow(2)) / DEGRE
    val longitude = ((atan2(d.y, d.x) - tempsSideral(t)) / DEGRE).mod(360.0)
    return latitude to if (longitude > 180) longitude - 360 else longitude
}

private fun zenith(latitude: Double, longitude: Double, t: Instant): Vecteur {
    val l = latitude * DEGRE
    val angle = tempsSideral(t) + longitude * DEGRE
    return Vecteur(cos(l) * cos(angle), cos(l) * sin(angle), sin(l))
}

private fun soleil(t: Instant): Vecteur {
    val n = jours2000(t)
    val g = (357.528 + 0.9856003 * n) * DEGRE
    val l = (280.460 + 0.9856474 * n + 1.915 * sin(g) + 0.020 * sin(2 * g)) * DEGRE
    val e = 23.439 * DEGRE
    return Vecteur(cos(l), cos(e) * sin(l), sin(e) * sin(l))
}

private fun distance(elements: Elements, latitude: Double, longitude: Double, t: Instant): Double {
    val (latitudeSol, longitudeSol) = elements.auSol(t)
    val a = latitude * DEGRE
    val b = latitudeSol * DEGRE
    val c = sin(a) * sin(b) + cos(a) * cos(b) * cos((longitude - longitudeSol) * DEGRE)
    return RAYON_MOYEN * acos(c.coerceIn(-1.0, 1.0))
}

/** Ciel noir pour l'observateur (soleil à plus de 6° sous l'horizon) et station encore au soleil. */
fun visibleALOeil(elements: Elements, latitude: Double, longitude: Double, t: Instant): Boolean {
    val s = soleil(t)
    if (zenith(latitude, longitude, t).scalaire(s) > sin(-6 * DEGRE)) return false
    val (d, a) = elements.direction(t)
    val cosinus = d.scalaire(s)
    return cosinus > 0 || a * sqrt(1 - cosinus * cosinus) > RAYON_TERRE
}

/**
 * Premier passage à moins de [rayon] km du lieu dans les [duree] suivant [debut], à l'instant le plus proche.
 * Avec [visible], seuls comptent les instants où la station se voit à l'œil nu.
 */
fun prochainPassage(
    elements: Elements,
    latitude: Double,
    longitude: Double,
    debut: Instant,
    rayon: Double = 500.0,
    duree: Duration = Duration.ofDays(10),
    visible: Boolean = false,
): Survol? {
    var meilleur: Survol? = null
    var t = debut
    val fin = debut.plus(duree)
    while (t < fin) {
        val d = distance(elements, latitude, longitude, t)
        if (d <= rayon && (!visible || visibleALOeil(elements, latitude, longitude, t))) {
            if (meilleur == null || d < meilleur.distance) meilleur = Survol(t, d)
        } else if (meilleur != null) {
            break
        }
        t = t.plusSeconds(PAS)
    }
    return meilleur
}
