package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Couleur
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/** Ce qui a déjà été annoncé, par département, pour ne pas notifier deux fois. */
class EtatAlertes(private val fichier: File) {
    private val fichierRappel = File(fichier.path + ".cle")

    /** Dernier rappel envoyé au sujet de la clé. */
    fun lireRappel(): String? = try {
        fichierRappel.readText()
    } catch (e: IOException) {
        null
    }

    fun ecrireRappel(rappel: String) {
        try {
            fichierRappel.parentFile?.mkdirs()
            fichierRappel.writeText(rappel)
        } catch (e: IOException) {
            // Au pire, le rappel sera envoyé une seconde fois.
        }
    }

    private fun tout(): Map<String, Map<Int, Int>> = try {
        Json.decodeFromString(fichier.readText())
    } catch (e: IOException) {
        emptyMap()
    } catch (e: IllegalArgumentException) {
        emptyMap()
    }

    fun lire(departement: String): Map<Int, Couleur> =
        tout()[departement].orEmpty().mapNotNull { (type, rang) -> Couleur.entries.getOrNull(rang)?.let { type to it } }.toMap()

    fun ecrire(departement: String, phenomenes: Map<Int, Couleur>) {
        try {
            fichier.parentFile?.mkdirs()
            val nouveau = tout() + (departement to phenomenes.mapValues { it.value.ordinal })
            fichier.writeText(Json.encodeToString(nouveau))
        } catch (e: IOException) {
            // Au pire, la même vigilance sera annoncée une seconde fois.
        }
    }
}
