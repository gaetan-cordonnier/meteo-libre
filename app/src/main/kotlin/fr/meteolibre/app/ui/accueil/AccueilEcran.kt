package fr.meteolibre.app.ui.accueil

import fr.meteolibre.app.ui.Attente
import androidx.compose.foundation.layout.widthIn
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import fr.meteolibre.app.ui.Rafales
import fr.meteolibre.core.domain.secteurVent
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import fr.meteolibre.app.ui.theme.photoFond
import fr.meteolibre.core.domain.fondMeteo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.IconeMeteo
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.entier
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.vitesse
import fr.meteolibre.app.ui.theme.LocalJetons
import fr.meteolibre.app.ui.theme.espacement
import fr.meteolibre.app.ui.theme.espacementAccueil
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.temps
import fr.meteolibre.core.domain.Tuile
import java.time.ZoneId

@StringRes
private fun ErreurSource.message(): Int = when (this) {
    ErreurSource.Reseau -> R.string.erreur_reseau
    ErreurSource.Quota -> R.string.erreur_quota
    ErreurSource.Cle -> R.string.erreur_cle
    ErreurSource.Format -> R.string.erreur_format
}

@Composable
fun AccueilEcran(
    etat: EtatAccueil,
    actualiser: () -> Unit,
    modifier: Modifier = Modifier,
    enTete: @Composable () -> Unit = {},
    eau: @Composable () -> Unit = {},
    iss: @Composable () -> Unit = {},
    photos: Boolean = false,
    saints: Boolean = false,
    ordre: List<Tuile> = Tuile.entries,
) {
    when (etat) {
        EtatAccueil.EnCours -> Box(modifier.fillMaxSize(), Alignment.Center) {
            Attente(stringResource(R.string.chargement_meteo))
        }
        is EtatAccueil.Erreur -> Column(
            modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Text(stringResource(etat.erreur.message()))
            TextButton(actualiser) { Text(stringResource(R.string.reessayer)) }
        }
        is EtatAccueil.Contenu -> Contenu(etat, actualiser, modifier, enTete, eau, iss, photos, saints, ordre)
    }
}

@Composable
private fun Contenu(etat: EtatAccueil.Contenu, actualiser: () -> Unit, modifier: Modifier, enTete: @Composable () -> Unit, eau: @Composable () -> Unit, iss: @Composable () -> Unit, photos: Boolean, saints: Boolean, ordre: List<Tuile>) {
    val fuseau = etat.previsions.lieu.fuseau
    val releve = heure(etat.previsions.releve, fuseau)
    // Un dessin au trait derrière la page, omis en contraste renforcé ; les cartes le laissent deviner.
    val filigrane = !LocalJetons.current.contraste
    val couleurs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize()) {
        if (filigrane) {
            // Décor : rien à dire au lecteur d'écran.
            Image(
                painterResource(R.drawable.filigrane_meteo), null, Modifier.matchParentSize(),
                alignment = Alignment.BottomCenter, contentScale = ContentScale.Crop, alpha = 0.16f,
                colorFilter = ColorFilter.tint(couleurs.onBackground),
            )
        }
        MaterialTheme(
            colorScheme = if (filigrane) couleurs.copy(surfaceContainer = couleurs.surfaceContainer.copy(alpha = 0.88f)) else couleurs,
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = marge),
                verticalArrangement = Arrangement.spacedBy(espacementAccueil),
            ) {
                etat.erreur?.let {
                    Text(
                        stringResource(R.string.donnees_anciennes, stringResource(it.message()), releve),
                        Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
                            .padding(12.dp),
                    )
                }
                enTete()
                Bandeau(etat, photos)
                ordre.forEach { tuile ->
                    // La clé garde à chaque tuile son état quand elle change de place.
                    key(tuile) {
                        when (tuile) {
                            Tuile.HEURES -> BandeHoraire(etat, fuseau)
                            Tuile.QUINZAINE -> CarteQuinzaine(etat.previsions, etat.instant.atZone(fuseau).toLocalDate())
                            Tuile.PLUIE -> if (etat.pluie != null || etat.pluie24 != null) CartePluie(etat.pluie, etat.pluie24, fuseau)
                            Tuile.EAU -> eau()
                            Tuile.SOLEIL -> CarteSoleil(etat.previsions.lieu, etat.instant)
                            Tuile.EPHEMERIDE -> CarteEphemeride(etat.previsions.lieu, etat.instant)
                            Tuile.ISS -> iss()
                            // Le calendrier des fêtes est français.
                            Tuile.SAINTS -> if (saints && etat.previsions.lieu.pays == "FR") {
                                CarteSaints(etat.previsions.lieu, etat.instant)
                            }
                        }
                    }
                }
                Text(
                    stringResource(R.string.sources, releve),
                    Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(actualiser, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.actualiser)) }
            }
        }
    }
}

@Composable
private fun Bandeau(etat: EtatAccueil.Contenu, photos: Boolean) {
    val jetons = LocalJetons.current
    val heure = etat.maintenant
    val jour = etat.aujourdhui
    val temps = temps(heure?.codeMeteo, heure?.estJour ?: true, heure?.voile == true)
    val fond = fondMeteo(heure?.codeMeteo, heure?.estJour ?: true, heure?.voile == true)
    val photo = photoFond(fond.takeIf { photos })
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = jetons.bandeau,
            // Sur une photo, du blanc sur voile sombre : lisible quel que soit le thème.
            contentColor = if (photo == null) jetons.surBandeau else Color.White,
        ),
    ) { Box {
        if (photo != null) {
            Image(photo, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = voile(fond))))
        }
        // En grande police, rien ne tient côte à côte : les éléments passent l'un sous l'autre.
        val grandePolice = LocalDensity.current.fontScale > 1.3f
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // La date et, en face, l'indice UV dans la même taille.
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(jour?.let { dateLongue(it.date) }.orEmpty(), Modifier.weight(1f))
                Row(Modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_uv), null, Modifier.size(18.dp))
                    Text("${stringResource(R.string.uv)} ${entier(heure?.uv)}")
                }
            }
            // Les extrêmes du jour collés à la température, sur la même ligne de base.
            val minimum = degres(jour?.temperatureMin)
            val maximum = degres(jour?.temperatureMax)
            val extremesLus = stringResource(R.string.min_max_lu, minimum, maximum)
            val extremes: @Composable (Modifier) -> Unit = { place ->
                Text(
                    "$minimum / $maximum", place.semantics { contentDescription = extremesLus },
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (grandePolice) {
                    Column(Modifier.weight(1f)) {
                        Text(degres(heure?.temperature), fontSize = 76.sp, fontWeight = FontWeight.Bold)
                        extremes(Modifier)
                    }
                } else {
                    Row(Modifier.weight(1f)) {
                        Text(degres(heure?.temperature), Modifier.alignByBaseline(), fontSize = 76.sp, fontWeight = FontWeight.Bold)
                        extremes(Modifier.alignByBaseline().offset(x = (-4).dp))
                    }
                }
                IconeMeteo(temps, Modifier.size(84.dp))
            }
            Text(stringResource(R.string.temps_ressenti, temps.libelle, degres(heure?.ressenti)), fontSize = 18.sp)
            // Le vent et les rafales dans deux encadrés : assombris sur une photo, éclaircis sur un aplat.
            val forme = RoundedCornerShape(12.dp)
            val encadre = Modifier
                .background(if (photo != null) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f), forme)
                .then(if (jetons.contraste) Modifier.border(1.dp, Color.White, forme) else Modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp)
            val vent: @Composable (Modifier) -> Unit = { place ->
                Mesure(R.drawable.ic_vent, R.string.vent, place.then(encadre)) { Vent(heure?.vent, heure?.directionVent) }
            }
            val rafales: @Composable (Modifier) -> Unit = { place ->
                Mesure(R.drawable.ic_rafales, R.string.rafales, place.then(encadre)) { Rafales(heure?.rafales, vitesse(heure?.rafales)) }
            }
            if (grandePolice) {
                Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp)) {
                    vent(Modifier.fillMaxWidth())
                    rafales(Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                    vent(Modifier.weight(1f).fillMaxHeight())
                    rafales(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    } }
}

/** Assez sombre pour garder au texte blanc un contraste de 4,5 pour 1 sur chaque photo. */
private fun voile(fond: String?) = when (fond) {
    "nuit_couverte" -> 0.2f
    "nuit_neige" -> 0.35f
    "nuit_brouillard" -> 0.45f
    "couvert", "eclaircies" -> 0.55f
    else -> if (fond?.startsWith("nuit") == true) 0.3f else 0.5f
}

@Composable
private fun Mesure(
    @DrawableRes picto: Int,
    @StringRes nom: Int,
    modifier: Modifier,
    valeur: @Composable () -> Unit,
) = Column(modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        // Le libellé suffit au lecteur d'écran.
        Icon(painterResource(picto), null, Modifier.size(18.dp))
        Text(stringResource(nom), style = MaterialTheme.typography.bodyMedium)
    }
    valeur()
}

@Composable
private fun Valeur(texte: String) = Text(texte, fontWeight = FontWeight.SemiBold)

/** La flèche montre où va le vent ; le lecteur d'écran entend d'où il vient. */
@Composable
private fun Vent(kmh: Double?, direction: Int?) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
    Valeur(vitesse(kmh))
    if (direction != null) {
        Icon(
            painterResource(R.drawable.ic_fleche),
            stringArrayResource(R.array.vent_venant)[secteurVent(direction)],
            Modifier.size(16.dp).rotate(direction + 180f),
        )
    }
}

@Composable
private fun BandeHoraire(etat: EtatAccueil.Contenu, fuseau: ZoneId) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        LazyRow(Modifier.padding(vertical = 12.dp)) {
            itemsIndexed(etat.prochaines) { i, h ->
                Column(
                    Modifier.widthIn(min = 64.dp).padding(horizontal = 6.dp).semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                ) {
                    Text(if (i == 0) stringResource(R.string.maintenant) else "${h.instant.atZone(fuseau).hour} h")
                    IconeMeteo(temps(h.codeMeteo, h.estJour ?: true, h.voile), Modifier.size(36.dp))
                    Text(degres(h.temperature), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
