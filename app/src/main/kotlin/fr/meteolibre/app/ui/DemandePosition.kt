package fr.meteolibre.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

private const val POSITION = Manifest.permission.ACCESS_COARSE_LOCATION

/**
 * Demande la position après un geste de la personne ; [voulue] dit s'il faut garder la localisation active.
 * Refusée pour de bon, Android n'affiche plus rien : on ouvre alors la fiche de l'application, où l'autoriser.
 */
@Composable
fun demandeDePosition(voulue: (Boolean) -> Unit): () -> Unit {
    val contexte = LocalContext.current
    val activite = LocalActivity.current
    var expliquable by remember { mutableStateOf(false) }
    fun expliquable() = activite?.shouldShowRequestPermissionRationale(POSITION) == true
    val lanceur = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { accordee ->
        // Ni avant ni après : Android n'a montré aucune fenêtre.
        val bloquee = !accordee && !expliquable && !expliquable()
        voulue(accordee || bloquee)
        if (bloquee) {
            contexte.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexte.packageName, null)),
            )
        }
    }
    return {
        expliquable = expliquable()
        lanceur.launch(POSITION)
    }
}
