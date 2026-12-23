package fr.meteolibre.app.ui.reglages

import android.content.ClipboardManager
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
import fr.meteolibre.core.data.Theme
import fr.meteolibre.core.data.UniteTemperature
import fr.meteolibre.core.data.UniteVent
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
        }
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
