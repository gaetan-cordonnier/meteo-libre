package fr.meteolibre.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.theme.surTeinte
import fr.meteolibre.app.ui.theme.teinte
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.niveauRafales

/**
 * [texte] sur fond jaune, orange ou rouge quand la rafale [kmh] est notable.
 * Le niveau est aussi dit au lecteur d'écran, et [picto] le signale sans la couleur.
 */
@Composable
fun Rafales(kmh: Double?, texte: String, style: TextStyle = MaterialTheme.typography.bodyLarge, picto: Boolean = false) {
    val niveau = niveauRafales(kmh)
    if (niveau == null) {
        Text(texte, style = style, fontWeight = FontWeight.SemiBold)
        return
    }
    val niveauLu = stringResource(
        when (niveau) {
            Couleur.ROUGE -> R.string.rafales_violentes
            Couleur.ORANGE -> R.string.rafales_tres_fortes
            else -> R.string.rafales_fortes
        },
    )
    Row(
        Modifier.background(niveau.teinte(), MaterialTheme.shapes.small).padding(horizontal = 8.dp, vertical = 2.dp),
        Arrangement.spacedBy(3.dp), Alignment.CenterVertically,
    ) {
        if (picto) Icon(painterResource(R.drawable.ic_rafales), null, Modifier.size(12.dp), niveau.surTeinte())
        // Un nom sur l'icône serait perdu quand le parent impose sa propre phrase.
        Text(
            texte, Modifier.semantics { contentDescription = "$texte, $niveauLu" },
            color = niveau.surTeinte(), style = style, fontWeight = FontWeight.SemiBold,
        )
    }
}
