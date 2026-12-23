package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale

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

/** Dernière réponse gardée pour le bandeau d'accueil : les arrêtés changent rarement. */
class DepotEau(private val http: Http, private val fichier: File, private val horloge: Clock = Clock.systemUTC()) {
    /** Niveau le plus grave au point donné ; null sans restriction publiée ou sans information. */
    suspend fun niveau(latitude: Double, longitude: Double): Gravite? = withContext(Dispatchers.IO) {
        // Arrondi à une centaine de mètres : un petit déplacement ne relance pas la requête.
        val point = String.format(Locale.ROOT, "%.3f,%.3f", latitude, longitude)
        val maintenant = horloge.instant()
        val cache = lire(point)
        if (cache != null && Duration.between(cache.first, maintenant) < FRAICHEUR) return@withContext grave(cache.second)
        val reponse = http.lire("https://api.vigieau.gouv.fr/api/zones?lon=$longitude&lat=$latitude") {
            it to decoderZones(it)
        }
        when (reponse) {
            is Resultat.Succes -> {
                ecrire(point, maintenant, reponse.valeur.first)
                grave(reponse.valeur.second)
            }
            is Resultat.Echec ->
                cache?.takeIf { Duration.between(it.first, maintenant) < PEREMPTION }?.let { grave(it.second) }
        }
    }

    private fun grave(zones: List<ZoneEau>) = zones.maxOfOrNull { it.gravite }

    private fun lire(point: String): Pair<Instant, List<ZoneEau>>? = try {
        val (lieu, releve, corps) = fichier.readText().split('\n', limit = 3)
        if (lieu != point) null else Instant.ofEpochMilli(releve.toLong()) to decoderZones(corps)
    } catch (e: IOException) {
        null
    } catch (e: RuntimeException) {
        null
    }

    private fun ecrire(point: String, releve: Instant, corps: String) {
        try {
            fichier.parentFile?.mkdirs()
            fichier.writeText("$point\n${releve.toEpochMilli()}\n$corps")
        } catch (e: IOException) {
            // Le niveau reste affiché pour cette fois.
        }
    }

    private companion object {
        val FRAICHEUR: Duration = Duration.ofHours(6)
        val PEREMPTION: Duration = Duration.ofDays(7)
    }
}
