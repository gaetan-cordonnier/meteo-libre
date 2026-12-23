package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.math.cos
import kotlin.math.hypot

private const val URL_MAREES = "https://coefmaree.fr/api/v1"
private const val DISTANCE_MAXIMALE_KM = 30.0
private val json = Json { ignoreUnknownKeys = true }

@Serializable data class PortMaree(val slug: String, val nom: String, val lat: Double, val lon: Double)

@Serializable private data class Lieux(val lieux: List<PortMaree>)

@Serializable private data class Predictions(val extremes: List<Extreme>)

@Serializable private data class Extreme(
    val datetime: String,
    val type: String,
    @SerialName("height_m") val hauteur: Double,
    val coefficient: Int? = null,
)

/** [hauteur] est absente des horaires issus du modèle mondial. */
data class Etale(val instant: Instant, val pleineMer: Boolean, val hauteur: Double?, val coefficient: Int?)

sealed interface Marees {
    /** Prédictions du port couvert le plus proche, à [distanceKm]. */
    data class DunPort(val port: PortMaree, val distanceKm: Double, val etales: List<Etale>) : Marees

    /** Horaires approximatifs du modèle mondial d'Open-Meteo. */
    data class Approximatives(val etales: List<Etale>) : Marees

    /** La mer bouge trop peu pour donner des heures. */
    data object TropFaibles : Marees

    /** Pas de mer à cet endroit. */
    data object SansMer : Marees
}

private const val URL_MODELE = "https://marine-api.open-meteo.com/v1/marine"
private const val MARNAGE_MINIMAL = 0.6
private const val REVERS = 0.2

@Serializable private data class NiveauxMer(@SerialName("minutely_15") val serie: Serie)

@Serializable private data class Serie(
    val time: List<Long>,
    @SerialName("sea_level_height_msl") val niveaux: List<Double?>,
)

/** Retient un sommet ou un creux quand le niveau est reparti d'au moins [REVERS] mètres. */
internal fun etalesDuNiveau(points: List<Pair<Instant, Double>>): List<Etale> {
    val etales = mutableListOf<Etale>()
    var haut = 0
    var bas = 0
    var montante: Boolean? = null
    fun retenir(i: Int, pleineMer: Boolean) {
        // Le premier point n'est qu'un bord de série, pas une étale.
        if (i > 0) etales += Etale(points[i].first, pleineMer, null, null)
    }
    points.forEachIndexed { i, (_, niveau) ->
        if (niveau > points[haut].second) haut = i
        if (niveau < points[bas].second) bas = i
        if (montante != false && points[haut].second - niveau >= REVERS) {
            retenir(haut, true)
            montante = false
            bas = i
        } else if (montante != true && niveau - points[bas].second >= REVERS) {
            retenir(bas, false)
            montante = true
            haut = i
        }
    }
    return etales
}

internal fun decoderModele(corps: String, depuis: Instant): Marees {
    val serie = json.decodeFromString<NiveauxMer>(corps).serie
    val points = serie.time.zip(serie.niveaux).mapNotNull { (t, n) -> n?.let { Instant.ofEpochSecond(t) to it } }
    if (points.isEmpty()) return Marees.SansMer
    if (points.maxOf { it.second } - points.minOf { it.second } < MARNAGE_MINIMAL) return Marees.TropFaibles
    return Marees.Approximatives(etalesDuNiveau(points).filter { it.instant >= depuis })
}

private fun distanceKm(latitude: Double, longitude: Double, lat: Double, lon: Double): Double =
    111.2 * hypot(lat - latitude, (lon - longitude) * cos(Math.toRadians(latitude)))

internal fun decoderPorts(corps: String): List<PortMaree> =
    // L'identifiant est repris dans une adresse : seuls les caractères attendus sont acceptés.
    json.decodeFromString<Lieux>(corps).lieux.filter { p -> p.slug.all { it in 'a'..'z' || it in '0'..'9' || it == '-' } }

internal fun decoderEtales(corps: String): List<Etale> = json.decodeFromString<Predictions>(corps).extremes.map {
    require(it.type == "high" || it.type == "low") { "type ${it.type}" }
    Etale(OffsetDateTime.parse(it.datetime).toInstant(), it.type == "high", it.hauteur, it.coefficient)
}

/** Ports absents de coefmaree : seul un lien vers les horaires officiels est proposé. Positions d'api-maree.fr. */
enum class PortNord(val nom: String, val latitude: Double, val longitude: Double, val adresse: String) {
    BOULOGNE("Boulogne-sur-Mer", 50.735, 1.581, "https://maree.shom.fr/harbor/BOULOGNE-SUR-MER"),
    CALAIS("Calais", 50.976, 1.867, "https://maree.shom.fr/harbor/CALAIS"),
    DUNKERQUE("Dunkerque", 51.145, 2.308, "https://maree.shom.fr/harbor/DUNKERQUE"),
}

fun portNordProche(latitude: Double, longitude: Double): PortNord? =
    PortNord.entries.minBy { distanceKm(latitude, longitude, it.latitude, it.longitude) }
        .takeIf { distanceKm(latitude, longitude, it.latitude, it.longitude) <= DISTANCE_MAXIMALE_KM }

class SourceMarees(
    private val http: Http,
    private val fichierPorts: File,
    private val horloge: Clock = Clock.systemUTC(),
) {
    private suspend fun ports(): Resultat<List<PortMaree>> = withContext(Dispatchers.IO) {
        try {
            if (fichierPorts.exists()) return@withContext Resultat.Succes(decoderPorts(fichierPorts.readText()))
        } catch (e: IOException) {
            fichierPorts.delete()
        } catch (e: IllegalArgumentException) {
            fichierPorts.delete()
        }
        http.lire("$URL_MAREES/lieux.json") { corps ->
            decoderPorts(corps).also {
                try {
                    fichierPorts.writeText(corps)
                } catch (e: IOException) {
                    // La liste sera retéléchargée.
                }
            }
        }
    }

    suspend fun marees(lieu: Lieu): Resultat<Marees> {
        // Sans la liste des ports (service injoignable), le modèle reste disponible hors de France.
        val ports = (ports() as? Resultat.Succes)?.valeur.orEmpty()
        val proche = ports.map { it to distanceKm(lieu.latitude, lieu.longitude, it.lat, it.lon) }
            .minByOrNull { it.second }
        if (proche != null && proche.second <= DISTANCE_MAXIMALE_KM) {
            val (port, distance) = proche
            return http.lire("$URL_MAREES/tides.php?lieu=${port.slug}&jours=4&tz=Europe/Paris") {
                Marees.DunPort(port, distance, decoderEtales(it))
            }
        }
        val aujourdhui = horloge.instant().atZone(lieu.fuseau).toLocalDate().atStartOfDay(lieu.fuseau).toInstant()
        // La veille est demandée pour ne pas perdre une étale en tout début de journée.
        val url = "$URL_MODELE?latitude=${lieu.latitude}&longitude=${lieu.longitude}" +
            "&minutely_15=sea_level_height_msl&timeformat=unixtime&past_days=1&forecast_days=4"
        return http.lire(url) { decoderModele(it, aujourdhui) }
    }
}
