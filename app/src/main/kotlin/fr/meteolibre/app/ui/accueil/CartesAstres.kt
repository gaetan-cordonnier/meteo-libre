/*
 * Dessin repris de Horizon Card (https://github.com/rejuvenate/lovelace-horizon-card),
 * MIT License, Copyright (c) 2021 AitorDB, Copyright (c) 2023 rejuvenate/lovelace-horizon-card.
 */
package fr.meteolibre.app.ui.accueil

import androidx.compose.foundation.layout.FlowRow
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.ABSENT
import fr.meteolibre.app.ui.dateLongue
import fr.meteolibre.app.ui.heure
import fr.meteolibre.core.domain.LARGEUR_GRAPHE
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.RAYON_LUNE
import fr.meteolibre.core.domain.RAYON_SOLEIL
import fr.meteolibre.core.domain.fetesDu
import fr.meteolibre.core.domain.geometrieSoleil
import fr.meteolibre.core.domain.heuresSolaires
import fr.meteolibre.core.domain.lune
import fr.meteolibre.core.domain.phaseDuJour
import fr.meteolibre.core.domain.positionLune
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

private val NUIT = Color(0xFF393B78)
private val JOUR = Color(0xFF8EBEEB)
private val SOLEIL = Color(0xFFFACA5B)
private val LUNE = Color(0xFFF1E4C6)
private val OMBRE = Color(0xFF5F6B7A)

/** [eclairee] : part éclairée de 0 à 1 ; éclairée à droite en lune croissante. */
private fun DrawScope.lune(centre: Offset, rayon: Float, eclairee: Double, croissante: Boolean) {
    val disque = Rect(centre, rayon)
    val demiHauteur = (abs(0.5 - eclairee) * 2 * rayon).toFloat()
    val partie = Path().apply {
        arcTo(disque, 180f, 180f, false)
        arcTo(
            Rect(centre.x - rayon, centre.y - demiHauteur, centre.x + rayon, centre.y + demiHauteur),
            0f, if (eclairee > 0.5) 180f else -180f, false,
        )
        close()
    }
    drawCircle(OMBRE, rayon, centre)
    rotate(if (croissante) 90f else -90f, centre) { drawPath(partie, LUNE) }
    val tache = Color(0x29967846)
    drawCircle(tache, rayon / 3, centre + Offset(-rayon / 4, -rayon * 0.375f))
    drawCircle(tache, rayon / 4, centre + Offset(rayon * 0.375f, -rayon / 2))
    drawCircle(tache, rayon / 4, centre + Offset(-rayon / 4, rayon / 4))
    drawCircle(tache, rayon / 5, centre + Offset(rayon / 2, 0f))
    drawCircle(OMBRE, rayon, centre, style = Stroke(rayon / 20))
}

private fun Instant.heureDecimale(fuseau: ZoneId) = atZone(fuseau).let { it.hour + it.minute / 60.0 }

@Composable
private fun Instantane(@StringRes nom: Int, instant: Instant?, fuseau: ZoneId, grand: Boolean = false) =
    Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(nom), style = MaterialTheme.typography.bodySmall)
        Text(
            instant?.let { heure(it, fuseau) } ?: ABSENT,
            fontSize = if (grand) 22.sp else 15.sp, fontWeight = FontWeight.SemiBold,
        )
    }

@Composable
private fun CarteBlanche(contenu: @Composable () -> Unit) = Card(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) { contenu() }
}

@Composable
fun CarteSoleil(lieu: Lieu, maintenant: Instant) {
    val fuseau = lieu.fuseau
    val h = heuresSolaires(maintenant.atZone(fuseau).toLocalDate(), lieu.latitude, lieu.longitude, fuseau)
    CarteBlanche {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Instantane(R.string.lever, h.lever, fuseau, grand = true)
            Instantane(R.string.coucher, h.coucher, fuseau, grand = true)
        }
        // Pas de courbe quand le soleil ne se lève ou ne se couche pas.
        if (h.lever != null && h.coucher != null) {
            val position = positionLune(maintenant, lieu.latitude, lieu.longitude)
            val etat = lune(maintenant)
            val g = geometrieSoleil(
                h.lever!!.heureDecimale(fuseau), h.coucher!!.heureDecimale(fuseau), h.midi.heureDecimale(fuseau),
                maintenant.heureDecimale(fuseau), position.azimut, position.elevation,
            )
            val filet = MaterialTheme.colorScheme.outlineVariant
            val description = stringResource(R.string.graphe_soleil)
            val hauteur = g.bas - g.haut
            Canvas(
                Modifier.fillMaxWidth().aspectRatio((LARGEUR_GRAPHE / hauteur).toFloat())
                    .semantics { contentDescription = description },
            ) {
                val unite = (size.width / LARGEUR_GRAPHE).toFloat()
                scale(unite, Offset.Zero) {
                    translate(top = (-g.haut).toFloat()) {
                        val s = g.echelle.toFloat()
                        val horizon = g.horizon.toFloat()
                        val courbe = Path().apply {
                            moveTo(5f, 146 * s)
                            cubicTo(103.334f, 146 * s, 176.666f, 20 * s, 275f, 20 * s)
                            cubicTo(373.334f, 20 * s, 446.666f, 146 * s, 545f, 146 * s)
                        }
                        val dessus = Path().apply {
                            addPath(courbe)
                            lineTo(545f, 0f)
                            lineTo(0f, 0f)
                            close()
                        }
                        for (x in listOf(g.xLever, g.xCoucher)) {
                            drawLine(filet, Offset(x.toFloat(), g.haut.toFloat() + 3), Offset(x.toFloat(), 72f))
                        }
                        translate(top = g.decalage.toFloat()) {
                            drawPath(courbe, filet, style = Stroke(1.5f))
                            clipPath(dessus) {
                                drawRect(NUIT, Offset(5f, horizon), androidx.compose.ui.geometry.Size((g.soleilX - 5).toFloat().coerceAtLeast(0f), 150f - horizon))
                            }
                            clipPath(courbe) {
                                drawRect(JOUR, Offset(g.xLever.toFloat(), 0f), androidx.compose.ui.geometry.Size((g.soleilX - g.xLever).toFloat().coerceAtLeast(0f), horizon))
                            }
                            drawLine(filet, Offset(5f, horizon), Offset(545f, horizon), 1.5f)
                            drawCircle(SOLEIL, RAYON_SOLEIL.toFloat(), Offset(g.soleilX.toFloat(), g.soleilY.toFloat()))
                        }
                        lune(Offset(g.luneX.toFloat(), g.luneY.toFloat()), RAYON_LUNE.toFloat(), etat.eclairee, etat.cycle < 0.5)
                    }
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
            Instantane(R.string.aube, h.aube, fuseau)
            Instantane(R.string.midi_solaire, h.midi, fuseau)
            Instantane(R.string.crepuscule, h.crepuscule, fuseau)
        }
    }
}

@Composable
fun CarteEphemeride(lieu: Lieu, maintenant: Instant) {
    val date = maintenant.atZone(lieu.fuseau).toLocalDate()
    val etat = lune(maintenant)
    val phase = phaseDuJour(date, lieu.fuseau).libelle
    CarteBlanche {
        Text(stringResource(R.string.ephemeride), fontWeight = FontWeight.Bold)
        Text(dateLongue(date), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(phase, Modifier.weight(1f))
            Canvas(Modifier.size(44.dp).semantics { contentDescription = phase }) {
                lune(center, size.minDimension / 2, etat.eclairee, etat.cycle < 0.5)
            }
        }
    }
}

/** Les prénoms fêtés ce jour, en bas de l'accueil. */
@Composable
fun CarteSaints(lieu: Lieu, maintenant: Instant) {
    val date = maintenant.atZone(lieu.fuseau).toLocalDate()
    CarteBlanche {
        Text(stringResource(R.string.saints_ligne, fetesDu(date).joinToString(", ")))
    }
}
