package fr.meteolibre.app.ui.jours

import fr.meteolibre.app.ui.dateLongue
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.ABSENT
import fr.meteolibre.app.ui.IconeMeteo
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.entier
import fr.meteolibre.app.ui.jourCourt
import fr.meteolibre.app.ui.vitesse
import fr.meteolibre.app.ui.theme.LocalJetons
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.data.enMetropole
import fr.meteolibre.core.domain.DetailJour
import fr.meteolibre.core.domain.ECHEANCE_SANS_METEO_FRANCE
import fr.meteolibre.core.domain.Moment
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.detaillerJours
import fr.meteolibre.core.domain.temps
import java.time.LocalDate

@Composable
fun JoursEcran(previsions: Previsions, aujourdhui: LocalDate, modifier: Modifier = Modifier) {
    val jours = remember(previsions, aujourdhui) { detaillerJours(previsions, aujourdhui) }
    var choisi by rememberSaveable { mutableStateOf(aujourdhui.toString()) }
    val min = jours.mapNotNull { it.jour.temperatureMin }.minOrNull() ?: 0.0
    val max = jours.mapNotNull { it.jour.temperatureMax }.maxOrNull() ?: 1.0
    val limite = aujourdhui.plusDays(ECHEANCE_SANS_METEO_FRANCE.toLong())
    val blocs = listOf(jours.filter { it.jour.date < limite }, jours.filter { it.jour.date >= limite })

    LazyColumn(modifier.fillMaxSize().padding(horizontal = marge), verticalArrangement = Arrangement.spacedBy(espacement)) {
        items(blocs.withIndex().filter { it.value.isNotEmpty() }) { (i, bloc) ->
            Column(verticalArrangement = Arrangement.spacedBy(espacement)) {
                if (i == 1) {
                    Text(
                        stringResource(
                            if (previsions.lieu.enMetropole) R.string.fiabilite_moindre_modeles else R.string.fiabilite_moindre,
                            limite.dayOfMonth,
                        ),
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    bloc.forEach { detail ->
                        val date = detail.jour.date.toString()
                        Column(Modifier.clickable { choisi = if (choisi == date) "" else date }.padding(horizontal = 14.dp)) {
                            Ligne(detail, min, max)
                            if (choisi == date) Detail(detail)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Ligne(detail: DetailJour, min: Double, max: Double) {
    val jour = detail.jour
    val risque = jour.risquePluie?.let { stringResource(R.string.pourcent, it) } ?: ABSENT
    // Une phrase par jour pour le lecteur d'écran, plutôt que des nombres sans contexte.
    val phrase = stringResource(
        R.string.jour_lu, dateLongue(jour.date), temps(jour.codeMeteo).libelle, risque,
        degres(jour.temperatureMin), degres(jour.temperatureMax),
    )
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clearAndSetSemantics { contentDescription = phrase },
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Text(jourCourt(jour.date), Modifier.widthIn(min = 72.dp), fontWeight = FontWeight.SemiBold)
        IconeMeteo(temps(jour.codeMeteo), Modifier.size(32.dp))
        Text(risque, Modifier.widthIn(min = 48.dp), color = LocalJetons.current.pluie, style = MaterialTheme.typography.bodySmall)
        Text(degres(jour.temperatureMin), Modifier.widthIn(min = 36.dp), textAlign = TextAlign.End)
        BoxWithConstraints(Modifier.weight(1f).height(6.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape)) {
            val bas = jour.temperatureMin
            val haut = jour.temperatureMax
            if (bas != null && haut != null) {
                val etendue = (max - min).coerceAtLeast(1.0)
                Box(
                    Modifier.offset(x = maxWidth * ((bas - min) / etendue).toFloat())
                        .width(maxWidth * ((haut - bas) / etendue).toFloat()).height(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Text(degres(jour.temperatureMax), Modifier.widthIn(min = 36.dp), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Detail(detail: DetailJour) {
    Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth()) {
            detail.tranches.forEach { tranche ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(
                            when (tranche.moment) {
                                Moment.MATIN -> R.string.matin
                                Moment.APRES_MIDI -> R.string.apres_midi
                                Moment.SOIR -> R.string.soir
                                Moment.NUIT -> R.string.nuit
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val estJour = tranche.moment == Moment.MATIN || tranche.moment == Moment.APRES_MIDI
                    IconeMeteo(temps(tranche.codeMeteo, estJour), Modifier.size(30.dp))
                    Text(degres(tranche.temperature), fontWeight = FontWeight.Bold)
                    Text(vitesse(tranche.vent), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(
            stringResource(
                R.string.detail_jour,
                degres(detail.tranches.mapNotNull { it.ressenti }.minOrNull()),
                vitesse(detail.jour.rafales),
                entier(detail.jour.uv),
            ),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
