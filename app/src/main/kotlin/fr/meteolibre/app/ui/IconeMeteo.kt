package fr.meteolibre.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.theme.MeteoLibreTheme
import fr.meteolibre.core.domain.Icone
import fr.meteolibre.core.domain.Temps

@DrawableRes
fun Icone.dessin(): Int = when (this) {
    Icone.SOLEIL -> R.drawable.ic_meteo_soleil
    Icone.NUIT -> R.drawable.ic_meteo_nuit
    Icone.ECLAIRCIES -> R.drawable.ic_meteo_eclaircies
    Icone.NUIT_NUAGEUSE -> R.drawable.ic_meteo_nuit_nuageuse
    Icone.COUVERT -> R.drawable.ic_meteo_couvert
    Icone.BROUILLARD -> R.drawable.ic_meteo_brouillard
    Icone.PLUIE -> R.drawable.ic_meteo_pluie
    Icone.AVERSES -> R.drawable.ic_meteo_averses
    Icone.ORAGE -> R.drawable.ic_meteo_orage
    Icone.NEIGE -> R.drawable.ic_meteo_neige
    Icone.INCONNU -> R.drawable.ic_meteo_inconnu
}

@Composable
fun IconeMeteo(temps: Temps, modifier: Modifier = Modifier) =
    Image(painterResource(temps.icone.dessin()), contentDescription = temps.libelle, modifier = modifier)

@Composable
private fun Planche(foncé: Boolean) = MeteoLibreTheme(foncé) {
    Surface {
        Column {
            Icone.entries.chunked(4).forEach { ligne ->
                Row { ligne.forEach { IconeMeteo(Temps(it.name, it), Modifier.size(64.dp)) } }
            }
            Text("MétéoLibre")
        }
    }
}

@Preview @Composable private fun PlancheClaire() = Planche(false)
@Preview @Composable private fun PlancheSombre() = Planche(true)
