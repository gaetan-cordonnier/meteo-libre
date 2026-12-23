package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.w3c.dom.Element
import org.xml.sax.SAXException
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.Instant
import javax.xml.parsers.DocumentBuilderFactory

private const val URL_BRA = "https://public-api.meteofrance.fr/public/DPBRA/v1"

/** Un anneau est une suite de couples (longitude, latitude). */
data class Massif(val code: Int, val nom: String, val montagne: String, val anneaux: List<List<Pair<Double, Double>>>) {
    /** Règle pair-impair : un point dans un trou du polygone est dehors. */
    fun contient(latitude: Double, longitude: Double): Boolean {
        var dedans = false
        for (anneau in anneaux) {
            var j = anneau.lastIndex
            for (i in anneau.indices) {
                val (xi, yi) = anneau[i]
                val (xj, yj) = anneau[j]
                if ((yi > latitude) != (yj > latitude) && longitude < (xj - xi) * (latitude - yi) / (yj - yi) + xi) {
                    dedans = !dedans
                }
                j = i
            }
        }
        return dedans
    }
}

internal fun decoderMassifs(corps: String): List<Massif> =
    Json.parseToJsonElement(corps).jsonObject.getValue("features").jsonArray.map { element ->
        val objet = element.jsonObject
        val proprietes = objet.getValue("properties").jsonObject
        val anneaux = objet.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.flatMap { polygone ->
            polygone.jsonArray.map { anneau ->
                anneau.jsonArray.map { it.jsonArray[0].jsonPrimitive.double to it.jsonArray[1].jsonPrimitive.double }
            }
        }
        Massif(
            proprietes.getValue("code").jsonPrimitive.int, proprietes.getValue("title").jsonPrimitive.content,
            proprietes.getValue("mountain").jsonPrimitive.content, anneaux,
        )
    }

/** Risques de 1 (faible) à 5 (très fort) ; null si non évalué. */
data class BulletinNeige(
    val massif: String,
    val emis: Instant,
    val validite: Instant,
    val risqueMaxi: Int?,
    val commentaire: String,
    val declenchements: String,
    val departs: String,
    val risqueDemain: Int?,
)

private fun Element.premier(nom: String): Element? = getElementsByTagName(nom).item(0) as Element?

private fun heureFrancaise(texte: String): Instant =
    LocalDateTime.parse(texte).atZone(ZoneId.of("Europe/Paris")).toInstant()

internal fun decoderBulletin(corps: String): BulletinNeige {
    val fabrique = DocumentBuilderFactory.newInstance().apply { isExpandEntityReferences = false }
    val racine = fabrique.newDocumentBuilder().parse(corps.byteInputStream()).documentElement
    val cartouche = requireNotNull(racine.premier("CARTOUCHERISQUE"))
    val risque = requireNotNull(cartouche.premier("RISQUE"))
    fun niveau(attribut: String) = risque.getAttribute(attribut).toIntOrNull()?.takeIf { it in 1..5 }
    fun texte(balise: String) = cartouche.premier(balise)?.textContent?.trim().orEmpty()
    return BulletinNeige(
        racine.getAttribute("MASSIF"),
        heureFrancaise(racine.getAttribute("DATEBULLETIN")),
        heureFrancaise(racine.getAttribute("DATEVALIDITE")),
        niveau("RISQUEMAXI"),
        risque.getAttribute("COMMENTAIRE"),
        texte("ACCIDENTEL"),
        texte("NATUREL"),
        niveau("RISQUEMAXIJ2"),
    )
}

/** Bulletin absent : hors saison, ou massif non couvert ce jour-là. */
sealed interface ReponseBulletin {
    data class Publie(val bulletin: BulletinNeige) : ReponseBulletin
    data object Absent : ReponseBulletin
    data class Echec(val erreur: ErreurSource) : ReponseBulletin
}

class SourceMontagne(private val http: Http, private val cle: () -> String?, private val fichierMassifs: File) {
    private fun entetes(jeton: String) = mapOf("apikey" to jeton)

    /** La liste des massifs change une fois par an au plus : elle est gardée sur le téléphone. */
    suspend fun massifs(): Resultat<List<Massif>> = withContext(Dispatchers.IO) {
        try {
            if (fichierMassifs.exists()) return@withContext Resultat.Succes(decoderMassifs(fichierMassifs.readText()))
        } catch (e: IOException) {
            fichierMassifs.delete()
        } catch (e: RuntimeException) {
            fichierMassifs.delete()
        }
        val jeton = cle() ?: return@withContext Resultat.Echec(ErreurSource.Cle)
        http.lire("$URL_BRA/liste-massifs", entetes(jeton)) { corps ->
            decoderMassifs(corps).also {
                try {
                    fichierMassifs.writeText(corps)
                } catch (e: IOException) {
                    // Elle sera retéléchargée.
                }
            }
        }
    }

    suspend fun bulletin(code: Int): ReponseBulletin = withContext(Dispatchers.IO) {
        val jeton = cle() ?: return@withContext ReponseBulletin.Echec(ErreurSource.Cle)
        try {
            val reponse = http.get("$URL_BRA/massif/BRA?id-massif=$code&format=xml", entetes(jeton))
            when (reponse.statut) {
                200 -> ReponseBulletin.Publie(decoderBulletin(reponse.corps))
                404 -> ReponseBulletin.Absent
                401, 403 -> ReponseBulletin.Echec(ErreurSource.Cle)
                429 -> ReponseBulletin.Echec(ErreurSource.Quota)
                else -> ReponseBulletin.Echec(ErreurSource.Reseau)
            }
        } catch (e: IOException) {
            ReponseBulletin.Echec(ErreurSource.Reseau)
        } catch (e: SAXException) {
            ReponseBulletin.Echec(ErreurSource.Format)
        } catch (e: RuntimeException) {
            // Champ absent ou date mal formée. Ne rien journaliser : l'en-tête contient la clé.
            ReponseBulletin.Echec(ErreurSource.Format)
        }
    }
}
