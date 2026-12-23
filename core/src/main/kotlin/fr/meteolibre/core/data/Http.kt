package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.DateTimeException

data class ReponseHttp(val statut: Int, val corps: String)

/** Lève IOException si le serveur est injoignable. */
fun interface Http {
    suspend fun get(url: String, entetes: Map<String, String>): ReponseHttp
}

class HttpJdk : Http {
    override suspend fun get(url: String, entetes: Map<String, String>): ReponseHttp = withContext(Dispatchers.IO) {
        val connexion = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connexion.connectTimeout = 15_000
            connexion.readTimeout = 30_000
            entetes.forEach(connexion::setRequestProperty)
            val statut = connexion.responseCode
            val flux = if (statut < 400) connexion.inputStream else connexion.errorStream
            ReponseHttp(statut, flux?.bufferedReader()?.use { it.readText() }.orEmpty())
        } finally {
            connexion.disconnect()
        }
    }
}

/** Requête puis décodage, avec les erreurs typées du domaine. */
suspend fun <T> Http.lire(url: String, entetes: Map<String, String> = emptyMap(), decoder: (String) -> T): Resultat<T> {
    val reponse = try {
        get(url, entetes)
    } catch (e: IOException) {
        return Resultat.Echec(ErreurSource.Reseau)
    } catch (e: IllegalArgumentException) {
        // En-tête refusé : ne pas journaliser le message, qui peut contenir la clé.
        return Resultat.Echec(ErreurSource.Cle)
    }
    return when (reponse.statut) {
        200 -> try {
            Resultat.Succes(decoder(reponse.corps))
        } catch (e: IllegalArgumentException) { // inclut SerializationException
            Resultat.Echec(ErreurSource.Format)
        } catch (e: DateTimeException) {
            Resultat.Echec(ErreurSource.Format)
        }
        401, 403 -> Resultat.Echec(ErreurSource.Cle)
        429 -> Resultat.Echec(ErreurSource.Quota)
        400, 404 -> Resultat.Echec(ErreurSource.Format)
        else -> Resultat.Echec(ErreurSource.Reseau)
    }
}
