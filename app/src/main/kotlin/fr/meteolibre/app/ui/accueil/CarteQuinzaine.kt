package fr.meteolibre.app.ui.accueil

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.ABSENT
import fr.meteolibre.app.ui.IconeMeteo
import fr.meteolibre.app.ui.Rafales
import fr.meteolibre.app.ui.unites
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.entier
import fr.meteolibre.app.ui.jourCourt
import fr.meteolibre.app.ui.theme.LocalJetons
import fr.meteolibre.app.ui.vitesse
import fr.meteolibre.core.domain.DetailJour
import fr.meteolibre.core.domain.Moment
import fr.meteolibre.core.domain.Previsions
import fr.meteolibre.core.domain.detaillerJours
import fr.meteolibre.core.domain.temps
import java.time.LocalDate

/** Les jours à venir en rangée à faire glisser ; toucher un jour ouvre son détail. */
@Composable
fun CarteQuinzaine(previsions: Previsions, aujourdhui: LocalDate) {
    val jours = remember(previsions, aujourdhui) { detaillerJours(previsions, aujourdhui) }
    var choisi by rememberSaveable { mutableStateOf("") }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.quinze_jours), Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 8.dp)) {
                items(jours, key = { it.jour.date.toString() }) { detail ->
                    val date = detail.jour.date.toString()
                    Jour(detail, aujourdhui, date == choisi) { choisi = if (choisi == date) "" else date }
                }
            }
            Text(
                stringResource(R.string.rafales_legende, unites.vent.symbole), Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            jours.firstOrNull { it.jour.date.toString() == choisi }?.let {
                Column(Modifier.padding(horizontal = 14.dp)) {
                    Text(dateLongue(it.jour.date), Modifier.padding(bottom = 8.dp), fontWeight = FontWeight.SemiBold)
                    Detail(it)
                }
            }
        }
    }
}

@Composable
private fun Jour(detail: DetailJour, aujourdhui: LocalDate, choisi: Boolean, choisir: () -> Unit) {
    val jour = detail.jour
    val risque = jour.risquePluie?.let { stringResource(R.string.pourcent, it) } ?: ABSENT
    // Une phrase par jour pour le lecteur d'écran, plutôt que des nombres sans contexte.
    val phrase = stringResource(
        R.string.jour_lu, dateLongue(jour.date), detail.temps.libelle, risque,
        degres(jour.temperatureMin), degres(jour.temperatureMax), vitesse(jour.rafales),
    )
    Column(
        Modifier
            .background(
                if (choisi) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                MaterialTheme.shapes.medium,
            )
            .clickable(onClick = choisir)
            .widthIn(min = 64.dp).padding(horizontal = 4.dp)
            .padding(vertical = 6.dp, horizontal = 2.dp)
            .clearAndSetSemantics { contentDescription = phrase },
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        Text(
            if (jour.date == aujourdhui) stringResource(R.string.aujourdhui_court) else jourCourt(jour.date),
            fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium,
        )
        IconeMeteo(detail.temps, Modifier.size(32.dp))
        Text(risque, color = LocalJetons.current.pluie, style = MaterialTheme.typography.bodySmall)
        Text(degres(jour.temperatureMax), fontWeight = FontWeight.Bold)
        Text(degres(jour.temperatureMin), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Rafales(
            jour.rafales, jour.rafales?.let { unites.vent.convertir(it).toString() } ?: ABSENT,
            MaterialTheme.typography.bodySmall, picto = true,
        )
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
