package fr.meteolibre.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.meteolibre.app.position.Localisation
import fr.meteolibre.app.ui.Navigation
import fr.meteolibre.app.ui.Onglet
import fr.meteolibre.app.ui.accueil.AccueilEcran
import fr.meteolibre.app.ui.accueil.AccueilViewModel
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.accueil.EtatAccueil
import fr.meteolibre.app.ui.jours.JoursEcran
import fr.meteolibre.app.ui.theme.MeteoLibreTheme
import fr.meteolibre.app.ui.villes.Favori
import fr.meteolibre.app.ui.villes.LieuViewModel
import fr.meteolibre.app.ui.villes.Selection
import fr.meteolibre.app.ui.villes.TempsFavori
import fr.meteolibre.app.ui.villes.VillesEcran
import fr.meteolibre.app.ui.vigilance.VigilanceEcran
import fr.meteolibre.core.domain.modules
import fr.meteolibre.core.data.DepotPrevisions
import fr.meteolibre.core.data.Geocodage
import fr.meteolibre.core.data.HttpJdk
import fr.meteolibre.core.data.OpenMeteo
import fr.meteolibre.core.data.Villes
import fr.meteolibre.core.data.memeVille
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.LieuInitial
import fr.meteolibre.core.domain.RaisonSansPosition
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val http = HttpJdk()
        val depot = DepotPrevisions(OpenMeteo(http), File(filesDir, "previsions"))
        val geocodage = Geocodage(http)
        val localisation = Localisation(applicationContext, geocodage, getString(R.string.ma_position))
        val fichierVilles = File(filesDir, "villes.json")
        setContent {
            MeteoLibreTheme {
                Application(
                    viewModel { AccueilViewModel(depot::charger) },
                    viewModel { LieuViewModel(Villes(fichierVilles), geocodage, localisation::autorisee, localisation::lieuActuel) },
                    localisation,
                ) tempsFavori@{ lieu ->
                    val chargement = depot.charger(lieu)
                    val previsions = chargement.previsions ?: return@tempsFavori null
                    val limite = Instant.now().minus(Duration.ofHours(1))
                    val actuelle = previsions.heures.firstOrNull { it.instant > limite } ?: return@tempsFavori null
                    TempsFavori(actuelle, chargement.erreur?.let { heure(previsions.releve, previsions.lieu.fuseau) })
                }
            }
        }
    }
}

@Composable
private fun Application(
    accueil: AccueilViewModel,
    lieux: LieuViewModel,
    localisation: Localisation,
    tempsActuel: suspend (Lieu) -> TempsFavori?,
) {
    var onglet by rememberSaveable { mutableStateOf(Onglet.AUJOURDHUI) }
    var demandee by rememberSaveable { mutableStateOf(false) }
    val etat by accueil.etat.collectAsStateWithLifecycle()
    val selection by lieux.selection.collectAsStateWithLifecycle()
    val villes by lieux.etat.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { lieux.suivrePosition() }
    val activite = androidx.activity.compose.LocalActivity.current

    LaunchedEffect(Unit) {
        if (!demandee && !localisation.autorisee()) {
            demandee = true
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { lieux.premierPlan() }
    // Une rotation de l'écran n'est pas un retour au premier plan.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (activite?.isChangingConfigurations != true) lieux.arrierePlan() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { accueil.actualiser() }

    val lieu = selection.lieuAffiche()
    LaunchedEffect(lieu) { lieu?.let(accueil::afficher) }

    fun maPosition() {
        if (localisation.autorisee()) lieux.suivrePosition()
        else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        onglet = Onglet.AUJOURDHUI
    }

    val initial = (selection as? Selection.DePosition)?.initial
    // Heure locale rappelée quand elle diffère de celle du téléphone.
    val heureLocale = lieu?.fuseau?.takeIf { it.rules.getOffset(Instant.now()) != ZoneId.systemDefault().rules.getOffset(Instant.now()) }
        ?.let { stringResource(R.string.heure_locale, heure(Instant.now(), it)) }
    val provenance = when (initial) {
        is LieuInitial.Actuel -> stringResource(R.string.ma_position)
        is LieuInitial.Ancien -> stringResource(R.string.position_de, heure(initial.position.releve, initial.position.lieu.fuseau))
        else -> null
    }
    val sousTitre = listOfNotNull(provenance, heureLocale).joinToString(" · ").ifEmpty { null }
    Navigation(
        onglet, { onglet = it },
        titre = when (onglet) {
            Onglet.AUJOURDHUI -> lieu?.nom ?: stringResource(R.string.app_name)
            Onglet.JOURS -> lieu?.let { stringResource(R.string.jours_a, it.nom) } ?: stringResource(onglet.nom)
            else -> stringResource(onglet.nom)
        },
        sousTitre = sousTitre.takeIf { onglet == Onglet.AUJOURDHUI },
        actions = {
            if (onglet == Onglet.AUJOURDHUI && lieu != null) {
                Favori(villes.favoris.any { it.memeVille(lieu) }) { lieux.basculerFavori(lieu) }
            }
        },
    ) { modifier ->
        when (onglet) {
            Onglet.AUJOURDHUI -> when {
                lieu != null -> AccueilEcran(etat, { accueil.actualiser(forcer = true) }, modifier)
                initial is LieuInitial.Aucun -> SansLieu(initial.raison, ::maPosition, { onglet = Onglet.VILLES }, modifier)
                else -> Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.recherche_position))
                }
            }
            Onglet.JOURS -> when (val e = etat) {
                is EtatAccueil.Contenu -> JoursEcran(e.previsions, LocalDate.now(e.previsions.lieu.fuseau), modifier)
                else -> AccueilEcran(e, { accueil.actualiser(forcer = true) }, modifier)
            }
            Onglet.VIGILANCE -> if (lieu != null) VigilanceEcran(modules(lieu), modifier)
                else SansLieu(RaisonSansPosition.INDISPONIBLE, ::maPosition, { onglet = Onglet.VILLES }, modifier)
            Onglet.VILLES -> VillesEcran(
                villes, lieux, tempsActuel, ::maPosition,
                { lieux.choisir(it); onglet = Onglet.AUJOURDHUI }, modifier,
            )
            else -> Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(stringResource(R.string.bientot))
            }
        }
    }
}

@Composable
private fun SansLieu(raison: RaisonSansPosition, reessayer: () -> Unit, chercher: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(
            stringResource(
                if (raison == RaisonSansPosition.REFUSEE) R.string.position_refusee else R.string.position_indisponible,
            ),
        )
        TextButton(reessayer) { Text(stringResource(R.string.reessayer)) }
        TextButton(chercher) { Text(stringResource(R.string.chercher_ville)) }
    }
}
