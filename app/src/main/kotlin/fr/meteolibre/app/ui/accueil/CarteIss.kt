package fr.meteolibre.app.ui.accueil

import androidx.compose.foundation.layout.FlowRow
import fr.meteolibre.app.ui.heure
import fr.meteolibre.core.domain.Survol
import fr.meteolibre.core.domain.prochainPassage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import fr.meteolibre.app.ui.Attente
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.entier
import fr.meteolibre.app.ui.vitesse
import fr.meteolibre.core.data.PassageIss
import fr.meteolibre.core.data.SourceIss
import fr.meteolibre.core.data.distanceAuSol
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Contours des terres : un anneau par ligne, en « longitude,latitude ». Natural Earth 1:110 000 000. */
@Composable
private fun terres(): List<List<Pair<Float, Float>>> {
    val ressources = LocalContext.current.resources
    return remember {
        ressources.openRawResource(R.raw.terres).bufferedReader().useLines { lignes ->
            lignes.map { anneau ->
                anneau.split(' ').map { it.substringBefore(',').toFloat() to it.substringAfter(',').toFloat() }
            }.toList()
        }
    }
}

private val ORANGE = Color(0xFFF28C28)

/** Position de la station spatiale, rafraîchie tant que l'écran est visible. */
@Composable
fun CarteIss(source: SourceIss, lieu: Lieu) {
    var passage by remember { mutableStateOf<PassageIss?>(null) }
    var echec by remember { mutableStateOf(false) }
    val cycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(source, cycle) {
        cycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                when (val r = source.passage()) {
                    is Resultat.Succes -> {
                        passage = r.valeur
                        echec = false
                    }
                    is Resultat.Echec -> echec = true
                }
                delay(15_000)
            }
        }
    }
    var survols by remember(lieu) { mutableStateOf<Survols?>(null) }
    var sansSurvols by remember(lieu) { mutableStateOf(false) }
    LaunchedEffect(source, lieu, cycle) {
        cycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                when (val r = source.elements()) {
                    is Resultat.Succes -> {
                        survols = withContext(Dispatchers.Default) {
                            val maintenant = Instant.now()
                            Survols(
                                prochainPassage(r.valeur, lieu.latitude, lieu.longitude, maintenant),
                                prochainPassage(r.valeur, lieu.latitude, lieu.longitude, maintenant, visible = true),
                            )
                        }
                        sansSurvols = false
                    }
                    is Resultat.Echec -> sansSurvols = true
                }
                delay(60_000)
            }
        }
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box { Column(Modifier.padding(14.dp), Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.iss_titre),
                // Laisse le coin à la silhouette quand elle est affichée.
                Modifier.padding(end = if (passage != null && !echec) 108.dp else 0.dp),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            )
            val p = passage
            // Une position vieille de plusieurs minutes serait fausse de milliers de kilomètres.
            if (p == null || echec) {
                // La place de la carte est réservée pour que la page ne saute pas à l'arrivée de la position.
                if (echec) Text(stringResource(R.string.iss_indisponible))
                else Attente(stringResource(R.string.iss_chargement), Modifier.fillMaxWidth().heightIn(min = 260.dp))
            } else {
                Planisphere(p, lieu)
                Text(stringResource(R.string.iss_distance, entier(distanceAuSol(lieu.latitude, lieu.longitude, p.actuel))))
                // En grande police, les mesures passent à la ligne au lieu d'être coupées.
                FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Valeur(R.string.iss_altitude, stringResource(R.string.iss_km, entier(p.actuel.altitude)))
                    Valeur(R.string.iss_vitesse, vitesse(p.actuel.velocity))
                    Valeur(R.string.iss_cote, stringResource(if (p.actuel.auSoleil) R.string.iss_jour else R.string.iss_ombre))
                }
                val s = survols
                if (s != null) {
                    Valeur(R.string.iss_prochain, quand(s.proche, lieu))
                    Valeur(R.string.iss_visible, quand(s.visible, lieu))
                } else if (!sansSurvols) {
                    Attente(stringResource(R.string.iss_calcul), Modifier.fillMaxWidth())
                }
            }
        }
            // Décorative, par-dessus le coin de la carte : le titre dit déjà de quoi il s'agit.
            if (passage != null && !echec) Image(
                painterResource(R.drawable.iss_silhouette), null,
                Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 10.dp).width(112.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)),
            )
        }
    }
}

private data class Survols(val proche: Survol?, val visible: Survol?)

/** « Demain à 6 h 12, à 180 km », à l'heure du lieu. */
@Composable
private fun quand(survol: Survol?, lieu: Lieu): String {
    if (survol == null) return stringResource(R.string.iss_aucun)
    val jours = ChronoUnit.DAYS.between(LocalDate.now(lieu.fuseau), survol.instant.atZone(lieu.fuseau).toLocalDate()).toInt()
    val jour = when (jours) {
        0 -> stringResource(R.string.iss_aujourdhui)
        1 -> stringResource(R.string.iss_demain)
        else -> stringResource(R.string.iss_dans_jours, jours)
    }
    return stringResource(R.string.iss_passage, jour, heure(survol.instant, lieu.fuseau), entier(survol.distance))
}

@Composable
private fun Valeur(nom: Int, valeur: String) = Column(Modifier.padding(end = 12.dp).semantics(mergeDescendants = true) {}) {
    Text(stringResource(nom), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(valeur, fontWeight = FontWeight.Bold)
}

@Composable
private fun Planisphere(passage: PassageIss, lieu: Lieu) {
    val sombre = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val mer = if (sombre) Color(0xFF1F3348) else Color(0xFFD6E6F2)
    val terre = if (sombre) Color(0xFF5B7A63) else Color(0xFFA9C4A0)
    val description = stringResource(R.string.iss_carte)
    val contours = terres()
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(2f).clip(MaterialTheme.shapes.small)
            .semantics { contentDescription = description },
    ) {
        fun point(latitude: Double, longitude: Double) = Offset(
            ((longitude + 180) / 360 * size.width).toFloat(),
            ((90 - latitude) / 180 * size.height).toFloat(),
        )
        drawRect(mer)
        // En pair-impair, les mers intérieures (la Caspienne) restent des trous.
        val chemin = Path().apply { fillType = PathFillType.EvenOdd }
        contours.forEach { anneau ->
            anneau.forEachIndexed { i, (longitude, latitude) ->
                val o = point(latitude.toDouble(), longitude.toDouble())
                if (i == 0) chemin.moveTo(o.x, o.y) else chemin.lineTo(o.x, o.y)
            }
            chemin.close()
        }
        drawPath(chemin, terre)
        passage.trace.zipWithNext { a, b ->
            val debut = point(a.latitude, a.longitude)
            val fin = point(b.latitude, b.longitude)
            // Pas de trait en travers de la carte au passage de l'antiméridien.
            if (abs(fin.x - debut.x) < size.width / 2) {
                val aVenir = a.timestamp >= passage.actuel.timestamp
                drawLine(
                    ORANGE, debut, fin, 2.dp.toPx(),
                    pathEffect = if (aVenir) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())) else null,
                )
            }
        }
        val ici = point(lieu.latitude, lieu.longitude)
        drawCircle(Color(0xFF2787E0), 4.dp.toPx(), ici)
        drawCircle(Color.White, 4.dp.toPx(), ici, style = Stroke(1.5.dp.toPx()))
        val station = point(passage.actuel.latitude, passage.actuel.longitude)
        drawCircle(ORANGE.copy(alpha = 0.3f), 11.dp.toPx(), station)
        drawCircle(ORANGE, 5.dp.toPx(), station)
        drawCircle(Color.White, 5.dp.toPx(), station, style = Stroke(1.5.dp.toPx()))
    }
}
