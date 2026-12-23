package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val json = Json { ignoreUnknownKeys = true }

@Serializable private data class MarineJson(val current: ActuelMer, val daily: JoursMer)

@Serializable private data class ActuelMer(
    @SerialName("wave_height") val hauteur: Double? = null,
    @SerialName("wave_direction") val direction: Double? = null,
    @SerialName("wave_period") val periode: Double? = null,
    @SerialName("sea_surface_temperature") val eau: Double? = null,
)

@Serializable private data class JoursMer(
    val time: List<String>,
    @SerialName("wave_height_max") val hauteur: List<Double?>,
    @SerialName("wave_period_max") val periode: List<Double?>,
)

data class JourMer(val date: LocalDate, val hauteurMaxi: Double, val periode: Double?)

data class Mer(
    val hauteur: Double?,
    val direction: Double?,
    val periode: Double?,
    val temperatureEau: Double?,
    val jours: List<JourMer>,
)

/** Null à l'intérieur des terres : le modèle n'y a aucune valeur. */
internal fun decoderMer(corps: String): Mer? {
    val r = json.decodeFromString<MarineJson>(corps)
    val jours = r.daily.time.indices.mapNotNull { i ->
        r.daily.hauteur.getOrNull(i)?.let { JourMer(LocalDate.parse(r.daily.time[i]), it, r.daily.periode.getOrNull(i)) }
    }
    val c = r.current
    return if (c.hauteur == null && jours.isEmpty()) null else Mer(c.hauteur, c.direction, c.periode, c.eau, jours)
}

class SourceMer(private val http: Http) {
    /** [Resultat.Succes] avec une liste vide : point terrestre. */
    suspend fun mer(latitude: Double, longitude: Double): Resultat<List<Mer>> = http.lire(
        "https://marine-api.open-meteo.com/v1/marine?latitude=$latitude&longitude=$longitude" +
            "&current=wave_height,wave_direction,wave_period,sea_surface_temperature" +
            "&daily=wave_height_max,wave_period_max&timezone=auto&forecast_days=5",
    ) { listOfNotNull(decoderMer(it)) }
}
