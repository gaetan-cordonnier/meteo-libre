package fr.meteolibre.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Le format de la réponse n'a pas encore pu être observé : seul son état est lu. */
enum class EtatForets { HORS_SAISON, PUBLIEE, CLE, INDISPONIBLE }

private const val URL_FORETS = "https://public-api.meteofrance.fr/public/DPMeteoForets/v1/carte/encours"

class SourceForets(private val http: Http, private val cle: () -> String?) {
    suspend fun etat(): EtatForets = withContext(Dispatchers.IO) {
        val jeton = cle() ?: return@withContext EtatForets.CLE
        try {
            when (http.get(URL_FORETS, mapOf("apikey" to jeton)).statut) {
                200 -> EtatForets.PUBLIEE
                401, 403 -> EtatForets.CLE
                404 -> EtatForets.HORS_SAISON
                else -> EtatForets.INDISPONIBLE
            }
        } catch (e: IOException) {
            EtatForets.INDISPONIBLE
        } catch (e: IllegalArgumentException) {
            EtatForets.CLE
        }
    }
}
