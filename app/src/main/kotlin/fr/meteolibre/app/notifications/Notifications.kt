package fr.meteolibre.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import fr.meteolibre.app.Conteneur
import fr.meteolibre.app.MainActivity
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.vigilance.nomPhenomene
import fr.meteolibre.core.data.Reglages
import fr.meteolibre.core.data.expirationCle
import fr.meteolibre.core.domain.AlerteCle
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.alerteCle
import fr.meteolibre.core.domain.palierRappel
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.Decision
import fr.meteolibre.core.domain.decider
import fr.meteolibre.core.domain.delaiJusqua
import fr.meteolibre.core.domain.departementsSuivis
import fr.meteolibre.core.domain.phenomenesGraves
import fr.meteolibre.core.domain.tempsDe
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val CANAL_VIGILANCE = "vigilance"
private const val CANAL_RESUME = "resume"
private const val TACHE_VIGILANCE = "vigilance"
private const val TACHE_RESUME = "resume"

private const val ID_RAPPEL = 2

private val reseau = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** [remplacer] après un changement de réglage ; sinon les tâches déjà prévues sont gardées. */
fun planifier(contexte: Context, reglages: Reglages, remplacer: Boolean) {
    val travail = WorkManager.getInstance(contexte)
    if (reglages.alerteVigilance) {
        travail.enqueueUniquePeriodicWork(
            TACHE_VIGILANCE, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<TacheVigilance>(1, TimeUnit.HOURS).setConstraints(reseau).build(),
        )
    } else {
        travail.cancelUniqueWork(TACHE_VIGILANCE)
    }
    if (reglages.resumeQuotidien) {
        val heure = LocalTime.of(reglages.heureResume / 60, reglages.heureResume % 60)
        travail.enqueueUniquePeriodicWork(
            TACHE_RESUME,
            if (remplacer) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<TacheResume>(24, TimeUnit.HOURS)
                .setInitialDelay(delaiJusqua(heure, ZonedDateTime.now()).toMillis(), TimeUnit.MILLISECONDS)
                .setConstraints(reseau).build(),
        )
    } else {
        travail.cancelUniqueWork(TACHE_RESUME)
    }
}

/** Faux si l'autorisation de notifier manque. */
private fun notifier(contexte: Context, canal: String, nomCanal: Int, id: Int, titre: String, texte: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        contexte.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    val gestionnaire = contexte.getSystemService(NotificationManager::class.java)
    val importance = if (canal == CANAL_VIGILANCE) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
    gestionnaire.createNotificationChannel(NotificationChannel(canal, contexte.getString(nomCanal), importance))
    val ouvrir = PendingIntent.getActivity(
        contexte, 0, Intent(contexte, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )
    gestionnaire.notify(
        id,
        NotificationCompat.Builder(contexte, canal).setSmallIcon(R.drawable.ic_vigilance)
            .setContentTitle(titre).setContentText(texte)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texte))
            .setContentIntent(ouvrir).setAutoCancel(true).build(),
    )
    return true
}

class TacheVigilance(contexte: Context, parametres: WorkerParameters) : CoroutineWorker(contexte, parametres) {
    override suspend fun doWork(): Result {
        val contexte = applicationContext
        val conteneur = Conteneur(contexte)
        val reglages = conteneur.reglages.lire()
        if (!reglages.alerteVigilance) return Result.success()
        val villes = conteneur.villes()
        // La position en arrière-plan n'est lue que si l'alerte géolocalisée est activée.
        val actuelle = if (reglages.alerteGeolocalisee && reglages.localisation) conteneur.localisation.lieuActuel() else null
        val position = actuelle ?: villes.dernierePosition?.lieu?.takeIf { reglages.localisation }

        val expiration = conteneur.coffre.lire()?.let(::expirationCle)
        var refusee = false
        departementsSuivis(position, villes.favoris).forEach { departement ->
            val chargement = conteneur.vigilances.charger(departement)
            if (chargement.erreur == ErreurSource.Cle) refusee = true
            // Sans donnée fraîche, on ne conclut rien.
            if (chargement.erreur != null) return@forEach
            val vigilance = chargement.vigilance?.valideA(Instant.now()) ?: return@forEach
            val actuel = phenomenesGraves(vigilance)
            val titre = when (decider(conteneur.alertes.lire(departement), actuel)) {
                Decision.NOUVELLE, Decision.AGGRAVEE -> contexte.getString(
                    if (Couleur.ROUGE in actuel.values) R.string.alerte_rouge else R.string.alerte_orange, departement,
                )
                Decision.LEVEE -> contexte.getString(R.string.alerte_levee, departement)
                Decision.IDENTIQUE, Decision.RIEN -> null
            }
            val texte = if (actuel.isEmpty()) {
                contexte.getString(R.string.alerte_levee_texte)
            } else {
                actuel.keys.joinToString(", ") { contexte.getString(nomPhenomene(it)) } +
                    " · " + contexte.getString(R.string.alerte_periode)
            }
            // Non mémorisé si la notification n'a pas pu partir : elle repartira.
            val envoyee = titre == null ||
                notifier(contexte, CANAL_VIGILANCE, R.string.onglet_vigilance, departement.hashCode(), titre, texte)
            if (envoyee) conteneur.alertes.ecrire(departement, actuel)
        }
        rappelerCle(contexte, conteneur, expiration, refusee)
        return Result.success()
    }
}

/** Sans clé valide, les alertes s'arrêtent : il faut le dire. */
private fun rappelerCle(contexte: Context, conteneur: Conteneur, expiration: Instant?, refusee: Boolean) {
    val alerte = alerteCle(expiration, refusee, Instant.now()) ?: return
    // La date fait partie de la marque : une nouvelle clé repart de zéro.
    val rappel = "${expiration?.epochSecond}:${palierRappel(alerte)}"
    if (conteneur.alertes.lireRappel() == rappel) return
    val envoyee = notifier(
        contexte, CANAL_VIGILANCE, R.string.onglet_vigilance, ID_RAPPEL,
        contexte.getString(R.string.rappel_cle_titre), texteAlerteCle(contexte, alerte),
    )
    if (envoyee) conteneur.alertes.ecrireRappel(rappel)
}

fun texteAlerteCle(contexte: Context, alerte: AlerteCle): String = when (alerte) {
    is AlerteCle.Bientot ->
        if (alerte.jours == 0) contexte.getString(R.string.cle_expire_aujourdhui)
        else contexte.resources.getQuantityString(R.plurals.cle_expire_dans, alerte.jours, alerte.jours)
    AlerteCle.Expiree -> contexte.getString(R.string.cle_expiree)
    AlerteCle.Refusee -> contexte.getString(R.string.cle_refusee_alerte)
}

class TacheResume(contexte: Context, parametres: WorkerParameters) : CoroutineWorker(contexte, parametres) {
    override suspend fun doWork(): Result {
        val contexte = applicationContext
        val conteneur = Conteneur(contexte)
        val reglages = conteneur.reglages.lire()
        if (!reglages.resumeQuotidien) return Result.success()
        val villes = conteneur.villes()
        val lieu = villes.dernierePosition?.lieu?.takeIf { reglages.localisation }
            ?: villes.favoris.firstOrNull() ?: return Result.success()
        val chargement = conteneur.previsions.charger(lieu, forcer = true)
        val previsions = chargement.previsions ?: return Result.success()
        if (chargement.erreur != null) return Result.success()
        val aujourdhui = Instant.now().atZone(previsions.lieu.fuseau).toLocalDate()
        val jour = previsions.jours.firstOrNull { it.date == aujourdhui } ?: return Result.success()
        fun degres(v: Double?) = v?.let { "${reglages.temperature.convertir(it).roundToInt()}°" } ?: "–"
        val texte = listOfNotNull(
            previsions.tempsDe(jour, aujourdhui).libelle,
            "${degres(jour.temperatureMin)} / ${degres(jour.temperatureMax)}",
            jour.risquePluie?.let { contexte.getString(R.string.resume_pluie, it) },
        ).joinToString(", ")
        notifier(contexte, CANAL_RESUME, R.string.resume_quotidien, 1, contexte.getString(R.string.resume_titre, lieu.nom), texte)
        return Result.success()
    }
}
