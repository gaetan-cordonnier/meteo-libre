package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

enum class Gravite { INCONNUE, VIGILANCE, ALERTE, ALERTE_RENFORCEE, CRISE }

enum class RessourceEau { POTABLE, SURFACE, SOUTERRAINE, AUTRE }

data class Usage(val nom: String, val description: String)

data class ZoneEau(
    val nom: String,
    val ressource: RessourceEau,
    val gravite: Gravite,
    /** Seulement ceux qui concernent les particuliers. */
    val usages: List<Usage>,
    val arrete: String?,
    val finValidite: String?,
)

@Serializable private data class ZoneJson(
    val nom: String = "",
    val type: String = "",
    val niveauGravite: String = "",
    val usages: List<UsageJson> = emptyList(),
    val arrete: ArreteJson? = null,
)

@Serializable private data class UsageJson(
    val nom: String,
    val description: String = "",
    val concerneParticulier: Boolean = false,
)

@Serializable private data class ArreteJson(val cheminFichier: String? = null, val dateFinValidite: String? = null)

/** Liste vide : aucune restriction publiée pour ce point. La plus grave en tête. */
internal fun decoderZones(corps: String): List<ZoneEau> = json.decodeFromString<List<ZoneJson>>(corps).map { z ->
    ZoneEau(
        z.nom,
        when (z.type) {
            "AEP" -> RessourceEau.POTABLE
            "SUP" -> RessourceEau.SURFACE
            "SOU" -> RessourceEau.SOUTERRAINE
            else -> RessourceEau.AUTRE
        },
        Gravite.entries.firstOrNull { it.name.lowercase() == z.niveauGravite } ?: Gravite.INCONNUE,
        z.usages.filter { it.concerneParticulier }.map { Usage(it.nom, it.description.trim()) },
        z.arrete?.cheminFichier?.takeIf { it.startsWith("https://") },
        z.arrete?.dateFinValidite?.take(10),
    )
}.sortedByDescending { it.gravite }

class SourceEau(private val http: Http) {
    suspend fun zones(latitude: Double, longitude: Double): Resultat<List<ZoneEau>> =
        http.lire("https://api.vigieau.gouv.fr/api/zones?lon=$longitude&lat=$latitude", decoder = ::decoderZones)
}
