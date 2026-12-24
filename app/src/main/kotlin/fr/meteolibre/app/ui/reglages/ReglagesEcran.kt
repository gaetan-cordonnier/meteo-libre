package fr.meteolibre.app.ui.reglages

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.zIndex
import fr.meteolibre.core.domain.placer
import kotlin.math.abs
import fr.meteolibre.core.data.TailleTexte
import fr.meteolibre.core.domain.ordreTuiles
import fr.meteolibre.core.domain.Tuile
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import fr.meteolibre.app.ui.theme.palette
import fr.meteolibre.core.data.TeinteClaire
import fr.meteolibre.core.data.TeinteSombre
import android.Manifest
import android.app.TimePickerDialog
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import fr.meteolibre.app.ui.demandeDePosition
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import android.content.pm.PackageManager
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

/** Une pastille par couleur ; la couleur choisie est cerclée et nommée. */
@Composable
private fun <T> Pastilles(nom: String, choisie: T, valeurs: List<Pair<T, Pair<Int, Color>>>, choisir: (T) -> Unit) =
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(nom, fontWeight = FontWeight.SemiBold)
            Text(stringResource(valeurs.first { it.first == choisie }.second.first), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), Arrangement.SpaceBetween) {
            valeurs.forEach { (valeur, apparence) ->
                val (libelle, couleur) = apparence
                val description = stringResource(libelle)
                Box(
                    Modifier.size(48.dp)
                        .selectable(valeur == choisie, role = Role.RadioButton) { choisir(valeur) }
                        .semantics { contentDescription = description },
                    Alignment.Center,
                ) {
                    val cercle = if (valeur == choisie) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                    }
                    Box(Modifier.size(36.dp).background(couleur, CircleShape).then(cercle))
                }
            }
        }
    }

private val TeinteClaire.nom: Int get() = when (this) {
    TeinteClaire.BLEU -> R.string.couleur_bleu_pale
    TeinteClaire.VERT -> R.string.couleur_vert_pale
    TeinteClaire.ROSE -> R.string.couleur_rose
    TeinteClaire.GRIS -> R.string.couleur_gris_clair
    TeinteClaire.MAUVE -> R.string.couleur_mauve_pale
}

private val TeinteSombre.nom: Int get() = when (this) {
    TeinteSombre.BLEU -> R.string.couleur_bleu_fonce
    TeinteSombre.VERT -> R.string.couleur_vert_fonce
    TeinteSombre.MARRON -> R.string.couleur_marron
    TeinteSombre.GRIS -> R.string.couleur_gris_fonce
    TeinteSombre.VIOLET -> R.string.couleur_violet_fonce
}

private fun <T : Enum<T>> suivant(valeurs: List<T>, actuelle: T) = valeurs[(actuelle.ordinal + 1) % valeurs.size]

@Composable
fun ReglagesEcran(
    etat: EtatReglages,
    modele: ReglagesViewModel,
    voirSources: () -> Unit,
    positionModifiee: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val r = etat.reglages
    val contexte = LocalContext.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = marge),
        verticalArrangement = Arrangement.spacedBy(espacement),
    ) {
        BlocPosition(r, modele::modifier, positionModifiee)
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
            Pastilles(
                stringResource(R.string.couleur_claire), r.couleurClaire,
                TeinteClaire.entries.map { it to (it.nom to it.palette.couleurs.secondaryContainer) },
            ) { modele.modifier(r.copy(couleurClaire = it)) }
            Pastilles(
                stringResource(R.string.couleur_sombre), r.couleurSombre,
                TeinteSombre.entries.map { it to (it.nom to it.palette.bandeau) },
            ) { modele.modifier(r.copy(couleurSombre = it)) }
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
        Text(stringResource(R.string.accessibilite), fontWeight = FontWeight.Bold)
        Bloc {
            Choix(
                stringResource(R.string.taille_texte),
                stringResource(
                    when (r.tailleTexte) {
                        TailleTexte.NORMALE -> R.string.taille_normale
                        TailleTexte.GRANDE -> R.string.taille_grande
                        TailleTexte.TRES_GRANDE -> R.string.taille_tres_grande
                    },
                ),
            ) { modele.modifier(r.copy(tailleTexte = suivant(TailleTexte.entries, r.tailleTexte))) }
            Interrupteur(stringResource(R.string.contraste), stringResource(R.string.contraste_detail), r.contraste) {
                modele.modifier(r.copy(contraste = it))
            }
            Interrupteur(stringResource(R.string.monochrome), stringResource(R.string.monochrome_detail), r.monochrome) {
                modele.modifier(r.copy(monochrome = it))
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

/**
 * Une poignée par tuile : appui long puis glisser. TalkBack, qui ne glisse pas, propose « Monter » et « Descendre ».
 */
@Composable
private fun BlocTuiles(ordre: List<Tuile>, changer: (List<String>) -> Unit) = Bloc {
    // Copie réordonnée pendant le geste, enregistrée au lâcher.
    var liste by remember(ordre) { mutableStateOf(ordre) }
    var saisie by remember { mutableStateOf<Tuile?>(null) }
    var decalage by remember { mutableFloatStateOf(0f) }
    val hauteurs = remember { mutableMapOf<Tuile, Int>() }
    val vibration = LocalHapticFeedback.current

    fun glisser(tuile: Tuile, pas: Float) {
        decalage += pas
        while (true) {
            val i = liste.indexOf(tuile)
            val sens = if (decalage > 0) 1 else -1
            val voisine = liste.getOrNull(i + sens) ?: return
            val hauteur = hauteurs[voisine] ?: return
            // La voisine cède sa place dès que la moitié de sa hauteur est franchie.
            if (abs(decalage) <= hauteur / 2f) return
            liste = liste.toMutableList().apply { add(i + sens, removeAt(i)) }
            decalage -= sens * hauteur
        }
    }

    fun lacher() {
        saisie = null
        decalage = 0f
        if (liste != ordre) changer(liste.map { it.name })
    }
    liste.forEachIndexed { i, tuile ->
        key(tuile) {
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
            val monter = stringResource(R.string.tuile_monter, nom)
            val descendre = stringResource(R.string.tuile_descendre, nom)
            val poignee = stringResource(R.string.tuile_deplacer, nom)
            val tenue = saisie == tuile
            Row(
                Modifier.fillMaxWidth()
                    .onSizeChanged { hauteurs[tuile] = it.height }
                    .zIndex(if (tenue) 1f else 0f)
                    .graphicsLayer { translationY = if (tenue) decalage else 0f }
                    .background(
                        if (tenue) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                        MaterialTheme.shapes.small,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(nom, Modifier.weight(1f).padding(start = 4.dp))
                Box(
                    Modifier.size(48.dp)
                        .semantics {
                            contentDescription = poignee
                            customActions = listOfNotNull(
                                CustomAccessibilityAction(monter) { changer(placer(ordre, tuile, i - 1)); true }.takeIf { i > 0 },
                                CustomAccessibilityAction(descendre) { changer(placer(ordre, tuile, i + 1)); true }
                                    .takeIf { i < ordre.lastIndex },
                            )
                        }
                        // Relancé à chaque nouvel ordre : le geste suivant ne doit pas partir de l'ancien.
                        .pointerInput(tuile, ordre) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    saisie = tuile
                                    vibration.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = { lacher() },
                                onDragCancel = { lacher() },
                            ) { changement, pas ->
                                changement.consume()
                                glisser(tuile, pas.y)
                            }
                        },
                    Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_deplacer), null) }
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
private fun BlocPosition(r: Reglages, modifier: (Reglages) -> Unit, positionModifiee: () -> Unit) {
    val contexte = LocalContext.current
    fun permise() = contexte.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    var autorisee by remember { mutableStateOf(permise()) }
    // Elle a pu être accordée ou retirée dans les réglages d'Android.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { autorisee = permise() }
    fun garder(voulue: Boolean) {
        autorisee = permise()
        modifier(r.copy(localisation = voulue))
        positionModifiee()
    }
    val demander = demandeDePosition(::garder)

    Text(stringResource(R.string.localisation), fontWeight = FontWeight.Bold)
    Bloc {
        Interrupteur(
            stringResource(R.string.localisation_utiliser), stringResource(R.string.localisation_detail),
            r.localisation && autorisee,
        ) { if (it) demander() else garder(false) }
    }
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
        if (r.alerteVigilance && r.localisation) {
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
