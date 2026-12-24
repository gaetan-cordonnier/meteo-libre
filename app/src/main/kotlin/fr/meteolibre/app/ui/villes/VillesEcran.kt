package fr.meteolibre.app.ui.villes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.IconeMeteo
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.data.memeVille
import fr.meteolibre.core.domain.Heure
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.temps
import java.util.Locale

private fun Lieu.precision(): String =
    departement?.let { "($it)" } ?: Locale.Builder().setRegion(pays).build().getDisplayCountry(Locale.FRANCE)

/** [releve] n'est montré que si l'actualisation a échoué. */
data class TempsFavori(val heure: Heure, val releveAncien: String?)

@Composable
fun VillesEcran(
    etat: EtatVilles,
    modele: LieuViewModel,
    tempsActuel: suspend (Lieu) -> TempsFavori?,
    maPosition: () -> Unit,
    choisi: (Lieu) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tri by remember { mutableStateOf(false) }
    var reprises by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { reprises++ }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = marge), verticalArrangement = Arrangement.spacedBy(espacement)) {
        item {
            OutlinedTextField(
                etat.saisie, modele::saisir, Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.rechercher)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_villes), contentDescription = null) },
                singleLine = true, shape = MaterialTheme.shapes.medium,
            )
        }
        if (etat.saisie.trim().length >= 2) {
            if (etat.rechercheEchouee) item { Text(stringResource(R.string.recherche_impossible)) }
            if (etat.resultats?.isEmpty() == true) item { Text(stringResource(R.string.aucune_ville)) }
            items(etat.resultats.orEmpty()) { lieu ->
                CarteVille(lieu, onClick = { choisi(lieu) }) {
                    Favori(etat.favoris.any { it.memeVille(lieu) }) { modele.basculerFavori(lieu) }
                }
            }
        } else {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(maPosition, { Text(stringResource(R.string.ma_position)) })
                    etat.historique.forEach { lieu -> AssistChip({ choisi(lieu) }, { Text(lieu.nom) }) }
                }
            }
            if (etat.favoris.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(stringResource(R.string.favoris), fontWeight = FontWeight.Bold)
                    TextButton({ tri = !tri }) { Text(stringResource(if (tri) R.string.terminer else R.string.trier)) }
                }
            }
            items(etat.favoris, key = { "${it.nom}|${it.pays}|${it.departement}" }) { lieu ->
                val actuel by produceState<TempsFavori?>(null, lieu, reprises) { value = tempsActuel(lieu) }
                CarteVille(lieu, onClick = { choisi(lieu) }) {
                    if (tri) {
                        TextButton({ modele.deplacerFavori(lieu, -1) }) { Text(stringResource(R.string.monter)) }
                        TextButton({ modele.deplacerFavori(lieu, 1) }) { Text(stringResource(R.string.descendre)) }
                        Favori(true) { modele.basculerFavori(lieu) }
                    } else {
                        actuel?.let { (heure, releveAncien) ->
                            IconeMeteo(temps(heure.codeMeteo, heure.estJour ?: true, heure.voile), Modifier.size(44.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(degres(heure.temperature), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                releveAncien?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Favori(favori: Boolean, basculer: () -> Unit) = IconButton(basculer) {
    Icon(
        painterResource(if (favori) R.drawable.ic_coeur_plein else R.drawable.ic_coeur),
        stringResource(if (favori) R.string.retirer_favori else R.string.ajouter_favori),
    )
}

@Composable
private fun CarteVille(lieu: Lieu, onClick: () -> Unit, fin: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(lieu.nom, fontWeight = FontWeight.Bold)
                Text(lieu.precision(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            fin()
        }
    }
}
