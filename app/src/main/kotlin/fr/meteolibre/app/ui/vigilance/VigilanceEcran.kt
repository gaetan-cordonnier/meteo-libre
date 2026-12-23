package fr.meteolibre.app.ui.vigilance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.domain.Modules

/** En attendant la spec 17 : explique ce qui existe pour le lieu affiché. */
@Composable
fun VigilanceEcran(modules: Modules, modifier: Modifier = Modifier) {
    val liens = LocalUriHandler.current
    Column(modifier.fillMaxSize().padding(marge), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(
            stringResource(if (modules.servicesFrancais) R.string.bientot else R.string.vigilance_hors_metropole),
            textAlign = TextAlign.Center,
        )
        if (modules.meteoalarm) {
            TextButton({ liens.openUri("https://www.meteoalarm.org") }) { Text(stringResource(R.string.ouvrir_meteoalarm)) }
        }
    }
}
