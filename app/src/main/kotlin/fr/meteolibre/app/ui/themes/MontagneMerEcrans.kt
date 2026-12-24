package fr.meteolibre.app.ui.themes

import fr.meteolibre.app.ui.Attente
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.entier
import fr.meteolibre.app.ui.heure
import fr.meteolibre.core.data.BulletinNeige
import fr.meteolibre.core.data.Massif
import fr.meteolibre.core.data.ReponseBulletin
import fr.meteolibre.core.data.Etale
import fr.meteolibre.core.data.SourceMarees
import fr.meteolibre.core.data.Marees
import fr.meteolibre.core.data.portNordProche
import fr.meteolibre.core.data.SourceMer
import fr.meteolibre.core.data.SourceMontagne
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private val PARIS = ZoneId.of("Europe/Paris")

private fun dateHeure(instant: Instant) =
    "${dateLongue(instant.atZone(PARIS).toLocalDate()).replaceFirstChar(Char::lowercase)} à ${heure(instant, PARIS)}"

@Composable
private fun nomRisque(niveau: Int?): String = if (niveau == null) {
    stringResource(R.string.risque_non_evalue)
} else {
    val nom = listOf(R.string.risque_1, R.string.risque_2, R.string.risque_3, R.string.risque_4, R.string.risque_5)
    stringResource(R.string.risque_niveau, niveau, stringResource(nom[niveau - 1]))
}

@Composable
private fun Bulletin(b: BulletinNeige) = Carte {
    // Un bulletin périmé ne doit pas se lire comme le risque du jour.
    if (b.validite < Instant.now()) {
        Text(stringResource(R.string.bulletin_perime), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
    }
    Text(stringResource(R.string.risque_avalanche, nomRisque(b.risqueMaxi)), style = MaterialTheme.typography.titleMedium)
    if (b.commentaire.isNotBlank()) Text(b.commentaire)
    if (b.declenchements.isNotBlank()) Text(stringResource(R.string.declenchements, b.declenchements))
    if (b.departs.isNotBlank()) Text(stringResource(R.string.departs, b.departs))
    Text(stringResource(R.string.risque_lendemain, nomRisque(b.risqueDemain)))
    Text(
        stringResource(R.string.bulletin_dates, dateHeure(b.emis), dateHeure(b.validite)),
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
fun MontagneEcran(source: SourceMontagne, lieu: Lieu?, saisirCle: () -> Unit, modifier: Modifier = Modifier) =
    Page(modifier, R.drawable.filigrane_montagne) {
        var essai by remember { mutableIntStateOf(0) }
        var choisi by rememberSaveable { mutableStateOf<Int?>(null) }
        when (val r = charge(Unit, essai) { source.massifs() }) {
            null -> Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
            is Resultat.Echec -> Panne(r.erreur, saisirCle) { essai++ }
            is Resultat.Succes -> {
                val massifs: List<Massif> = r.valeur
                val ici = remember(massifs, lieu) {
                    lieu?.let { l -> massifs.firstOrNull { it.contient(l.latitude, l.longitude) } }
                }
                val massif = massifs.firstOrNull { it.code == choisi } ?: ici
                if (massif == null) {
                    Text(stringResource(R.string.massif_choisir))
                    massifs.groupBy { it.montagne }.forEach { (montagne, liste) ->
                        Carte {
                            Text(montagne, fontWeight = FontWeight.Bold)
                            liste.sortedBy { it.nom }.forEach {
                                Text(
                                    it.nom,
                                    Modifier.fillMaxWidth().clickable { choisi = it.code }.heightIn(min = 48.dp)
                                        .wrapContentHeight().padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                } else {
                    Text(massif.nom, style = MaterialTheme.typography.titleLarge)
                    when (val b = charge(massif.code, essai) { source.bulletin(massif.code) }) {
                        null -> Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
                        is ReponseBulletin.Publie -> Bulletin(b.bulletin)
                        ReponseBulletin.Absent -> Text(stringResource(R.string.bulletin_absent))
                        is ReponseBulletin.Echec -> Panne(b.erreur, saisirCle) { essai++ }
                    }
                    if (ici == null) TextButton({ choisi = null }) { Text(stringResource(R.string.massif_autre)) }
                }
            }
        }
        Lien(R.string.montagne_site, "https://meteofrance.com/meteo-montagne")
    }

@Composable
private fun Panne(erreur: ErreurSource, saisirCle: () -> Unit, reessayer: () -> Unit) {
    if (erreur == ErreurSource.Cle) {
        Text(stringResource(R.string.montagne_cle))
        TextButton(saisirCle) { Text(stringResource(R.string.saisir_cle)) }
    } else {
        Text(stringResource(R.string.montagne_indisponible))
        TextButton(reessayer) { Text(stringResource(R.string.reessayer)) }
    }
}

private fun metres(v: Double) = String.format(Locale.FRANCE, "%.1f m", v)

@Composable
fun MarineEcran(source: SourceMer, marees: SourceMarees, lieu: Lieu, modifier: Modifier = Modifier) = Page(modifier, R.drawable.filigrane_mer) {
    var essai by remember { mutableIntStateOf(0) }
    Text(lieu.nom, style = MaterialTheme.typography.titleMedium)
    when (val r = charge(lieu, essai) { source.mer(lieu.latitude, lieu.longitude) }) {
        null -> Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
        is Resultat.Echec -> {
            Text(stringResource(R.string.mer_indisponible))
            TextButton({ essai++ }) { Text(stringResource(R.string.reessayer)) }
        }
        is Resultat.Succes -> {
            val mer = r.valeur.firstOrNull()
            if (mer == null) {
                Text(stringResource(R.string.mer_terre))
            } else {
                Carte {
                    mer.hauteur?.let { Text(stringResource(R.string.vagues, metres(it)), style = MaterialTheme.typography.titleMedium) }
                    mer.periode?.let { Text(stringResource(R.string.vagues_periode, entier(it))) }
                    mer.temperatureEau?.let { Text(stringResource(R.string.eau_temperature, degres(it))) }
                }
                Carte {
                    mer.jours.forEach {
                        Text(stringResource(R.string.vagues_jour, dateLongue(it.date), metres(it.hauteurMaxi)))
                    }
                }
            }
        }
    }
    BlocMarees(marees, lieu)
    Text(stringResource(R.string.mer_source), style = MaterialTheme.typography.bodySmall)
    Lien(R.string.mer_site, "https://meteofrance.com/meteo-marine")
}

@Composable
private fun BlocMarees(source: SourceMarees, lieu: Lieu) {
    var essai by remember { mutableIntStateOf(0) }
    Text(stringResource(R.string.marees), style = MaterialTheme.typography.titleLarge)
    when (val r = charge(lieu, essai) { source.marees(lieu) }) {
        null -> Attente(stringResource(R.string.chargement), Modifier.fillMaxWidth())
        is Resultat.Echec -> {
            Text(stringResource(R.string.marees_indisponibles))
            TextButton({ essai++ }) { Text(stringResource(R.string.reessayer)) }
        }
        is Resultat.Succes -> when (val marees = r.valeur) {
            is Marees.DunPort -> {
                Text(stringResource(R.string.marees_port, marees.port.nom, entier(marees.distanceKm)))
                Etales(marees.etales, PARIS)
                Text(stringResource(R.string.marees_source), style = MaterialTheme.typography.bodySmall)
            }
            is Marees.Approximatives -> {
                Text(stringResource(R.string.marees_approximatives), fontWeight = FontWeight.Bold)
                Etales(marees.etales, lieu.fuseau)
                portNordProche(lieu.latitude, lieu.longitude)?.let { Lien(R.string.marees_shom, it.adresse) }
                Text(stringResource(R.string.marees_modele), style = MaterialTheme.typography.bodySmall)
            }
            Marees.TropFaibles -> Text(stringResource(R.string.marees_faibles))
            Marees.SansMer -> Text(stringResource(R.string.marees_aucune))
        }
    }
}

@Composable
private fun Etales(etales: List<Etale>, fuseau: ZoneId) {
    val prochaine = etales.firstOrNull { it.instant > Instant.now() }
    etales.groupBy { it.instant.atZone(fuseau).toLocalDate() }.forEach { (jour, duJour) ->
        Carte {
            Text(dateLongue(jour), fontWeight = FontWeight.Bold)
            duJour.forEach {
                val nom = stringResource(if (it.pleineMer) R.string.pleine_mer else R.string.basse_mer, heure(it.instant, fuseau))
                val hauteur = it.hauteur?.let { h -> " · " + metres(h) }.orEmpty()
                val coefficient = it.coefficient?.let { c -> stringResource(R.string.coefficient, c) }.orEmpty()
                Text(
                    nom + hauteur + coefficient,
                    fontWeight = if (it === prochaine) FontWeight.Bold else FontWeight.Normal,
                    color = if (it === prochaine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
