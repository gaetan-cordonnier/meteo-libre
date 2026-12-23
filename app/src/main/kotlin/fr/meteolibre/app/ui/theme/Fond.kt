package fr.meteolibre.app.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** La photo assets/fonds/[nom].jpg ; null sans nom, sans fichier ou pendant la lecture. */
@Composable
fun photoFond(nom: String?): ImageBitmap? {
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
    return photo
}
