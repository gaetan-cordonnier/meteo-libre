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

/** Satellite EUMETSAT ; MapLibre remplace {bbox-epsg-3857} par l'emprise de chaque tuile. */
fun urlSatellite(emprise: String = "{bbox-epsg-3857}"): String =
    "https://view.eumetsat.int/geoserver/wms?service=WMS&version=1.3.0&request=GetMap" +
        "&layers=mtg_fd:rgb_geocolour&styles=&crs=EPSG:3857&bbox=$emprise&width=256&height=256&format=image/jpeg"

data class VilleCarte(val nom: String, val latitude: Double, val longitude: Double)

val GRANDES_VILLES = listOf(
    VilleCarte("Lille", 50.63, 3.06), VilleCarte("Paris", 48.86, 2.35), VilleCarte("Strasbourg", 48.57, 7.75),
    VilleCarte("Brest", 48.39, -4.49), VilleCarte("Nantes", 47.22, -1.55), VilleCarte("Clermont-Ferrand", 45.78, 3.09),
    VilleCarte("Lyon", 45.76, 4.84), VilleCarte("Bordeaux", 44.84, -0.58), VilleCarte("Toulouse", 43.60, 1.44),
    VilleCarte("Marseille", 43.30, 5.37), VilleCarte("Nice", 43.70, 7.27), VilleCarte("Ajaccio", 41.93, 8.74),
)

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

class SourceCartes(private val http: Http) {
    suspend fun radar(): Resultat<List<ImageRadar>> =
        http.lire("https://api.rainviewer.com/public/weather-maps.json", decoder = ::decoderRadar)

    suspend fun villes(villes: List<VilleCarte> = GRANDES_VILLES): Resultat<List<TempsVille>> {
        val latitudes = villes.joinToString(",") { it.latitude.toString() }
        val longitudes = villes.joinToString(",") { it.longitude.toString() }
        return http.lire(
            "https://api.open-meteo.com/v1/forecast?latitude=$latitudes&longitude=$longitudes" +
                "&current=temperature_2m,weather_code,is_day&timezone=auto",
        ) { decoderVilles(it, villes) }
    }
}
