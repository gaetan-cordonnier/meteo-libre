package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Couleur
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/** Ce qui a déjà été annoncé, par département, pour ne pas notifier deux fois. */
class EtatAlertes(private val fichier: File) {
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
