package fr.meteolibre.app.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import fr.meteolibre.app.R

/** Ouvre une adresse dans le navigateur ; sans navigateur, le dit au lieu de fermer l'application. */
@Composable
fun ouvreurDeLien(): (String) -> Unit {
    val liens = LocalUriHandler.current
    val contexte = LocalContext.current
    val absent = stringResource(R.string.lien_sans_navigateur)
    return { adresse ->
        runCatching { liens.openUri(adresse) }.onFailure { Toast.makeText(contexte, absent, Toast.LENGTH_LONG).show() }
    }
}
