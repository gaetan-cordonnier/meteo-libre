package fr.meteolibre.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.meteolibre.core.data.TeinteClaire
import fr.meteolibre.core.data.TeinteSombre
import fr.meteolibre.core.domain.Couleur

class Palette(val couleurs: ColorScheme, val bandeau: Color)

val TeinteClaire.palette: Palette get() = when (this) {
    TeinteClaire.BLEU -> Palette(lightColorScheme(
        background = Color(0xFFE3F0FD), surface = Color(0xFFE3F0FD), surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFD5E8FB),
        onBackground = Color(0xFF14202E), onSurface = Color(0xFF14202E), onSurfaceVariant = Color(0xFF4E5C6E),
        primary = Color(0xFF1565B0), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF1565B0),
        secondaryContainer = Color(0xFFC9E2FB), onSecondaryContainer = Color(0xFF14202E),
        outlineVariant = Color(0xFFC3DAF2),
    ), bandeau = Color(0xFF1F5C94))
    TeinteClaire.VERT -> Palette(lightColorScheme(
        background = Color(0xFFF3F5F2), surface = Color(0xFFF3F5F2), surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFE6EBE8),
        onBackground = Color(0xFF12241F), onSurface = Color(0xFF12241F), onSurfaceVariant = Color(0xFF4F605B),
        primary = Color(0xFF0B6B5A), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF0B6B5A),
        secondaryContainer = Color(0xFFE1EEE9), onSecondaryContainer = Color(0xFF12241F),
        outlineVariant = Color(0xFFDCE3DF),
    ), bandeau = Color(0xFF2F6558))
    TeinteClaire.ROSE -> Palette(lightColorScheme(
        background = Color(0xFFFBF2F5), surface = Color(0xFFFBF2F5), surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFF4E6EB),
        onBackground = Color(0xFF2E1820), onSurface = Color(0xFF2E1820), onSurfaceVariant = Color(0xFF6E5159),
        primary = Color(0xFFA63A63), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFFA63A63),
        secondaryContainer = Color(0xFFF8E0E8), onSecondaryContainer = Color(0xFF2E1820),
        outlineVariant = Color(0xFFEBDADF),
    ), bandeau = Color(0xFF8E4562))
    TeinteClaire.GRIS -> Palette(lightColorScheme(
        background = Color(0xFFF2F3F4), surface = Color(0xFFF2F3F4), surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFE7E9EB),
        onBackground = Color(0xFF1B1F23), onSurface = Color(0xFF1B1F23), onSurfaceVariant = Color(0xFF555C63),
        primary = Color(0xFF4A5560), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF4A5560),
        secondaryContainer = Color(0xFFE4E7EA), onSecondaryContainer = Color(0xFF1B1F23),
        outlineVariant = Color(0xFFDBDEE1),
    ), bandeau = Color(0xFF4F5963))
    TeinteClaire.MAUVE -> Palette(lightColorScheme(
        background = Color(0xFFF6F2F9), surface = Color(0xFFF6F2F9), surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFECE6F1),
        onBackground = Color(0xFF231A2D), onSurface = Color(0xFF231A2D), onSurfaceVariant = Color(0xFF62566D),
        primary = Color(0xFF70498F), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF70498F),
        secondaryContainer = Color(0xFFEDE2F5), onSecondaryContainer = Color(0xFF231A2D),
        outlineVariant = Color(0xFFE2DAE9),
    ), bandeau = Color(0xFF6A4F80))
}

val TeinteSombre.palette: Palette get() = when (this) {
    TeinteSombre.BLEU -> Palette(darkColorScheme(
        background = Color(0xFF1B2435), surface = Color(0xFF1B2435), surfaceContainer = Color(0xFF25314A),
        surfaceContainerLow = Color(0xFF25314A), surfaceContainerHigh = Color(0xFF2D3A55), surfaceContainerHighest = Color(0xFF364562),
        onBackground = Color(0xFFEDF2FA), onSurface = Color(0xFFEDF2FA), onSurfaceVariant = Color(0xFFB7C3D6),
        primary = Color(0xFF82B4F0), onPrimary = Color(0xFF1B2435),
        secondary = Color(0xFF82B4F0),
        secondaryContainer = Color(0xFF3A547F), onSecondaryContainer = Color(0xFFEDF2FA),
        outlineVariant = Color(0xFF435374),
    ), bandeau = Color(0xFF34507C))
    TeinteSombre.VERT -> Palette(darkColorScheme(
        background = Color(0xFF24322E), surface = Color(0xFF24322E), surfaceContainer = Color(0xFF2F403A),
        surfaceContainerLow = Color(0xFF2F403A), surfaceContainerHigh = Color(0xFF374943), surfaceContainerHighest = Color(0xFF40544D),
        onBackground = Color(0xFFEDF4F1), onSurface = Color(0xFFEDF4F1), onSurfaceVariant = Color(0xFFB9C9C4),
        primary = Color(0xFF6FD3BC), onPrimary = Color(0xFF24322E),
        secondary = Color(0xFF6FD3BC),
        secondaryContainer = Color(0xFF3C6156), onSecondaryContainer = Color(0xFFEDF4F1),
        outlineVariant = Color(0xFF4A6059),
    ), bandeau = Color(0xFF3A7266))
    TeinteSombre.MARRON -> Palette(darkColorScheme(
        background = Color(0xFF2E2521), surface = Color(0xFF2E2521), surfaceContainer = Color(0xFF3D312B),
        surfaceContainerLow = Color(0xFF3D312B), surfaceContainerHigh = Color(0xFF473933), surfaceContainerHighest = Color(0xFF51423A),
        onBackground = Color(0xFFF6EFEA), onSurface = Color(0xFFF6EFEA), onSurfaceVariant = Color(0xFFD0C0B6),
        primary = Color(0xFFE3AE85), onPrimary = Color(0xFF2E2521),
        secondary = Color(0xFFE3AE85),
        secondaryContainer = Color(0xFF6B4C3A), onSecondaryContainer = Color(0xFFF6EFEA),
        outlineVariant = Color(0xFF635047),
    ), bandeau = Color(0xFF7A5642))
    TeinteSombre.GRIS -> Palette(darkColorScheme(
        background = Color(0xFF212327), surface = Color(0xFF212327), surfaceContainer = Color(0xFF2E3136),
        surfaceContainerLow = Color(0xFF2E3136), surfaceContainerHigh = Color(0xFF373A40), surfaceContainerHighest = Color(0xFF40444B),
        onBackground = Color(0xFFF0F1F3), onSurface = Color(0xFFF0F1F3), onSurfaceVariant = Color(0xFFBFC3C9),
        primary = Color(0xFFB9C4D0), onPrimary = Color(0xFF212327),
        secondary = Color(0xFFB9C4D0),
        secondaryContainer = Color(0xFF4B525C), onSecondaryContainer = Color(0xFFF0F1F3),
        outlineVariant = Color(0xFF565B63),
    ), bandeau = Color(0xFF4C535D))
    TeinteSombre.VIOLET -> Palette(darkColorScheme(
        background = Color(0xFF281F38), surface = Color(0xFF281F38), surfaceContainer = Color(0xFF35294B),
        surfaceContainerLow = Color(0xFF35294B), surfaceContainerHigh = Color(0xFF3E3157), surfaceContainerHighest = Color(0xFF473963),
        onBackground = Color(0xFFF3EEFA), onSurface = Color(0xFFF3EEFA), onSurfaceVariant = Color(0xFFC8BCDA),
        primary = Color(0xFFBFA0F0), onPrimary = Color(0xFF281F38),
        secondary = Color(0xFFBFA0F0),
        secondaryContainer = Color(0xFF564282), onSecondaryContainer = Color(0xFFF3EEFA),
        outlineVariant = Color(0xFF5C4B7A),
    ), bandeau = Color(0xFF594388))
}

/** Jetons sans équivalent Material. */
data class Jetons(val bandeau: Color, val surBandeau: Color, val pluie: Color, val contraste: Boolean = false)

val LocalJetons = staticCompositionLocalOf { Jetons(Color(0xFF2C5580), Color.White, Color(0xFF1F6FB8)) }

fun Couleur.teinte(): Color = when (this) {
    Couleur.VERT -> Color(0xFF2E7A3C)
    Couleur.JAUNE -> Color(0xFFF6D445)
    Couleur.ORANGE -> Color(0xFFF28C28)
    Couleur.ROUGE -> Color(0xFFC8262C)
}

/** Jaune et orange sont clairs : texte sombre pour rester lisible. */
fun Couleur.surTeinte(): Color =
    if (this == Couleur.JAUNE || this == Couleur.ORANGE) Color(0xFF12241F) else Color.White

/** Les cartes géographiques changent de mode de rendu pour suivre le noir et blanc. */
val LocalMonochrome = staticCompositionLocalOf { false }

val marge = 16.dp
val espacement = 12.dp
/** Les cartes de l'accueil sont plus aérées, pour laisser voir le filigrane. */
val espacementAccueil = 20.dp

/** Contraste renforcé : noir et blanc francs, un seul accent. */
private val contrasteClair = Palette(lightColorScheme(
    background = Color.White, surface = Color.White, surfaceContainer = Color(0xFFEDEDED),
    surfaceContainerLow = Color(0xFFEDEDED), surfaceContainerHigh = Color(0xFFEDEDED), surfaceContainerHighest = Color(0xFFDDDDDD),
    onBackground = Color.Black, onSurface = Color.Black, onSurfaceVariant = Color.Black,
    primary = Color(0xFF00358F), onPrimary = Color.White,
    secondary = Color(0xFF00358F),
    secondaryContainer = Color(0xFFBBD2FF), onSecondaryContainer = Color.Black,
    outline = Color.Black, outlineVariant = Color(0xFFB8B8B8),
), bandeau = Color.Black)
private val contrasteSombre = Palette(darkColorScheme(
    background = Color.Black, surface = Color.Black, surfaceContainer = Color(0xFF1A1A1A),
    surfaceContainerLow = Color(0xFF1A1A1A), surfaceContainerHigh = Color(0xFF1A1A1A), surfaceContainerHighest = Color(0xFF2A2A2A),
    onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = Color.White,
    primary = Color(0xFFFFD84D), onPrimary = Color.Black,
    secondary = Color(0xFFFFD84D),
    secondaryContainer = Color(0xFF4A3D00), onSecondaryContainer = Color.White,
    outline = Color.White, outlineVariant = Color(0xFF6A6A6A),
), bandeau = Color(0xFF1A1A1A))

@Composable
fun MeteoLibreTheme(
    foncé: Boolean = isSystemInDarkTheme(),
    teinteClaire: TeinteClaire = TeinteClaire.BLEU,
    teinteSombre: TeinteSombre = TeinteSombre.BLEU,
    contraste: Boolean = false,
    contenu: @Composable () -> Unit,
) {
    val palette = when {
        contraste -> if (foncé) contrasteSombre else contrasteClair
        foncé -> teinteSombre.palette
        else -> teinteClaire.palette
    }
    val pluie = when {
        foncé -> if (contraste) Color(0xFF9CD0FF) else Color(0xFF74B8F0)
        else -> if (contraste) Color(0xFF00458A) else Color(0xFF1F6FB8)
    }
    CompositionLocalProvider(LocalJetons provides Jetons(palette.bandeau, Color.White, pluie, contraste)) {
        MaterialTheme(
            colorScheme = palette.couleurs,
            shapes = Shapes(medium = RoundedCornerShape(18.dp)),
            content = contenu,
        )
    }
}
