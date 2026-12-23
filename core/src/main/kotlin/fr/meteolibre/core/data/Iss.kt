package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant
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

class SourceIss(private val http: Http, private val horloge: Clock = Clock.systemUTC()) {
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
