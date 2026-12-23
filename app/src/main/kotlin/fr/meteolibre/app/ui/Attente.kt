package fr.meteolibre.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Roue de chargement avec son libellé, lus d'un bloc par TalkBack. */
@Composable
fun Attente(texte: String, modifier: Modifier = Modifier) = Column(
    modifier.semantics(mergeDescendants = true) {},
    Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    Alignment.CenterHorizontally,
) {
    CircularProgressIndicator(Modifier.size(32.dp))
    Text(texte, textAlign = TextAlign.Center)
}
