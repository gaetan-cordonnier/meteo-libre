package fr.meteolibre.app.ui.vigilance

import fr.meteolibre.app.ui.Attente
import androidx.compose.ui.semantics.semantics
import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.meteolibre.app.R
import fr.meteolibre.app.notifications.texteAlerteCle
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.app.ui.theme.surTeinte
import fr.meteolibre.app.ui.theme.teinte
import androidx.compose.ui.graphics.Color
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.alerteCle
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Modules
import fr.meteolibre.core.domain.PeriodeVigilance
import java.time.Instant
import kotlinx.coroutines.delay

@StringRes
internal fun nomCouleur(couleur: Couleur): Int = when (couleur) {
    Couleur.VERT -> R.string.vert
    Couleur.JAUNE -> R.string.jaune
    Couleur.ORANGE -> R.string.orange
    Couleur.ROUGE -> R.string.rouge
}

/** Numéros de l'API Vigilance, repris des intégrations communautaires (pas de table officielle trouvée). */
@StringRes
internal fun nomPhenomene(type: Int): Int = when (type) {
    1 -> R.string.phenomene_vent
    2 -> R.string.phenomene_pluie_inondation
    3 -> R.string.phenomene_orages
    4 -> R.string.phenomene_crues
    5 -> R.string.phenomene_neige
    6 -> R.string.phenomene_canicule
    7 -> R.string.phenomene_froid
    8 -> R.string.phenomene_avalanches
    9 -> R.string.phenomene_vagues
    else -> R.string.phenomene_autre
}

/** Heure courante, rafraîchie chaque minute et à chaque retour : une période finie disparaît. */
@Composable
private fun maintenant(): Instant {
    var instant by remember { mutableStateOf(Instant.now()) }
    LifecycleResumeEffect(Unit) {
        instant = Instant.now()
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            instant = Instant.now()
        }
    }
    return instant
}

/** Bandeau de l'accueil quand la clé arrive à échéance ou ne marche plus. */
@Composable
fun BandeauCle(expiration: Instant?, etat: EtatVigilance, ouvrir: () -> Unit, modifier: Modifier = Modifier) {
    val alerte = alerteCle(expiration, etat == EtatVigilance.SansCle, maintenant()) ?: return
    Text(
        texteAlerteCle(LocalContext.current, alerte),
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
            .clickable(onClick = ouvrir).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold,
    )
}

/** Bandeau de l'accueil, seulement à partir du jaune. */
@Composable
fun BandeauVigilance(etat: EtatVigilance, ouvrir: () -> Unit, modifier: Modifier = Modifier) {
    val contenu = etat as? EtatVigilance.Contenu ?: return
    val vigilance = contenu.vigilance.valideA(maintenant()) ?: return
    val periode = vigilance.periodes.first()
    if (periode.couleur == Couleur.VERT) return
    val noms = periode.phenomenes.filter { it.couleur == periode.couleur }
        .map { stringResource(nomPhenomene(it.type)).lowercase() }.joinToString(", ")
    Row(
        modifier.fillMaxWidth().background(periode.couleur.teinte(), MaterialTheme.shapes.medium)
            .clickable(onClick = ouvrir).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.vigilance_bandeau, stringResource(nomCouleur(periode.couleur)).lowercase(), noms),
                color = periode.couleur.surTeinte(), fontWeight = FontWeight.Bold,
            )
            if (contenu.erreur != null) {
                Text(
                    stringResource(R.string.vigilance_ancienne),
                    color = periode.couleur.surTeinte(), style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Text("(${vigilance.departement}) ›", color = periode.couleur.surTeinte())
    }
}

/** La couleur du département, en tête d'écran. */
@Composable
private fun Niveau(departement: String, couleur: Couleur) = Column(
    Modifier.fillMaxWidth().background(couleur.teinte(), MaterialTheme.shapes.medium)
        .semantics(mergeDescendants = true) {}.padding(16.dp),
) {
    val nom = if (couleur == Couleur.VERT) R.string.verte else nomCouleur(couleur)
    Text(
        stringResource(R.string.vigilance_titre, stringResource(nom).lowercase()),
        color = couleur.surTeinte(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(R.string.vigilance_departement, departement), color = couleur.surTeinte())
}

@Composable
private fun Periode(periode: PeriodeVigilance, lieu: Lieu) {
    val jour = periode.debut.atZone(lieu.fuseau).toLocalDate()
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Text(dateLongue(jour), fontWeight = FontWeight.Bold)
            val actifs = periode.phenomenes.filter { it.couleur != Couleur.VERT }
            if (actifs.isEmpty()) Pastille(Couleur.VERT, stringResource(R.string.vigilance_aucune))
            actifs.forEach { Pastille(it.couleur, stringResource(nomPhenomene(it.type))) }
        }
    }
}

/** La couleur est toujours doublée de son nom. */
@Composable
private fun Pastille(couleur: Couleur, texte: String) =
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Text(texte, Modifier.weight(1f))
        Text(
            stringResource(nomCouleur(couleur)),
            Modifier.background(couleur.teinte(), MaterialTheme.shapes.small).padding(horizontal = 10.dp, vertical = 4.dp),
            color = couleur.surTeinte(), fontWeight = FontWeight.Bold,
        )
    }

@Composable
fun VigilanceEcran(
    etat: EtatVigilance,
    lieu: Lieu,
    modules: Modules,
    saisirCle: () -> Unit,
    actualiser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liens = LocalUriHandler.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(marge),
        Arrangement.spacedBy(espacement), Alignment.CenterHorizontally,
    ) {
        when (etat) {
            EtatVigilance.Indisponible ->
                Text(stringResource(R.string.vigilance_hors_metropole), textAlign = TextAlign.Center)
            EtatVigilance.EnCours -> Attente(stringResource(R.string.chargement_vigilance), Modifier.fillMaxWidth())
            EtatVigilance.SansCle -> {
                Text(stringResource(R.string.vigilance_sans_cle), textAlign = TextAlign.Center)
                TextButton(saisirCle) { Text(stringResource(R.string.saisir_cle)) }
            }
            is EtatVigilance.Erreur -> {
                Text(stringResource(R.string.vigilance_inconnue), textAlign = TextAlign.Center)
                TextButton(actualiser) { Text(stringResource(R.string.reessayer)) }
            }
            is EtatVigilance.Contenu -> {
                val releve: Instant = etat.vigilance.releve
                if (etat.erreur != null) Text(stringResource(R.string.vigilance_ancienne), textAlign = TextAlign.Center)
                val valide = etat.vigilance.valideA(maintenant())
                if (valide == null) Text(stringResource(R.string.vigilance_inconnue), textAlign = TextAlign.Center)
                if (valide != null) {
                    Niveau(valide.departement, valide.periodes.first().couleur)
                    CarteVigilance(valide.periodes, lieu)
                }
                valide?.periodes?.forEach { Periode(it, lieu) }
                Text(
                    stringResource(
                        R.string.vigilance_releve,
                        dateLongue(releve.atZone(lieu.fuseau).toLocalDate()).replaceFirstChar(Char::lowercase),
                        // Espaces insécables : « 10 h 00 » ne se coupe pas.
                        heure(releve, lieu.fuseau).replace(' ', '\u00A0'),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(actualiser) { Text(stringResource(R.string.actualiser)) }
            }
        }
        if (modules.servicesFrancais) {
            TextButton({ liens.openUri("https://vigilance.meteofrance.fr") }) { Text(stringResource(R.string.ouvrir_vigilance)) }
        }
        if (modules.meteoalarm) {
            TextButton({ liens.openUri("https://www.meteoalarm.org") }) { Text(stringResource(R.string.ouvrir_meteoalarm)) }
        }
    }
}
