package fr.meteolibre.app.ui.themes

import androidx.annotation.StringRes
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

@Composable
internal fun Page(modifier: Modifier, contenu: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(marge),
    Arrangement.spacedBy(espacement), content = contenu,
)

@Composable
internal fun Carte(contenu: @Composable ColumnScope.() -> Unit) = Card(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
fun EauEcran(source: SourceEau, lieu: Lieu, modifier: Modifier = Modifier) = Page(modifier) {
    var essai by remember { mutableIntStateOf(0) }
    Text(lieu.nom, style = MaterialTheme.typography.titleMedium)
    when (val r = charge(lieu, essai) { source.zones(lieu.latitude, lieu.longitude) }) {
        null -> Text(stringResource(R.string.chargement))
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
fun ForetsEcran(source: SourceForets, saisirCle: () -> Unit, modifier: Modifier = Modifier) = Page(modifier) {
    var essai by remember { mutableIntStateOf(0) }
    val etat = charge(Unit, essai) { source.etat() }
    Text(
        stringResource(
            when (etat) {
                null -> R.string.chargement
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
