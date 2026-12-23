package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Coordonnees
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.SourceLieux
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.time.ZoneId

private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class Commune(val nom: String, val centre: Point, val codeDepartement: String? = null)

/** coordinates : [longitude, latitude]. */
@Serializable
private data class Point(val coordinates: List<Double>)

@Serializable
private data class Monde(val results: List<Ville> = emptyList())

@Serializable
private data class Ville(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("country_code") val pays: String? = null,
    val timezone: String? = null,
)

private fun fuseau(id: String?): ZoneId = id?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()

/** Le fuseau des communes est corrigé par la réponse des prévisions. */
internal fun decoderCommunes(corps: String): List<Lieu> =
    json.decodeFromString<List<Commune>>(corps).map {
        require(it.centre.coordinates.size == 2)
        Lieu(it.nom, it.centre.coordinates[1], it.centre.coordinates[0], "FR", it.codeDepartement, ZoneId.of("Europe/Paris"))
    }

internal fun decoderMonde(corps: String): List<Lieu> =
    json.decodeFromString<Monde>(corps).results.mapNotNull {
        Lieu(it.name, it.latitude, it.longitude, it.pays ?: return@mapNotNull null, null, fuseau(it.timezone))
    }

/** Communes françaises (geo.api.gouv.fr) puis villes du monde (Open-Meteo). */
class Geocodage(private val http: Http) : SourceLieux {

    override suspend fun chercher(texte: String): Resultat<List<Lieu>> {
        val saisie = texte.trim()
        if (saisie.length < 2) return Resultat.Succes(emptyList())
        val nom = URLEncoder.encode(saisie, "UTF-8")
        val france = http.lire(
            "https://geo.api.gouv.fr/communes?nom=$nom&fields=nom,centre,codeDepartement&boost=population&limit=8",
            decoder = ::decoderCommunes,
        )
        val monde = http.lire(
            "https://geocoding-api.open-meteo.com/v1/search?name=$nom&count=8&language=fr&format=json",
            decoder = ::decoderMonde,
        )
        if (france is Resultat.Echec && monde is Resultat.Echec) return france
        val communes = (france as? Resultat.Succes)?.valeur.orEmpty()
        // Si la première source répond, c'est elle qui donne les communes françaises et leur département.
        val villes = (monde as? Resultat.Succes)?.valeur.orEmpty().filter { france is Resultat.Echec || it.pays != "FR" }
        val uniques = mutableListOf<Lieu>()
        (communes + villes).forEach { lieu -> if (uniques.none { it.memeVille(lieu) }) uniques += lieu }
        return Resultat.Succes(uniques)
    }

    /** Commune française à cet endroit ; liste vide hors de France. */
    suspend fun communeA(position: Coordonnees): Resultat<Lieu?> = http.lire(
        "https://geo.api.gouv.fr/communes?lat=${position.latitude}&lon=${position.longitude}&fields=nom,centre,codeDepartement",
    ) { corps ->
        // On garde la position réelle plutôt que le centre de la commune.
        decoderCommunes(corps).firstOrNull()?.copy(latitude = position.latitude, longitude = position.longitude)
    }
}
