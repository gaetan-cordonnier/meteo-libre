package fr.meteolibre.app.ui.vigilance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.theme.LocalJetons
import fr.meteolibre.app.ui.theme.LocalMonochrome
import fr.meteolibre.app.ui.theme.surTeinte
import fr.meteolibre.app.ui.theme.teinte
import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PeriodeVigilance
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Departement(val code: String, val nom: String, val trace: Path)

private val PARIS_ET_COURONNE = setOf("75", "92", "93", "94")

/** Carte de France aux couleurs de la vigilance, pour chacun des jours publiés. */
@Composable
internal fun CarteVigilance(periodes: List<PeriodeVigilance>, lieu: Lieu) {
    val contexte = LocalContext.current
    val departements by produceState(emptyList<Departement>()) {
        value = withContext(Dispatchers.Default) {
            contexte.assets.open("departements.txt").bufferedReader().useLines { lignes ->
                lignes.map { ligne ->
                    val (code, nom, trace) = ligne.split('|')
                    Departement(code, nom, PathParser().parsePathString(trace).toPath())
                }.toList()
            }
        }
    }
    var choisi by rememberSaveable { mutableIntStateOf(0) }
    val periode = periodes[choisi.coerceIn(periodes.indices)]
    if (departements.isEmpty() || periode.departements.isEmpty()) return
    val aujourdhui = LocalDate.now(lieu.fuseau)

    // Le détail lu à la place du dessin : les départements à partir du jaune, couleur par couleur.
    val description = mutableListOf(stringResource(R.string.carte_vigilance))
    Couleur.entries.reversed().forEach { couleur ->
        val noms = departements.filter { periode.departements[it.code] == couleur }.map { it.nom }
        if (couleur != Couleur.VERT && noms.isNotEmpty()) {
            description += stringResource(R.string.carte_vigilance_couleur, stringResource(nomCouleur(couleur)), noms.joinToString(", "))
        }
    }

    // Sans la couleur, la liste écrite double le dessin.
    val liste = LocalMonochrome.current || LocalJetons.current.contraste

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                periodes.forEachIndexed { i, p ->
                    val jour = p.debut.atZone(lieu.fuseau).toLocalDate()
                    val nom = when (jour) {
                        aujourdhui -> stringResource(R.string.onglet_aujourdhui)
                        aujourdhui.plusDays(1) -> stringResource(R.string.demain)
                        else -> dateLongue(jour)
                    }
                    FilterChip(p == periode, { choisi = i }, { Text(nom) })
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Trace(
                    departements.filter { it.code in PARIS_ET_COURONNE }, periode,
                    Modifier.width(56.dp).border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline)).padding(4.dp),
                )
                Text(stringResource(R.string.paris_couronne), style = MaterialTheme.typography.labelSmall)
            }
            val lu = if (liste) description.first() else description.joinToString(". ")
            Trace(departements, periode, Modifier.fillMaxWidth().semantics { contentDescription = lu })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Couleur.entries.forEach {
                    Text(
                        stringResource(nomCouleur(it)),
                        Modifier.background(it.teinte(), MaterialTheme.shapes.small).padding(horizontal = 10.dp, vertical = 4.dp),
                        color = it.surTeinte(), style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (liste) description.drop(1).forEach { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium) }
            Text(stringResource(R.string.attribution_contours), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Les [departements] ajustés à la largeur disponible. */
@Composable
private fun Trace(departements: List<Departement>, periode: PeriodeVigilance, modifier: Modifier) {
    val cadre = departements.map { it.trace.getBounds() }.reduce { a, b ->
        Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
    }
    Canvas(modifier.aspectRatio(cadre.width / cadre.height)) {
        val echelle = size.width / cadre.width
        withTransform({
            scale(echelle, echelle, Offset.Zero)
            translate(-cadre.left, -cadre.top)
        }) {
            departements.forEach {
                drawPath(it.trace, periode.departements[it.code]?.teinte() ?: Color.Gray)
                drawPath(it.trace, Color.White, style = Stroke(0.7.dp.toPx() / echelle))
            }
        }
    }
}
