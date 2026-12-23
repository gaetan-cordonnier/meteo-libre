package fr.meteolibre.app.position

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import fr.meteolibre.core.data.Geocodage
import fr.meteolibre.core.domain.Coordonnees
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume

/** Position approximative du téléphone et nom du lieu correspondant. */
class Localisation(private val contexte: Context, private val geocodage: Geocodage, private val nomParDefaut: String) {

    fun autorisee() =
        contexte.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    suspend fun lieuActuel(): Lieu? {
        val position = withTimeoutOrNull(DELAI) { position() } ?: return null
        val coordonnees = Coordonnees(position.latitude, position.longitude)
        val commune = geocodage.communeA(coordonnees)
        if (commune is Resultat.Succes) commune.valeur?.let { return it }
        return lieuAndroid(coordonnees)
    }

    @SuppressLint("MissingPermission") // vérifiée par autorisee()
    private suspend fun position(): Location? {
        if (!autorisee()) return null
        val service = contexte.getSystemService(LocationManager::class.java)
        val actifs = service.getProviders(true)
        val preferes = listOfNotNull(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else null,
            LocationManager.NETWORK_PROVIDER,
        )
        val fournisseur = preferes.firstOrNull { it in actifs } ?: return null
        return suspendCancellableCoroutine { suite ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val annulation = CancellationSignal()
                suite.invokeOnCancellation { annulation.cancel() }
                service.getCurrentLocation(fournisseur, annulation, contexte.mainExecutor) { suite.resume(it) }
            } else {
                // Avant Android 11, ces trois méthodes n'ont pas d'implémentation par défaut.
                val ecouteur = object : LocationListener {
                    override fun onLocationChanged(position: Location) = suite.resume(position)
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                    @Deprecated("Requis avant Android 10")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }
                suite.invokeOnCancellation { service.removeUpdates(ecouteur) }
                @Suppress("DEPRECATION")
                service.requestSingleUpdate(fournisseur, ecouteur, Looper.getMainLooper())
            }
        }
    }

    /** Hors de France, ou si geo.api.gouv.fr ne répond pas : le géocodeur du téléphone. */
    private suspend fun lieuAndroid(c: Coordonnees): Lieu? = withContext(Dispatchers.IO) {
        val adresse = try {
            @Suppress("DEPRECATION")
            Geocoder(contexte, Locale.FRANCE).getFromLocation(c.latitude, c.longitude, 1)?.firstOrNull()
        } catch (e: IOException) {
            null
        }
        val pays = adresse?.countryCode ?: return@withContext null
        val departement = adresse.postalCode?.take(if (adresse.postalCode.startsWith("97")) 3 else 2)
            ?.takeIf { pays == "FR" }
        Lieu(adresse.locality ?: adresse.subAdminArea ?: nomParDefaut, c.latitude, c.longitude, pays, departement, ZoneId.systemDefault())
    }

    private companion object {
        const val DELAI = 10_000L
    }
}
