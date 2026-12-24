package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Heure
import fr.meteolibre.core.domain.Jour
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PasPluie
import fr.meteolibre.core.domain.PluieHeure
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.SourcePrevisions
import fr.meteolibre.core.domain.cielVoile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private const val HEURES = "temperature_2m,apparent_temperature,precipitation,precipitation_probability," +
    "weather_code,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,is_day," +
    "cloud_cover_low,cloud_cover_mid,cloud_cover_high"
private const val JOURS = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum," +
    "wind_speed_10m_max,wind_gusts_10m_max,uv_index_max,sunrise,sunset"

/** Métropole : la seule zone où les combinaisons de modèles ont été mesurées. */
val Lieu.enMetropole: Boolean get() = pays == "FR" && departement?.startsWith("97") != true

class OpenMeteo(private val http: Http, private val horloge: Clock = Clock.systemUTC()) : SourcePrevisions {

    override suspend fun previsions(lieu: Lieu): Resultat<Previsions> =
        http.lire(url(lieu)) { decoder(it, lieu, horloge.instant()) }

    /** Réponse brute, rendue seulement si elle se décode. */
    internal suspend fun telecharger(lieu: Lieu, releve: Instant): Resultat<Pair<String, Previsions>> =
        http.lire(url(lieu)) { it to decoder(it, lieu, releve) }

    internal fun url(lieu: Lieu): String {
        val modeles = if (lieu.enMetropole) Modele.entries else listOf(Modele.AUTO)
        return "https://api.open-meteo.com/v1/forecast?latitude=${lieu.latitude}&longitude=${lieu.longitude}" +
            "&hourly=$HEURES&daily=$JOURS&minutely_15=precipitation&forecast_minutely_15=96" +
            "&forecast_days=16&timezone=auto&timeformat=unixtime&wind_speed_unit=kmh" +
            "&models=${modeles.joinToString(",") { it.id }}"
    }
}

/** Série temporelle de la réponse ; les noms sont suffixés par le modèle quand il y en a plusieurs. */
private class Bloc(private val objet: JsonObject, private val plusieurs: Boolean) {
    val temps: List<Long> = requireNotNull(objet["time"]).jsonArray.map { requireNotNull(it.jsonPrimitive.longOrNull) }

    private fun serie(nom: String, modele: Modele): JsonArray? {
        val cle = if (plusieurs) "${nom}_${modele.id}" else nom
        return (objet[cle] as? JsonArray)?.also { require(it.size == temps.size) }
    }

    fun valeur(nom: String, i: Int, modele: Modele = Modele.AUTO): Double? =
        (serie(nom, modele)?.get(i) as? JsonPrimitive)?.doubleOrNull

    fun valeurs(nom: String, i: Int, modeles: List<Modele>): List<Double> = modeles.mapNotNull { valeur(nom, i, it) }

    /** Le choix automatique, sinon le premier des [modeles] qui répond : en fin de période, certains s'arrêtent. */
    fun disponible(nom: String, i: Int, modeles: List<Modele>): Double? =
        valeur(nom, i) ?: valeurs(nom, i, modeles).firstOrNull()

    /** Moyenne des modèles disponibles ; à défaut, le choix automatique d'Open-Meteo. */
    fun moyenne(nom: String, i: Int, modeles: List<Modele>): Double? =
        valeurs(nom, i, modeles).takeIf { it.isNotEmpty() }?.average() ?: valeur(nom, i)
}

internal fun decoder(corps: String, lieu: Lieu, releve: Instant): Previsions {
    val racine = Json.parseToJsonElement(corps).jsonObject
    val metropole = lieu.enMetropole
    fun bloc(nom: String) = Bloc(requireNotNull(racine[nom] as? JsonObject) { "$nom absent" }, metropole)

    val fuseau = racine["timezone"]?.let { runCatching { ZoneId.of(it.jsonPrimitive.content) }.getOrNull() } ?: lieu.fuseau
    // Les jours sont datés avec le décalage unique de la réponse, même après un changement d'heure.
    val decalage = ZoneOffset.ofTotalSeconds(requireNotNull(racine["utc_offset_seconds"]).jsonPrimitive.content.toInt())
    val aujourdhui = releve.atZone(fuseau).toLocalDate()
    fun echeance(date: LocalDate) = ChronoUnit.DAYS.between(aujourdhui, date).toInt()

    val h = bloc("hourly")
    val heures = h.temps.mapIndexed { i, t ->
        val instant = Instant.ofEpochSecond(t)
        val choix = choisirModeles(echeance(instant.atZone(fuseau).toLocalDate()), metropole)
        Heure(
            instant = instant,
            temperature = h.moyenne("temperature_2m", i, choix.temperature),
            ressenti = h.valeur("apparent_temperature", i),
            pluie = h.moyenne("precipitation", i, choix.pluie),
            risquePluie = h.valeur("precipitation_probability", i)?.roundToInt(),
            codeMeteo = h.valeur("weather_code", i)?.roundToInt(),
            vent = h.moyenne("wind_speed_10m", i, choix.vent),
            rafales = h.valeur("wind_gusts_10m", i),
            directionVent = h.valeur("wind_direction_10m", i)?.roundToInt(),
            uv = h.valeur("uv_index", i),
            estJour = h.valeur("is_day", i)?.let { it == 1.0 },
            voile = cielVoile(h.valeur("cloud_cover_low", i), h.valeur("cloud_cover_mid", i), h.valeur("cloud_cover_high", i)),
        )
    }

    val j = bloc("daily")
    val jours = j.temps.mapIndexed { i, t ->
        val date = Instant.ofEpochSecond(t).atOffset(decalage).toLocalDate()
        val choix = choisirModeles(echeance(date), metropole)
        val pluie = j.moyenne("precipitation_sum", i, choix.pluie)
        val cumuls = j.valeurs("precipitation_sum", i, if (metropole) Modele.entries else emptyList())
        Jour(
            date = date,
            codeMeteo = j.disponible("weather_code", i, choix.temperature)?.roundToInt(),
            temperatureMin = j.moyenne("temperature_2m_min", i, choix.temperature),
            temperatureMax = j.moyenne("temperature_2m_max", i, choix.temperature),
            pluie = pluie,
            pluvieux = pluie?.let { it >= choix.seuilPluie },
            risquePluie = choix.risquePluie(cumuls.count { it >= 1.0 }, cumuls.size),
            vent = j.moyenne("wind_speed_10m_max", i, choix.vent),
            rafales = j.valeur("wind_gusts_10m_max", i),
            uv = j.valeur("uv_index_max", i),
            lever = j.valeur("sunrise", i)?.let { Instant.ofEpochSecond(it.toLong()) },
            coucher = j.valeur("sunset", i)?.let { Instant.ofEpochSecond(it.toLong()) },
        )
    }

    val m = bloc("minutely_15")
    // Pluie imminente : modèle Météo-France en métropole, comme l'application officielle.
    val pas = m.temps.mapIndexed { i, t ->
        // Open-Meteo donne le cumul des 15 minutes qui précèdent l'horodatage.
        PasPluie(Instant.ofEpochSecond(t - 900), m.moyenne("precipitation", i, if (metropole) listOf(Modele.MF) else listOf(Modele.AUTO)))
    }

    return Previsions(lieu.copy(fuseau = fuseau), releve, heures, jours, PluieHeure(pas))
}
