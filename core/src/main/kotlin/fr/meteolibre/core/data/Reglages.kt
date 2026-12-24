package fr.meteolibre.core.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.Base64
import kotlin.math.roundToInt

@Serializable
enum class UniteTemperature(val symbole: String) {
    CELSIUS("°C"), FAHRENHEIT("°F");

    fun convertir(celsius: Double): Double = if (this == CELSIUS) celsius else celsius * 9 / 5 + 32
}

@Serializable
enum class UniteVent(val symbole: String, private val parKmh: Double) {
    KMH("km/h", 1.0), MS("m/s", 1 / 3.6), NOEUDS("nd", 1 / 1.852);

    fun convertir(kmh: Double): Int = (kmh * parKmh).roundToInt()
}

@Serializable
enum class Theme { SYSTEME, CLAIR, SOMBRE }

@Serializable
enum class TeinteClaire { BLEU, VERT, ROSE, GRIS, MAUVE }

@Serializable
enum class TeinteSombre { BLEU, VERT, MARRON, GRIS, VIOLET }

/** Agrandissement ajouté à la taille de police d'Android. */
@Serializable
enum class TailleTexte(private val facteur: Float) {
    NORMALE(1f), GRANDE(1.3f), TRES_GRANDE(1.6f);

    fun echelle(systeme: Float): Float = maxOf(systeme, minOf(systeme * facteur, 2f))
}

@Serializable
data class Reglages(
    val temperature: UniteTemperature = UniteTemperature.CELSIUS,
    val vent: UniteVent = UniteVent.KMH,
    val theme: Theme = Theme.SYSTEME,
    val couleurClaire: TeinteClaire = TeinteClaire.BLEU,
    val couleurSombre: TeinteSombre = TeinteSombre.BLEU,
    val tailleTexte: TailleTexte = TailleTexte.NORMALE,
    /** Toute l'application en noir et blanc. */
    val monochrome: Boolean = false,
    /** Couleurs tranchées et première carte sans photo. */
    val contraste: Boolean = false,
    val alerteVigilance: Boolean = false,
    val resumeQuotidien: Boolean = false,
    /** Minutes depuis minuit. */
    val heureResume: Int = 7 * 60 + 30,
    val alerteGeolocalisee: Boolean = false,
    /** Utiliser la position du téléphone ; coupée après un refus, pour ne plus la demander. */
    val localisation: Boolean = true,
    /** Photographies en fond d'écran, à la place des fonds unis. */
    val photos: Boolean = false,
    val iss: Boolean = true,
    val saints: Boolean = true,
    /** Noms des tuiles de l'accueil, dans l'ordre choisi ; vide : ordre d'origine. */
    val tuiles: List<String> = emptyList(),
)

private val CARACTERES_DE_JETON = ('a'..'z') + ('A'..'Z') + ('0'..'9') + listOf('-', '_', '.', '=')

private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

class StockageReglages(private val fichier: File) {
    fun lire(): Reglages = try {
        json.decodeFromString<Reglages>(fichier.readText())
    } catch (e: IOException) {
        Reglages()
    } catch (e: IllegalArgumentException) {
        Reglages()
    }

    fun ecrire(reglages: Reglages) {
        try {
            fichier.parentFile?.mkdirs()
            fichier.writeText(json.encodeToString(reglages))
        } catch (e: IOException) {
            // Le réglage reste actif jusqu'à la fermeture.
        }
    }
}

/** Clé collée : sans espaces ni retours à la ligne ; null si ce n'est pas un jeton complet. */
fun nettoyerCle(texte: String): String? {
    val cle = texte.filterNot { it.isWhitespace() }
    val parties = cle.split('.')
    // Un caractère parasite ferait échouer l'en-tête HTTP, avec la clé dans le message d'erreur.
    if (cle.any { it !in CARACTERES_DE_JETON }) return null
    return cle.takeIf { parties.size == 3 && parties.all { it.isNotEmpty() } && expirationCle(cle) != null }
}

/** Date d'expiration inscrite dans le jeton, sans vérifier sa signature. */
fun expirationCle(cle: String): Instant? = try {
    val contenu = String(Base64.getUrlDecoder().decode(cle.split('.')[1]))
    Json.parseToJsonElement(contenu).jsonObject["exp"]?.jsonPrimitive?.longOrNull?.let(Instant::ofEpochSecond)
} catch (e: IllegalArgumentException) {
    null
} catch (e: IndexOutOfBoundsException) {
    null
}
