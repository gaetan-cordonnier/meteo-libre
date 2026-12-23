package fr.meteolibre.app.ui.reglages

import fr.meteolibre.core.domain.ordreTuiles
import fr.meteolibre.core.domain.deplacer
import fr.meteolibre.core.domain.Tuile
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import android.Manifest
import android.app.TimePickerDialog
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.annotation.RawRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.data.Reglages
import fr.meteolibre.core.data.Theme
import fr.meteolibre.core.data.UniteTemperature
import fr.meteolibre.core.data.UniteVent
import java.time.LocalTime
import java.time.ZoneId

@Composable
private fun Bloc(contenu: @Composable () -> Unit) = Card(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { contenu() }
}

/** Un appui passe à la valeur suivante. */
@Composable
private fun Choix(nom: String, valeur: String, suivant: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().clickable(onClick = suivant).heightIn(min = 48.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Text(nom, fontWeight = FontWeight.SemiBold)
        Text(valeur, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

private fun <T : Enum<T>> suivant(valeurs: List<T>, actuelle: T) = valeurs[(actuelle.ordinal + 1) % valeurs.size]

@Composable
fun ReglagesEcran(etat: EtatReglages, modele: ReglagesViewModel, voirSources: () -> Unit, modifier: Modifier = Modifier) {
    val r = etat.reglages
    val contexte = LocalContext.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = marge),
        verticalArrangement = Arrangement.spacedBy(espacement),
    ) {
        BlocNotifications(r, etat.cleRenseignee, modele::modifier)
        Text(stringResource(R.string.affichage), fontWeight = FontWeight.Bold)
        Bloc {
            Choix(stringResource(R.string.temperature), r.temperature.symbole) {
                modele.modifier(r.copy(temperature = suivant(UniteTemperature.entries, r.temperature)))
            }
            Choix(stringResource(R.string.vent), r.vent.symbole) {
                modele.modifier(r.copy(vent = suivant(UniteVent.entries, r.vent)))
            }
            Choix(
                stringResource(R.string.theme),
                stringResource(
                    when (r.theme) {
                        Theme.SYSTEME -> R.string.theme_systeme
                        Theme.CLAIR -> R.string.theme_clair
                        Theme.SOMBRE -> R.string.theme_sombre
                    },
                ),
            ) { modele.modifier(r.copy(theme = suivant(Theme.entries, r.theme))) }
            Interrupteur(stringResource(R.string.fonds_photo), stringResource(R.string.fonds_photo_detail), r.photos) {
                modele.modifier(r.copy(photos = it))
            }
            Interrupteur(stringResource(R.string.iss_titre), stringResource(R.string.iss_reglage), r.iss) {
                modele.modifier(r.copy(iss = it))
            }
            Interrupteur(stringResource(R.string.saints_titre), stringResource(R.string.saints_reglage), r.saints) {
                modele.modifier(r.copy(saints = it))
            }
        }
        Text(stringResource(R.string.ordre_accueil), fontWeight = FontWeight.Bold)
        BlocTuiles(ordreTuiles(r.tuiles)) { modele.modifier(r.copy(tuiles = it)) }
        Text(stringResource(R.string.donnees), fontWeight = FontWeight.Bold)
        Bloc {
            Text(stringResource(R.string.cle_titre), Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
            Text(
                if (!etat.cleRenseignee) {
                    stringResource(R.string.cle_absente)
                } else {
                    etat.expirationCle?.let {
                        val date = it.atZone(ZoneId.systemDefault()).toLocalDate()
                        stringResource(R.string.cle_expire, "${dateLongue(date)} ${date.year}")
                    } ?: stringResource(R.string.cle_presente)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (etat.cleRefusee) Text(stringResource(R.string.cle_invalide), color = MaterialTheme.colorScheme.error)
            Row {
                TextButton({
                    val presse = contexte.getSystemService(ClipboardManager::class.java)
                    modele.enregistrerCle(presse.primaryClip?.getItemAt(0)?.coerceToText(contexte)?.toString().orEmpty())
                }) { Text(stringResource(R.string.coller)) }
                if (etat.cleRenseignee) TextButton(modele::effacerCle) { Text(stringResource(R.string.effacer)) }
            }
            Choix(stringResource(R.string.sources_licences), stringResource(R.string.voir), voirSources)
        }
    }
}

/** Des flèches plutôt qu'un glisser-déposer : précis, et utilisables avec TalkBack. */
@Composable
private fun BlocTuiles(ordre: List<Tuile>, changer: (List<String>) -> Unit) = Bloc {
    ordre.forEachIndexed { i, tuile ->
        val nom = stringResource(
            when (tuile) {
                Tuile.HEURES -> R.string.tuile_heures
                Tuile.QUINZAINE -> R.string.tuile_quinzaine
                Tuile.PLUIE -> R.string.tuile_pluie
                Tuile.EAU -> R.string.eau
                Tuile.SOLEIL -> R.string.tuile_soleil
                Tuile.EPHEMERIDE -> R.string.ephemeride
                Tuile.ISS -> R.string.iss_titre
                Tuile.SAINTS -> R.string.saints_titre
            },
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(nom, Modifier.weight(1f))
            IconButton({ changer(deplacer(ordre, tuile, -1)) }, enabled = i > 0) {
                Icon(painterResource(R.drawable.ic_monter), stringResource(R.string.tuile_monter, nom))
            }
            IconButton({ changer(deplacer(ordre, tuile, 1)) }, enabled = i < ordre.lastIndex) {
                Icon(painterResource(R.drawable.ic_descendre), stringResource(R.string.tuile_descendre, nom))
            }
        }
    }
}

@Composable
private fun Interrupteur(nom: String, detail: String, actif: Boolean, changer: (Boolean) -> Unit) =
    Row(
        Modifier.fillMaxWidth().toggleable(actif, role = Role.Switch, onValueChange = changer).padding(vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(nom, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(actif, onCheckedChange = null)
    }

@Composable
private fun BlocNotifications(r: Reglages, cleRenseignee: Boolean, modifier: (Reglages) -> Unit) {
    val contexte = LocalContext.current
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val arrierePlan = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { accordee ->
        if (accordee) modifier(r.copy(alerteGeolocalisee = true))
    }
    fun autoriserNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val heure = LocalTime.of(r.heureResume / 60, r.heureResume % 60)

    Text(stringResource(R.string.notifications), fontWeight = FontWeight.Bold)
    Bloc {
        Interrupteur(
            stringResource(R.string.alerte_vigilance),
            stringResource(if (cleRenseignee) R.string.alerte_vigilance_detail else R.string.alerte_vigilance_cle),
            r.alerteVigilance,
        ) {
            if (it) autoriserNotifications()
            modifier(r.copy(alerteVigilance = it))
        }
        Interrupteur(
            stringResource(R.string.resume_quotidien),
            stringResource(R.string.resume_detail, "%02d h %02d".format(heure.hour, heure.minute)),
            r.resumeQuotidien,
        ) {
            if (it) autoriserNotifications()
            modifier(r.copy(resumeQuotidien = it))
        }
        if (r.resumeQuotidien) {
            Choix(stringResource(R.string.heure_resume), "%02d h %02d".format(heure.hour, heure.minute)) {
                TimePickerDialog(
                    contexte, { _, h, m -> modifier(r.copy(heureResume = h * 60 + m)) }, heure.hour, heure.minute, true,
                ).show()
            }
        }
        if (r.alerteVigilance) {
            Interrupteur(
                stringResource(R.string.alerte_geolocalisee), stringResource(R.string.alerte_geolocalisee_detail),
                r.alerteGeolocalisee,
            ) {
                if (!it) {
                    modifier(r.copy(alerteGeolocalisee = false))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    arrierePlan.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                } else {
                    modifier(r.copy(alerteGeolocalisee = true))
                }
            }
        }
    }
    if (r.alerteVigilance || r.resumeQuotidien) {
        Text(stringResource(R.string.notifications_retard), style = MaterialTheme.typography.bodySmall)
        TextButton({
            contexte.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexte.packageName, null)),
            )
        }) { Text(stringResource(R.string.reglages_application)) }
    }
}

@Composable
private fun brut(@RawRes id: Int): String {
    val ressources = LocalContext.current.resources
    return remember(id) { ressources.openRawResource(id).bufferedReader().use { it.readText() } }
}

@Composable
fun SourcesEcran(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = marge),
        verticalArrangement = Arrangement.spacedBy(espacement),
    ) {
        Text(stringResource(R.string.attributions))
        val ressources = LocalContext.current.assets
        Text(stringResource(R.string.photos), fontWeight = FontWeight.Bold)
        // Le fichier accompagne les photos : il se modifie avec elles.
        Text(
            remember { ressources.open("fonds/CREDITS.txt").use { it.bufferedReader().readText() } },
            style = MaterialTheme.typography.bodySmall,
        )
        listOf(
            "Horizon Card" to R.raw.licence_horizon_card,
            "SunCalc" to R.raw.licence_suncalc,
            "namedays" to R.raw.licence_namedays,
        ).forEach { (nom, id) ->
            Text(nom, fontWeight = FontWeight.Bold)
            Text(brut(id), style = MaterialTheme.typography.bodySmall)
        }
    }
}
