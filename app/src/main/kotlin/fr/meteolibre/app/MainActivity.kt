package fr.meteolibre.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.meteolibre.app.ui.Navigation
import fr.meteolibre.app.ui.accueil.AccueilEcran
import fr.meteolibre.app.ui.accueil.AccueilViewModel
import fr.meteolibre.app.ui.theme.MeteoLibreTheme
import fr.meteolibre.core.data.DepotPrevisions
import fr.meteolibre.core.data.HttpJdk
import fr.meteolibre.core.data.OpenMeteo
import fr.meteolibre.core.domain.Lieu
import java.io.File
import java.time.ZoneId

/** Lieu fixe en attendant la position (spec 09). */
private val LILLE = Lieu("Lille", 50.6292, 3.0573, "FR", "59", ZoneId.of("Europe/Paris"))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val depot = DepotPrevisions(OpenMeteo(HttpJdk()), File(filesDir, "previsions"))
        setContent {
            MeteoLibreTheme {
                val modele = viewModel { AccueilViewModel(LILLE, depot::charger) }
                val etat by modele.etat.collectAsStateWithLifecycle()
                LifecycleResumeEffect(modele) {
                    modele.actualiser()
                    onPauseOrDispose {}
                }
                Navigation(LILLE.nom) { modifier ->
                    AccueilEcran(etat, { modele.actualiser(forcer = true) }, modifier)
                }
            }
        }
    }
}
