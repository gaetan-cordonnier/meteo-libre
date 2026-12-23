package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** [previsions] peut venir du cache ; [erreur] dit alors pourquoi elles n'ont pas été actualisées. */
data class Chargement(val previsions: Previsions?, val erreur: ErreurSource? = null)

/**
 * Cache : un fichier par lieu (heure du relevé puis réponse brute). Aucune base de données :
 * on ne lit et n'écrit que la dernière réponse entière d'un lieu.
 */
class DepotPrevisions(
    private val source: OpenMeteo,
    private val dossier: File,
    private val horloge: Clock = Clock.systemUTC(),
) {
    suspend fun charger(lieu: Lieu, forcer: Boolean = false): Chargement = withContext(Dispatchers.IO) {
        val fichier = File(dossier, cle(lieu))
        val cache = lire(fichier, lieu)
        val maintenant = horloge.instant()
        if (!forcer && cache != null && Duration.between(cache.releve, maintenant) < VALIDITE) {
            return@withContext Chargement(cache)
        }
        when (val r = source.telecharger(lieu, maintenant)) {
            is Resultat.Succes -> {
                ecrire(fichier, maintenant, r.valeur.first)
                Chargement(r.valeur.second)
            }
            is Resultat.Echec -> Chargement(cache, r.erreur)
        }
    }

    private fun cle(lieu: Lieu) =
        String.format(Locale.ROOT, "%.2f_%.2f_%s_%s.json", lieu.latitude, lieu.longitude, lieu.pays, lieu.departement.orEmpty())

    /** Un fichier absent ou abîmé équivaut à pas de cache. */
    private fun lire(fichier: File, lieu: Lieu): Previsions? = try {
        val (releve, corps) = fichier.readText().split('\n', limit = 2)
        decoder(corps, lieu, Instant.ofEpochMilli(releve.toLong()))
    } catch (e: IOException) {
        null
    } catch (e: RuntimeException) {
        null
    }

    private fun ecrire(fichier: File, releve: Instant, corps: String) {
        try {
            fichier.parentFile?.mkdirs()
            val temporaire = File(fichier.path + ".tmp")
            temporaire.writeText("${releve.toEpochMilli()}\n$corps")
            temporaire.renameTo(fichier)
        } catch (e: IOException) {
            // Stockage plein ou indisponible : les prévisions restent affichées.
        }
    }

    private companion object {
        val VALIDITE: Duration = Duration.ofMinutes(30)
    }
}
