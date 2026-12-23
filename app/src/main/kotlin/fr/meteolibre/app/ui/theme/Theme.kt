package fr.meteolibre.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.meteolibre.core.domain.Couleur

private val clair = lightColorScheme(
    background = Color(0xFFF3F5F2), surface = Color(0xFFF3F5F2), surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFE6EBE8),
    onBackground = Color(0xFF12241F), onSurface = Color(0xFF12241F), onSurfaceVariant = Color(0xFF4F605B),
    primary = Color(0xFF0B6B5A), onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF0B6B5A),
    secondaryContainer = Color(0xFFE1EEE9), onSecondaryContainer = Color(0xFF12241F),
    outlineVariant = Color(0xFFDCE3DF),
)
private val sombre = darkColorScheme(
    background = Color(0xFF141F1C), surface = Color(0xFF141F1C), surfaceContainer = Color(0xFF1F2E29),
    surfaceContainerLow = Color(0xFF1F2E29), surfaceContainerHigh = Color(0xFF273833), surfaceContainerHighest = Color(0xFF30433D),
    onBackground = Color(0xFFEDF4F1), onSurface = Color(0xFFEDF4F1), onSurfaceVariant = Color(0xFFA9BBB5),
    primary = Color(0xFF6FD3BC), onPrimary = Color(0xFF141F1C),
    secondary = Color(0xFF6FD3BC),
    secondaryContainer = Color(0xFF2B4A42), onSecondaryContainer = Color(0xFFEDF4F1),
    outlineVariant = Color(0xFF364B45),
)

/** Jetons sans équivalent Material. */
data class Jetons(val bandeau: Color, val surBandeau: Color, val pluie: Color)

val LocalJetons = staticCompositionLocalOf { Jetons(Color(0xFF2F6558), Color.White, Color(0xFF1F6FB8)) }

fun Couleur.teinte(): Color = when (this) {
    Couleur.VERT -> Color(0xFF2E7A3C)
    Couleur.JAUNE -> Color(0xFFF6D445)
    Couleur.ORANGE -> Color(0xFFF28C28)
    Couleur.ROUGE -> Color(0xFFC8262C)
}

val marge = 16.dp
val espacement = 12.dp

@Composable
fun MeteoLibreTheme(foncé: Boolean = isSystemInDarkTheme(), contenu: @Composable () -> Unit) {
    val jetons = if (foncé) Jetons(Color(0xFF2F6055), Color.White, Color(0xFF74B8F0))
    else Jetons(Color(0xFF2F6558), Color.White, Color(0xFF1F6FB8))
    CompositionLocalProvider(LocalJetons provides jetons) {
        MaterialTheme(
            colorScheme = if (foncé) sombre else clair,
            shapes = Shapes(medium = RoundedCornerShape(18.dp)),
            content = contenu,
        )
    }
}
