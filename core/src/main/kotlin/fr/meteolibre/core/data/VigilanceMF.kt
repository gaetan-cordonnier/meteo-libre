package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.PeriodeVigilance
import fr.meteolibre.core.domain.Phenomene
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.Vigilance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant

private const val URL_CARTE = "https://public-api.meteofrance.fr/public/DPVigilance/v1/cartevigilance/encours"
private val json = Json { ignoreUnknownKeys = true }

@Serializable private data class Carte(val product: Produit)

@Serializable private data class Produit(
    @SerialName("update_time") val misAJour: String,
    val periods: List<Periode>,
)

@Serializable private data class Periode(
    @SerialName("begin_validity_time") val debut: String,
    @SerialName("end_validity_time") val fin: String,
    val timelaps: Domaines,
)

@Serializable private data class Domaines(@SerialName("domain_ids") val domaines: List<Domaine>)

@Serializable private data class Domaine(
    @SerialName("domain_id") val id: String,
    @SerialName("phenomenon_items") val phenomenes: List<Element> = emptyList(),
)

@Serializable private data class Element(
    @SerialName("phenomenon_id") val type: String,
    @SerialName("phenomenon_max_color_id") val couleur: Int,
)

/** Couleurs 1 à 4 de l'API. */
private fun couleur(id: Int): Couleur = requireNotNull(Couleur.entries.getOrNull(id - 1)) { "couleur $id" }

/** Numéro de département, Corse comprise : ni le total national « FRA » ni le littoral « 5910 ». */
private val DEPARTEMENT = Regex("\\d{2}|2[AB]")

private fun couleurs(domaines: List<Domaine>): Map<String, Couleur> = domaines
    .groupBy { if (it.id.length == 4) it.id.removeSuffix("10") else it.id }
    .filterKeys(DEPARTEMENT::matches)
    .mapValues { (_, memes) ->
        memes.flatMap { it.phenomenes }.maxOfOrNull { couleur(it.couleur) } ?: Couleur.VERT
    }

/**
 * Vigilance d'un département, ou null s'il est absent de la carte ou si toutes les périodes sont finies.
 * Le littoral est publié à part, sous le numéro du département suivi de « 10 ».
 */
internal fun decoderVigilance(corps: String, departement: String, maintenant: Instant): Vigilance? {
    val produit = json.decodeFromString<Carte>(corps).product
    val periodes = produit.periods.mapNotNull { periode ->
        val domaines = periode.timelaps.domaines.filter { it.id == departement || it.id == "${departement}10" }
        if (domaines.isEmpty()) return@mapNotNull null
        val phenomenes = domaines.flatMap { it.phenomenes }
            .map { Phenomene(it.type.toInt(), couleur(it.couleur)) }
            .groupBy { it.type }
            .map { (_, memes) -> memes.maxBy { it.couleur } }
            .sortedWith(compareByDescending<Phenomene> { it.couleur }.thenBy { it.type })
        PeriodeVigilance(
            Instant.parse(periode.debut), Instant.parse(periode.fin),
            phenomenes.maxOfOrNull { it.couleur } ?: Couleur.VERT, phenomenes,
            couleurs(periode.timelaps.domaines),
        )
    }.filter { it.fin > maintenant }
    if (periodes.isEmpty()) return null
    return Vigilance(departement, Instant.parse(produit.misAJour), periodes)
}

/** [vigilance] peut venir du cache ; [erreur] dit alors pourquoi elle n'a pas été actualisée. */
data class ChargementVigilance(val vigilance: Vigilance?, val erreur: ErreurSource? = null)

/** La réponse couvre toute la métropole : un seul fichier de cache pour tous les départements. */
class DepotVigilance(
    private val http: Http,
    private val cle: () -> String?,
    private val fichier: File,
    private val horloge: Clock = Clock.systemUTC(),
) {
    suspend fun charger(departement: String, forcer: Boolean = false): ChargementVigilance = withContext(Dispatchers.IO) {
        // Sans clé, on n'affiche pas non plus un ancien cache.
        val jeton = cle() ?: return@withContext ChargementVigilance(null, ErreurSource.Cle)
        val maintenant = horloge.instant()
        val cache = lire(departement, maintenant)
        if (!forcer && cache != null && Duration.between(cache.first, maintenant) < VALIDITE) {
            return@withContext ChargementVigilance(cache.second)
        }
        val reponse = http.lire(URL_CARTE, mapOf("apikey" to jeton, "accept" to "application/json")) {
            it to decoderVigilance(it, departement, maintenant)
        }
        when (reponse) {
            is Resultat.Succes -> {
                ecrire(maintenant, reponse.valeur.first)
                val vigilance = reponse.valeur.second
                ChargementVigilance(vigilance, if (vigilance == null) ErreurSource.Format else null)
            }
            is Resultat.Echec -> ChargementVigilance(cache?.second, reponse.erreur)
        }
    }

    private fun lire(departement: String, maintenant: Instant): Pair<Instant, Vigilance>? = try {
        val (releve, corps) = fichier.readText().split('\n', limit = 2)
        decoderVigilance(corps, departement, maintenant)?.let { Instant.ofEpochMilli(releve.toLong()) to it }
    } catch (e: IOException) {
        null
    } catch (e: RuntimeException) {
        null
    }

    private fun ecrire(releve: Instant, corps: String) {
        try {
            fichier.parentFile?.mkdirs()
            val temporaire = File(fichier.path + ".tmp")
            temporaire.writeText("${releve.toEpochMilli()}\n$corps")
            temporaire.renameTo(fichier)
        } catch (e: IOException) {
            // La vigilance reste affichée pour cette fois.
        }
    }

    private companion object {
        val VALIDITE: Duration = Duration.ofMinutes(15)
    }
}
