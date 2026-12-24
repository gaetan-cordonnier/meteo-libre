package fr.meteolibre.app.ui.themes

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.width
import fr.meteolibre.app.ui.Attente
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.isSystemInDarkTheme
import fr.meteolibre.core.data.DepotEau
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import fr.meteolibre.app.ui.theme.LocalJetons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.app.ui.theme.teinte
import fr.meteolibre.core.data.EtatForets
import fr.meteolibre.core.data.Gravite
import fr.meteolibre.core.data.RessourceEau
import fr.meteolibre.core.data.SourceEau
import fr.meteolibre.core.data.SourceForets
import fr.meteolibre.core.data.ZoneEau
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import java.time.LocalDate

/** Charge à l'ouverture et à chaque nouvel essai ; null pendant le chargement. */
@Composable
internal fun <T : Any> charge(cle: Any?, essai: Int, charger: suspend () -> T): T? {
    var valeur by remember(cle, essai) { mutableStateOf<T?>(null) }
    LaunchedEffect(cle, essai) { valeur = charger() }
    return valeur
}

/** Un dessin laisse deviner le fond à travers les cartes. */
private val LocalOpaciteCartes = compositionLocalOf { 1f }

/** [filigrane] : dessin au trait derrière la page, omis en contraste renforcé. */
@Composable
internal fun Page(modifier: Modifier, @DrawableRes filigrane: Int? = null, contenu: @Composable ColumnScope.() -> Unit) {
    val dessin = filigrane.takeUnless { LocalJetons.current.contraste }
    Box(modifier.fillMaxSize()) {
        if (dessin != null) {
            // Décor : rien à dire au lecteur d'écran.
            Image(
                painterResource(dessin), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                alignment = Alignment.BottomCenter, alpha = 0.16f,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
            )
        }
        CompositionLocalProvider(LocalOpaciteCartes provides if (dessin == null) 1f else 0.88f) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(marge),
                Arrangement.spacedBy(espacement), content = contenu,
            )
        }
    }
}

@Composable
internal fun Carte(contenu: @Composable ColumnScope.() -> Unit) = Card(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalOpaciteCartes.current),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ),
) { Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), content = contenu) }

@Composable
internal fun Lien(@StringRes nom: Int, adresse: String) {
    val liens = LocalUriHandler.current
    TextButton({ liens.openUri(adresse) }) { Text(stringResource(nom)) }
}

@Composable
internal fun Pastille(texte: String, couleur: Color, surCouleur: Color) = Text(
    texte,
    Modifier.background(couleur, MaterialTheme.shapes.small).padding(horizontal = 10.dp, vertical = 4.dp),
    color = surCouleur, fontWeight = FontWeight.Bold,
)

@Composable
private fun Zone(zone: ZoneEau) = Carte {
    var detail by remember { mutableStateOf(false) }
    Text(
        stringResource(
            when (zone.ressource) {
                RessourceEau.POTABLE -> R.string.eau_potable
                RessourceEau.SURFACE -> R.string.eau_surface
                RessourceEau.SOUTERRAINE -> R.string.eau_souterraine
                RessourceEau.AUTRE -> R.string.eau_autre
            },
        ),
        fontWeight = FontWeight.Bold,
    )
    Text(zone.nom, style = MaterialTheme.typography.bodySmall)
    val niveau = when (zone.gravite) {
        Gravite.VIGILANCE -> R.string.eau_vigilance to Couleur.JAUNE
        Gravite.ALERTE -> R.string.eau_alerte to Couleur.ORANGE
        Gravite.ALERTE_RENFORCEE -> R.string.eau_renforcee to Couleur.ROUGE
        Gravite.CRISE -> R.string.eau_crise to Couleur.ROUGE
        Gravite.INCONNUE -> R.string.eau_inconnue to Couleur.ORANGE
    }
    Pastille(
        stringResource(niveau.first), niveau.second.teinte(),
        if (niveau.second == Couleur.ROUGE) Color.White else Color(0xFF12241F),
    )
    zone.finValidite?.let { fin ->
        runCatching { LocalDate.parse(fin) }.getOrNull()?.let { Text(stringResource(R.string.eau_jusqu_au, dateLongue(it).replaceFirstChar(Char::lowercase))) }
    }
    if (zone.usages.isNotEmpty()) {
        TextButton({ detail = !detail }) {
            Text(stringResource(if (detail) R.string.eau_masquer else R.string.eau_voir, zone.usages.size))
        }
    }
    if (detail) {
        zone.usages.forEach {
            Text(it.nom, fontWeight = FontWeight.SemiBold)
            Text(it.description, style = MaterialTheme.typography.bodySmall)
        }
    }
    zone.arrete?.let { Lien(R.string.eau_arrete, it) }
}

@Composable
fun EauEcran(source: SourceEau, lieu: Lieu, modifier: Modifier = Modifier) = Page(modifier, R.drawable.filigrane_eau) {
    var essai by remember { mutableIntStateOf(0) }
    Text(lieu.nom, style = MaterialTheme.typography.titleMedium)
    when (val r = charge(lieu, essai) { source.zones(lieu.latitude, lieu.longitude) }) {
        null -> Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
        is Resultat.Echec -> {
            Text(stringResource(R.string.eau_indisponible))
            TextButton({ essai++ }) { Text(stringResource(R.string.reessayer)) }
        }
        is Resultat.Succes -> {
            if (r.valeur.isEmpty()) Text(stringResource(R.string.eau_aucune))
            r.valeur.forEach { Zone(it) }
        }
    }
    Text(stringResource(R.string.eau_source), style = MaterialTheme.typography.bodySmall)
    Lien(R.string.eau_site, "https://vigieau.gouv.fr")
}

@Composable
fun ForetsEcran(source: SourceForets, saisirCle: () -> Unit, modifier: Modifier = Modifier) = Page(modifier, R.drawable.filigrane_foret) {
    var essai by remember { mutableIntStateOf(0) }
    val etat = charge(Unit, essai) { source.etat() }
    if (etat == null) Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
    else Text(
        stringResource(
            when (etat) {
                EtatForets.HORS_SAISON -> R.string.forets_hors_saison
                EtatForets.PUBLIEE -> R.string.forets_publiee
                EtatForets.CLE -> R.string.forets_cle
                EtatForets.INDISPONIBLE -> R.string.forets_indisponible
            },
        ),
    )
    if (etat == EtatForets.CLE) TextButton(saisirCle) { Text(stringResource(R.string.saisir_cle)) }
    if (etat == EtatForets.INDISPONIBLE) TextButton({ essai++ }) { Text(stringResource(R.string.reessayer)) }
    Lien(R.string.forets_site, "https://meteofrance.com/meteo-des-forets")
}

/** Carte de l'accueil quand le secteur du lieu affiché est sous arrêté sécheresse. */
@Composable
fun CarteEau(depot: DepotEau, lieu: Lieu, ouvrir: () -> Unit, modifier: Modifier = Modifier) {
    val niveau = charge(lieu, 0) { Niveau(depot.niveau(lieu.latitude, lieu.longitude)) }?.gravite ?: return
    Card(
        ouvrir,
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_goutte), null, tint = if (isSystemInDarkTheme()) Color(0xFF74B8F0) else Color(0xFF1F6FB8))
                Text(stringResource(R.string.eau_carte), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("›")
            }
            Jauge(niveau)
            Text(
                stringResource(
                    when (niveau) {
                        Gravite.VIGILANCE -> R.string.eau_resume_vigilance
                        Gravite.INCONNUE -> R.string.eau_resume_inconnu
                        else -> R.string.eau_resume_restreint
                    },
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Les quatre niveaux, seul l'actuel étant coloré. */
@Composable
private fun Jauge(niveau: Gravite) {
    val niveaux = listOf(
        Triple(Gravite.VIGILANCE, R.string.eau_niveau_vigilance, Couleur.JAUNE),
        Triple(Gravite.ALERTE, R.string.eau_niveau_alerte, Couleur.ORANGE),
        Triple(Gravite.ALERTE_RENFORCEE, R.string.eau_niveau_renforcee, Couleur.ROUGE),
        Triple(Gravite.CRISE, R.string.eau_niveau_crise, Couleur.ROUGE),
    )
    val repos = MaterialTheme.colorScheme.outlineVariant
    // En grande police, quatre libellés côte à côte se coupent : un niveau par ligne.
    if (LocalDensity.current.fontScale > 1.15f) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            niveaux.forEach { (gravite, nom, couleur) ->
                val actuel = gravite == niveau
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(56.dp).height(10.dp).background(if (actuel) couleur.teinte() else repos, RoundedCornerShape(5.dp)))
                    Libelle(nom, actuel)
                }
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            niveaux.forEach { (gravite, nom, couleur) ->
                val actuel = gravite == niveau
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(10.dp).background(if (actuel) couleur.teinte() else repos, RoundedCornerShape(5.dp)))
                    Libelle(nom, actuel)
                }
            }
        }
    }
}

@Composable
private fun Libelle(@StringRes nom: Int, actuel: Boolean) = Text(
    stringResource(nom),
    style = MaterialTheme.typography.labelMedium,
    fontWeight = if (actuel) FontWeight.Bold else FontWeight.Normal,
    color = if (actuel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
)

/** [charge] réserve null au chargement : l'absence de restriction est enveloppée. */
private class Niveau(val gravite: Gravite?)
