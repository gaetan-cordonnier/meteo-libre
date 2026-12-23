package fr.meteolibre.app.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Pose la photo assets/fonds/[nom].jpg derrière [contenu] et rend les cartes légèrement transparentes.
 * Sans nom ou sans fichier, le thème habituel reste en place.
 */
@Composable
fun AvecFond(nom: String?, contenu: @Composable () -> Unit) {
    val ressources = LocalContext.current.assets
    val photo by produceState<ImageBitmap?>(null, nom) {
        value = nom?.let {
            withContext(Dispatchers.IO) {
                try {
                    ressources.open("fonds/$it.jpg").use(BitmapFactory::decodeStream)?.asImageBitmap()
                } catch (e: IOException) {
                    null
                }
            }
        }
    }
    val couleurs = MaterialTheme.colorScheme
    val jetons = LocalJetons.current
    val image = photo
    // La structure reste la même avec ou sans photo : l'écran garde son état quand elle apparaît.
    Box(Modifier.fillMaxSize().background(couleurs.background)) {
        if (image != null) {
            Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // Voile pour que les textes hors des cartes restent lisibles.
            Box(Modifier.fillMaxSize().background(couleurs.background.copy(alpha = 0.5f)))
        }
        CompositionLocalProvider(
            LocalContentColor provides couleurs.onBackground,
            LocalJetons provides if (image == null) jetons else jetons.copy(bandeau = jetons.bandeau.copy(alpha = 0.86f)),
        ) {
            MaterialTheme(
                colorScheme = if (image == null) couleurs else couleurs.copy(
                    background = Color.Transparent,
                    surface = Color.Transparent,
                    surfaceContainer = couleurs.surfaceContainer.copy(alpha = 0.84f),
                ),
                typography = MaterialTheme.typography,
                shapes = MaterialTheme.shapes,
                content = contenu,
            )
        }
    }
}
