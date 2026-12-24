package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

private val json = Json { ignoreUnknownKeys = true }

/** RainViewer ne fournit pas de tuiles au-delà de ce zoom. */
const val ZOOM_MAXIMAL_RADAR = 7

@Serializable private data class Index(val host: String, val radar: Radar)

@Serializable private data class Radar(val past: List<Releve> = emptyList())

@Serializable private data class Releve(val time: Long, val path: String)

/** [tuiles] : modèle d'adresse avec {z}, {x} et {y}. */
data class ImageRadar(val instant: Instant, val tuiles: String)

internal fun decoderRadar(corps: String): List<ImageRadar> {
    val index = json.decodeFromString<Index>(corps)
    return index.radar.past.map { ImageRadar(Instant.ofEpochSecond(it.time), "${index.host}${it.path}/256/{z}/{x}/{y}/2/1_1.png") }
}

/** Satellite EUMETSAT : une liste de quelques Ko qui donne l'heure de la dernière image. */
private const val CAPACITES_SATELLITE =
    "https://view.eumetsat.int/geoserver/mtg_fd/rgb_geocolour/wms?service=WMS&version=1.3.0&request=GetCapabilities"

internal fun decoderSatellite(corps: String): Instant {
    val heure = Regex("""<Dimension name="time" default="([^"]+)"""").find(corps)
    return Instant.parse(requireNotNull(heure) { "heure de l'image absente" }.groupValues[1])
}

/**
 * Tuiles de l'image prise à [instant] ; MapLibre remplace {bbox-epsg-3857} par l'emprise de chaque tuile.
 * Sans heure, le serveur rend des tuiles gardées en cache à des moments différents, que le téléphone
 * conserverait ensuite une semaine.
 */
fun urlSatellite(instant: Instant, emprise: String = "{bbox-epsg-3857}"): String =
    "https://view.eumetsat.int/geoserver/wms?service=WMS&version=1.3.0&request=GetMap" +
        "&layers=mtg_fd:rgb_geocolour&styles=&crs=EPSG:3857&bbox=$emprise&width=256&height=256&format=image/jpeg" +
        "&time=$instant"

/**
 * [rang] 0 : toujours affichée ; 1 : là où la carte a de la place ;
 * 2 : de même, mais seulement de près.
 */
data class VilleCarte(val nom: String, val latitude: Double, val longitude: Double, val rang: Int = 0)

private val REPERES = listOf(
    VilleCarte("Lille", 50.63, 3.06), VilleCarte("Paris", 48.86, 2.35), VilleCarte("Strasbourg", 48.57, 7.75),
    VilleCarte("Brest", 48.39, -4.49), VilleCarte("Nantes", 47.22, -1.55), VilleCarte("Clermont", 45.78, 3.09),
    VilleCarte("Lyon", 45.76, 4.84), VilleCarte("Bordeaux", 44.84, -0.58), VilleCarte("Toulouse", 43.60, 1.44),
    VilleCarte("Marseille", 43.30, 5.37), VilleCarte("Nice", 43.70, 7.27), VilleCarte("Ajaccio", 41.93, 8.74),
    VilleCarte("Amiens", 49.90, 2.28, rang = 1),
    VilleCarte("Rouen", 49.44, 1.09, rang = 1),
    VilleCarte("Caen", 49.18, -0.37, rang = 1),
    VilleCarte("Cherbourg", 49.63, -1.64, rang = 1),
    VilleCarte("Reims", 49.25, 4.06, rang = 1),
    VilleCarte("Metz", 49.10, 6.20, rang = 1),
    VilleCarte("Troyes", 48.29, 4.08, rang = 1),
    VilleCarte("Rennes", 48.12, -1.69, rang = 1),
    VilleCarte("Quimper", 48.00, -4.10, rang = 1),
    VilleCarte("Le Mans", 47.98, 0.20, rang = 1),
    VilleCarte("Orléans", 47.87, 1.91, rang = 1),
    VilleCarte("Tours", 47.39, 0.69, rang = 1),
    VilleCarte("Dijon", 47.33, 5.03, rang = 1),
    VilleCarte("Besançon", 47.26, 6.01, rang = 1),
    VilleCarte("Nevers", 46.99, 3.16, rang = 1),
    VilleCarte("Poitiers", 46.58, 0.37, rang = 1),
    VilleCarte("La Rochelle", 46.16, -1.18, rang = 1),
    VilleCarte("Limoges", 45.86, 1.23, rang = 1),
    VilleCarte("Annecy", 45.90, 6.13, rang = 1),
    VilleCarte("Grenoble", 45.18, 5.72, rang = 1),
    VilleCarte("Aurillac", 44.93, 2.44, rang = 1),
    VilleCarte("Valence", 44.92, 4.92, rang = 1),
    VilleCarte("Gap", 44.58, 6.06, rang = 1),
    VilleCarte("Agen", 44.20, 0.63, rang = 1),
    VilleCarte("Rodez", 44.36, 2.57, rang = 1),
    VilleCarte("Bayonne", 43.48, -1.46, rang = 1),
    VilleCarte("Pau", 43.32, -0.34, rang = 1),
    VilleCarte("Montpellier", 43.61, 3.87, rang = 1),
    VilleCarte("Perpignan", 42.70, 2.90, rang = 1),
    VilleCarte("Avignon", 43.94, 4.83, rang = 1),
    VilleCarte("Toulon", 43.14, 5.93, rang = 1),
    VilleCarte("Bastia", 42.69, 9.42, rang = 1),
)

/** Toutes les villes de la carte des prévisions. */
val GRANDES_VILLES: List<VilleCarte> by lazy { REPERES + VILLES_MOYENNES }

data class TempsVille(val ville: VilleCarte, val temperature: Double?, val codeMeteo: Int?, val estJour: Boolean)

@Serializable private data class PointMeteo(val current: Actuel)

@Serializable private data class Actuel(
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("weather_code") val code: Int? = null,
    @SerialName("is_day") val jour: Int? = null,
)

/** La réponse groupée est une liste, dans l'ordre des coordonnées demandées. */
internal fun decoderVilles(corps: String, villes: List<VilleCarte>): List<TempsVille> {
    val points = json.decodeFromString<List<PointMeteo>>(corps)
    require(points.size == villes.size)
    return villes.zip(points) { ville, p -> TempsVille(ville, p.current.temperature, p.current.code, p.current.jour != 0) }
}

class SourceCartes(private val http: Http, private val maintenant: () -> Instant = Instant::now) {
    /** Chaque ville compte dans le quota d'Open-Meteo : on ne les redemande pas à chaque ouverture. */
    private var dernier: Triple<Instant, List<VilleCarte>, Resultat.Succes<List<TempsVille>>>? = null

    suspend fun radar(): Resultat<List<ImageRadar>> =
        http.lire("https://api.rainviewer.com/public/weather-maps.json", decoder = ::decoderRadar)

    /** Heure de la dernière image satellite publiée. */
    suspend fun satellite(): Resultat<Instant> = http.lire(CAPACITES_SATELLITE, decoder = ::decoderSatellite)

    suspend fun villes(villes: List<VilleCarte> = GRANDES_VILLES): Resultat<List<TempsVille>> {
        val instant = maintenant()
        dernier?.let { (releve, demandees, resultat) ->
            if (demandees == villes && instant < releve.plusSeconds(15 * 60)) return resultat
        }
        val latitudes = villes.joinToString(",") { it.latitude.toString() }
        val longitudes = villes.joinToString(",") { it.longitude.toString() }
        return http.lire(
            "https://api.open-meteo.com/v1/forecast?latitude=$latitudes&longitude=$longitudes" +
                "&current=temperature_2m,weather_code,is_day&timezone=auto",
        ) { decoderVilles(it, villes) }.also { if (it is Resultat.Succes) dernier = Triple(instant, villes, it) }
    }
}
