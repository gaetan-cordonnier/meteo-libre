package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Elements
import fr.meteolibre.core.domain.Resultat
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

private val json = Json { ignoreUnknownKeys = true }

/** Écarts demandés autour de l'instant présent, en secondes : dix au plus par requête. */
private val ECARTS = listOf(-1800L, -1200, -600, 0, 600, 1200, 1800, 2400, 3000, 3600)

@Serializable
data class PointIss(
    val latitude: Double,
    val longitude: Double,
    /** En kilomètres. */
    val altitude: Double,
    /** En km/h. */
    val velocity: Double,
    val visibility: String,
    val timestamp: Long,
) {
    val auSoleil: Boolean get() = visibility == "daylight"
}

/** [trace] : positions passées et à venir, dans l'ordre ; [actuel] en fait partie. */
data class PassageIss(val actuel: PointIss, val trace: List<PointIss>)

/** Distance au sol, sur une sphère. */
fun distanceAuSol(latitude: Double, longitude: Double, point: PointIss): Double {
    val a = latitude * PI / 180
    val b = point.latitude * PI / 180
    val ecart = (longitude - point.longitude) * PI / 180
    return 6371 * acos((sin(a) * sin(b) + cos(a) * cos(b) * cos(ecart)).coerceIn(-1.0, 1.0))
}

@Serializable
private data class Tle(val line1: String, val line2: String)

/** Éléments orbitaux tirés des deux lignes TLE rendues par wheretheiss.at. */
fun lireElements(corps: String): Elements {
    val (l1, l2) = json.decodeFromString<Tle>(corps)
    fun champ(ligne: String, debut: Int, fin: Int) = ligne.substring(debut, fin).trim()
    // Année sur deux chiffres puis jour de l'année, fraction comprise.
    val annee = champ(l1, 18, 20).toInt().let { if (it < 57) 2000 + it else 1900 + it }
    val jour = champ(l1, 20, 32).toDouble()
    val epoque = LocalDate.of(annee, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC)
        .plusMillis(((jour - 1) * 86_400_000).toLong())
    val degre = PI / 180
    return Elements(
        epoque,
        inclinaison = champ(l2, 8, 16).toDouble() * degre,
        noeud = champ(l2, 17, 25).toDouble() * degre,
        argument = (champ(l2, 34, 42).toDouble() + champ(l2, 43, 51).toDouble()) * degre,
        moyenMouvement = champ(l2, 52, 63).toDouble() * 2 * PI / 86400,
        freinage = champ(l1, 33, 43).toDouble(),
    )
}

class SourceIss(private val http: Http, private val horloge: Clock = Clock.systemUTC()) {
    private var elements: Pair<Instant, Elements>? = null

    /** Gardés six heures : ils ne changent que quelques fois par jour. */
    suspend fun elements(): Resultat<Elements> {
        val maintenant = horloge.instant()
        elements?.let { (releve, e) -> if (releve > maintenant.minusSeconds(6 * 3600)) return Resultat.Succes(e) }
        return http.lire("https://api.wheretheiss.at/v1/satellites/25544/tles", decoder = ::lireElements)
            .also { if (it is Resultat.Succes) elements = maintenant to it.valeur }
    }

    suspend fun passage(): Resultat<PassageIss> {
        val maintenant: Instant = horloge.instant()
        val instants = ECARTS.joinToString(",") { (maintenant.epochSecond + it).toString() }
        val url = "https://api.wheretheiss.at/v1/satellites/25544/positions?timestamps=$instants&units=kilometers"
        return http.lire(url) { corps ->
            val trace = json.decodeFromString<List<PointIss>>(corps).sortedBy { it.timestamp }
            require(trace.isNotEmpty()) { "aucune position" }
            PassageIss(trace.minBy { kotlin.math.abs(it.timestamp - maintenant.epochSecond) }, trace)
        }
    }
}
