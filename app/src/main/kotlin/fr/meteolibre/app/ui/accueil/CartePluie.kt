package fr.meteolibre.app.ui.accueil

import androidx.compose.ui.platform.LocalDensity
import java.util.Locale
import fr.meteolibre.core.domain.niveauHoraire
import fr.meteolibre.core.domain.Pluie24h
import androidx.compose.ui.Alignment
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import kotlin.math.ceil
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.theme.LocalJetons
import fr.meteolibre.core.domain.Intensite
import fr.meteolibre.core.domain.PluieProchaine
import fr.meteolibre.core.domain.ResumePluie
import fr.meteolibre.core.domain.niveau
import fr.meteolibre.core.domain.pentes
import java.time.Instant
import java.time.ZoneId

@Composable
private fun nom(intensite: Intensite) = stringResource(
    when (intensite) {
        Intensite.SEC -> R.string.pluie_seche
        Intensite.FAIBLE -> R.string.pluie_faible
        Intensite.MODEREE -> R.string.pluie_moderee
        Intensite.FORTE -> R.string.pluie_forte
    },
)

@Composable
private fun phrase(resume: ResumePluie, fuseau: ZoneId): String = when (resume) {
    ResumePluie.Sec -> stringResource(R.string.pluie_aucune)
    is ResumePluie.Attendue -> stringResource(R.string.pluie_attendue, nom(resume.intensite).lowercase(), heure(resume.debut, fuseau))
    is ResumePluie.EnCours -> {
        val nom = nom(resume.intensite).lowercase()
        val fin = resume.fin
        val reprise = resume.reprise
        when {
            fin == null -> stringResource(R.string.pluie_toute_l_heure, nom)
            reprise == null -> stringResource(R.string.pluie_jusqu_a, nom, heure(fin, fuseau))
            else -> stringResource(R.string.pluie_reprise, nom, heure(fin, fuseau), heure(reprise, fuseau))
        }
    }
}

@Composable
fun CartePluie(heure: PluieProchaine?, jour: Pluie24h?, fuseau: ZoneId) {
    var vingtQuatre by rememberSaveable { mutableStateOf(false) }
    // Hors des zones couvertes au quart d'heure, seule la vue sur 24 heures existe.
    val surLeJour = jour != null && (vingtQuatre || heure == null)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            // En grande police, le choix passe sous le titre.
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(
                    stringResource(if (surLeJour) R.string.pluie_titre_24h else R.string.pluie_titre),
                    Modifier.align(Alignment.CenterVertically), fontWeight = FontWeight.Bold,
                )
                if (heure != null && jour != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!surLeJour, { vingtQuatre = false }, { Text(stringResource(R.string.pluie_choix_heure)) })
                        FilterChip(surLeJour, { vingtQuatre = true }, { Text(stringResource(R.string.pluie_choix_jour)) })
                    }
                }
            }
            if (surLeJour && jour != null) VueJour(jour, fuseau) else if (heure != null) VueHeure(heure, fuseau)
        }
    }
}

@Composable
private fun VueHeure(pluie: PluieProchaine, fuseau: ZoneId) {
    val resume = phrase(pluie.resume, fuseau)
    Text(resume, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val maintenant = stringResource(R.string.maintenant)
    val heures = pluie.debuts.mapIndexed { i, debut -> if (i == 0) maintenant else heure(debut, fuseau) }
    Graphique(pluie.millimetres.map(::niveau), heures, resume, point = 3.dp)
}

private fun millimetres(valeur: Double) = String.format(Locale.FRANCE, "%.1f", valeur)

/** La même courbe que sur une heure, pour les 24 prochaines. */
@Composable
private fun VueJour(pluie: Pluie24h, fuseau: ZoneId) {
    val averse = pluie.averse
    val total = millimetres(pluie.total)
    fun ronde(instant: Instant) = "${instant.atZone(fuseau).hour} h"
    val resume = when {
        averse != null -> stringResource(R.string.pluie_24h_attendue, ronde(averse.heure), total)
        pluie.gouttes -> stringResource(R.string.pluie_24h_gouttes, total)
        else -> stringResource(R.string.pluie_24h_aucune)
    }
    Text(resume, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Graphique(pluie.tranches.map { niveauHoraire(it.millimetres) }, pluie.tranches.map { ronde(it.heure) }, resume, point = 2.dp)
}

/** [niveaux] de 0 (sec) à 3 (forte), un par libellé de [heures] ; les libellés trop serrés sont sautés. */
@Composable
private fun Graphique(niveaux: List<Double>, heures: List<String>, resume: String, point: Dp) {
    val bleu = LocalJetons.current.pluie
    val carte = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 1f)
    val filet = MaterialTheme.colorScheme.outlineVariant
    val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val mesure = rememberTextMeasurer()
    val reperes = listOf(Intensite.FAIBLE, Intensite.MODEREE, Intensite.FORTE).map { mesure.measure(nom(it), style) }
    val libelles = heures.map { mesure.measure(it, style) }
    // La hauteur suit la taille du texte, sinon les repères se tassent les uns sur les autres.
    val hauteur = 80.dp + 60.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Canvas(Modifier.fillMaxWidth().height(hauteur).semantics { contentDescription = resume }) {
        val gauche = reperes.maxOf { it.size.width } + 12.dp.toPx()
        val bas = size.height - libelles.first().size.height - 8.dp.toPx()
        val haut = maxOf(8.dp.toPx(), reperes.last().size.height / 2f)
        val demi = libelles.maxOf { it.size.width } / 2f
        val debutX = maxOf(gauche, demi)
        val pasX = (size.width - debutX - demi) / (niveaux.size - 1)
        val uniteY = (bas - haut) / 3
        fun x(i: Int) = debutX + i * pasX
        fun y(v: Double) = bas - (v * uniteY).toFloat()

        reperes.forEachIndexed { i, texte ->
            val ligne = y(i + 1.0)
            drawLine(filet, Offset(gauche, ligne), Offset(size.width, ligne))
            drawText(texte, topLeft = Offset(0f, ligne - texte.size.height / 2))
        }
        val m = pentes(niveaux)
        val courbe = Path().apply {
            moveTo(x(0), y(niveaux[0]))
            for (i in 0 until niveaux.lastIndex) {
                cubicTo(
                    x(i) + pasX / 3, y(niveaux[i] + m[i] / 3),
                    x(i + 1) - pasX / 3, y(niveaux[i + 1] - m[i + 1] / 3),
                    x(i + 1), y(niveaux[i + 1]),
                )
            }
        }
        val aire = Path().apply {
            addPath(courbe)
            lineTo(x(niveaux.lastIndex), bas)
            lineTo(x(0), bas)
            close()
        }
        drawPath(aire, Brush.verticalGradient(listOf(bleu.copy(alpha = 0.45f), Color.Transparent), haut, bas))
        drawPath(courbe, bleu, style = Stroke(1.5.dp.toPx()))
        niveaux.forEachIndexed { i, niveau ->
            drawCircle(carte, point.toPx(), Offset(x(i), y(niveau)))
            drawCircle(bleu, point.toPx(), Offset(x(i), y(niveau)), style = Stroke(1.5.dp.toPx()))
        }
        // En grande police, une heure sur deux ou trois pour qu'elles ne se chevauchent pas.
        val saut = ceil((demi * 2 + 6.dp.toPx()) / pasX).toInt().coerceAtLeast(1)
        libelles.forEachIndexed { i, texte ->
            if (i % saut == 0) drawText(texte, topLeft = Offset(x(i) - texte.size.width / 2, size.height - texte.size.height))
        }
    }
}
