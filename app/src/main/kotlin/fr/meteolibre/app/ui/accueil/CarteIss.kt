package fr.meteolibre.app.ui.accueil

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

/** Continents très simplifiés (latitude, longitude), juste pour se repérer. */
private val CONTINENTS = listOf(
    "70,-165 72,-95 60,-65 47,-53 30,-81 18,-97 9,-80 23,-110 40,-124 58,-138 55,-165",
    "12,-72 5,-52 -6,-35 -23,-42 -40,-62 -55,-68 -45,-74 -18,-70 -4,-81 8,-78",
    "36,-6 37,10 31,32 12,44 12,51 -4,40 -26,33 -34,19 -17,12 4,9 5,-8 15,-17 28,-13",
    "36,-9 44,-1 49,-5 58,6 70,20 68,44 73,70 77,105 70,140 66,180 60,163 52,157 43,132 35,129 30,122 21,108 " +
        "9,105 1,103 16,95 22,90 8,77 25,62 30,49 13,45 30,33 37,27 40,14 44,9 37,-2",
    "-12,131 -11,142 -25,153 -38,146 -35,117 -22,114",
    "60,-45 70,-52 82,-35 80,-18 70,-22",
).map { continent -> continent.split(' ').map { it.substringBefore(',').toFloat() to it.substringAfter(',').toFloat() } }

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
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box { Column(Modifier.padding(14.dp), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.iss_titre), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val p = passage
            // Une position vieille de plusieurs minutes serait fausse de milliers de kilomètres.
            if (p == null || echec) {
                Text(stringResource(if (echec) R.string.iss_indisponible else R.string.chargement))
            } else {
                Planisphere(p, lieu)
                Text(stringResource(R.string.iss_distance, entier(distanceAuSol(lieu.latitude, lieu.longitude, p.actuel))))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Valeur(R.string.iss_altitude, stringResource(R.string.iss_km, entier(p.actuel.altitude)))
                    Valeur(R.string.iss_vitesse, vitesse(p.actuel.velocity))
                    Valeur(R.string.iss_cote, stringResource(if (p.actuel.auSoleil) R.string.iss_jour else R.string.iss_ombre))
                }
            }
        }
            // Décorative, par-dessus le coin de la carte : le titre dit déjà de quoi il s'agit.
            Image(
                painterResource(R.drawable.iss_silhouette), null,
                Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 10.dp).width(112.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)),
            )
        }
    }
}

@Composable
private fun Valeur(nom: Int, valeur: String) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Text(stringResource(nom), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(valeur, fontWeight = FontWeight.Bold)
}

@Composable
private fun Planisphere(passage: PassageIss, lieu: Lieu) {
    val sombre = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val mer = if (sombre) Color(0xFF1F3348) else Color(0xFFD6E6F2)
    val terre = if (sombre) Color(0xFF5B7A63) else Color(0xFFA9C4A0)
    val description = stringResource(R.string.iss_carte)
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(2f).clip(MaterialTheme.shapes.small)
            .semantics { contentDescription = description },
    ) {
        fun point(latitude: Double, longitude: Double) = Offset(
            ((longitude + 180) / 360 * size.width).toFloat(),
            ((90 - latitude) / 180 * size.height).toFloat(),
        )
        drawRect(mer)
        CONTINENTS.forEach { continent ->
            val chemin = Path()
            continent.forEachIndexed { i, (latitude, longitude) ->
                val o = point(latitude.toDouble(), longitude.toDouble())
                if (i == 0) chemin.moveTo(o.x, o.y) else chemin.lineTo(o.x, o.y)
            }
            chemin.close()
            drawPath(chemin, terre)
        }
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
