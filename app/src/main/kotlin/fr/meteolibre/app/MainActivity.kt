package fr.meteolibre.app

import fr.meteolibre.app.ui.demandeDePosition
import fr.meteolibre.app.ui.Attente
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import fr.meteolibre.core.data.TailleTexte
import fr.meteolibre.app.ui.theme.LocalMonochrome
import android.Manifest
import android.os.Bundle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.res.painterResource
import fr.meteolibre.app.ui.reglages.EtatReglages
import fr.meteolibre.app.ui.reglages.ReglagesEcran
import fr.meteolibre.app.ui.reglages.ReglagesViewModel
import fr.meteolibre.app.ui.reglages.SourcesEcran
import fr.meteolibre.app.ui.unites
import fr.meteolibre.core.data.DepotEau
import fr.meteolibre.core.data.Theme
import androidx.activity.ComponentActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.meteolibre.app.notifications.planifier
import fr.meteolibre.app.position.Localisation
import fr.meteolibre.app.ui.EntreeMenu
import fr.meteolibre.app.ui.Navigation
import fr.meteolibre.app.ui.Onglet
import fr.meteolibre.app.ui.accueil.AccueilEcran
import fr.meteolibre.app.ui.accueil.AccueilViewModel
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.accueil.EtatAccueil
import fr.meteolibre.app.ui.cartes.CartesEcran
import fr.meteolibre.app.ui.theme.MeteoLibreTheme
import fr.meteolibre.app.ui.villes.Favori
import fr.meteolibre.app.ui.villes.LieuViewModel
import fr.meteolibre.app.ui.villes.Selection
import fr.meteolibre.app.ui.villes.TempsFavori
import fr.meteolibre.app.ui.villes.VillesEcran
import fr.meteolibre.app.ui.themes.CarteEau
import fr.meteolibre.app.ui.themes.EauEcran
import fr.meteolibre.app.ui.themes.ForetsEcran
import fr.meteolibre.app.ui.themes.MarineEcran
import fr.meteolibre.app.ui.themes.MontagneEcran
import fr.meteolibre.app.ui.vigilance.BandeauCle
import fr.meteolibre.app.ui.vigilance.BandeauVigilance
import fr.meteolibre.app.ui.vigilance.VigilanceEcran
import fr.meteolibre.app.ui.vigilance.VigilanceViewModel
import fr.meteolibre.core.domain.Tuile
import fr.meteolibre.core.domain.ordreTuiles
import fr.meteolibre.core.domain.modules
import fr.meteolibre.core.data.SourceCartes
import fr.meteolibre.core.data.SourceIss
import fr.meteolibre.app.ui.accueil.CarteIss
import fr.meteolibre.core.data.memeVille
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.LieuInitial
import fr.meteolibre.core.domain.RaisonSansPosition
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val conteneur = Conteneur(applicationContext)
        val depot = conteneur.previsions
        val geocodage = conteneur.geocodage
        val localisation = conteneur.localisation
        planifier(applicationContext, conteneur.reglages.lire(), remplacer = false)
        setContent {
            val reglages = viewModel {
                ReglagesViewModel(conteneur.reglages, conteneur.coffre) { planifier(applicationContext, it, remplacer = true) }
            }
            val etatReglages by reglages.etat.collectAsStateWithLifecycle()
            unites = etatReglages.reglages
            val sombre = when (etatReglages.reglages.theme) {
                Theme.SYSTEME -> isSystemInDarkTheme()
                Theme.CLAIR -> false
                Theme.SOMBRE -> true
            }
            // L'heure et la batterie doivent rester lisibles quel que soit le thème choisi.
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !sombre
                    isAppearanceLightNavigationBars = !sombre
                }
            }
            // Une couche sur toute la fenêtre : textes, icônes, photos et cartes passent en noir et blanc.
            val monochrome = etatReglages.reglages.monochrome
            LaunchedEffect(monochrome) {
                val gris = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) }
                window.decorView.setLayerType(if (monochrome) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE, gris)
            }
            val densite = LocalDensity.current
            val taille = etatReglages.reglages.tailleTexte
            // Au réglage normal, la densité d'Android est gardée telle quelle.
            val agrandie = if (taille == TailleTexte.NORMALE) densite else Density(densite.density, taille.echelle(densite.fontScale))
            CompositionLocalProvider(LocalDensity provides agrandie, LocalMonochrome provides monochrome) {
            MeteoLibreTheme(sombre, etatReglages.reglages.couleurClaire, etatReglages.reglages.couleurSombre, etatReglages.reglages.contraste) {
                var page by rememberSaveable { mutableStateOf<Page?>(null) }
                // « Sources et licences » ramène d'où l'on vient : le menu ou les paramètres.
                var depuisParametres by rememberSaveable { mutableStateOf(false) }
                // L'onglet et la permission déjà demandée survivent au passage par les paramètres.
                val memoire = rememberSaveableStateHolder()
                val lieux = viewModel {
                    val autorisee = { conteneur.reglages.lire().localisation && localisation.autorisee() }
                    LieuViewModel(conteneur.villes(), geocodage, autorisee, localisation::lieuActuel)
                }
                // Ici pour rester actifs aussi quand les paramètres sont affichés.
                LifecycleEventEffect(Lifecycle.Event.ON_START) { lieux.premierPlan() }
                // Une rotation de l'écran n'est pas un retour au premier plan.
                LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (!isChangingConfigurations) lieux.arrierePlan() }
                if (page != null) {
                    val retour = { page = if (page == Page.SOURCES && depuisParametres) Page.PARAMETRES else null }
                    BackHandler(onBack = retour)
                    val selection by lieux.selection.collectAsStateWithLifecycle()
                    Sous(page!!, retour) { modifier ->
                        val lieu = selection.lieuAffiche()
                        when (page!!) {
                            Page.PARAMETRES -> ReglagesEcran(
                                etatReglages, reglages, { depuisParametres = true; page = Page.SOURCES },
                                lieux::suivrePosition, modifier,
                            )
                            Page.SOURCES -> SourcesEcran(modifier)
                            Page.FORETS -> ForetsEcran(conteneur.forets, { page = Page.PARAMETRES }, modifier)
                            Page.EAU -> if (lieu != null) EauEcran(conteneur.eau, lieu, modifier)
                            Page.MONTAGNE -> MontagneEcran(conteneur.montagne, lieu, { page = Page.PARAMETRES }, modifier)
                            Page.MARINE -> if (lieu != null) MarineEcran(conteneur.mer, conteneur.marees, lieu, modifier)
                        }
                    }
                } else memoire.SaveableStateProvider("principal") { Application(
                    viewModel { AccueilViewModel(depot::charger) },
                    lieux,
                    localisation,
                    conteneur.cartes,
                    viewModel { VigilanceViewModel(conteneur.vigilances::charger) },
                    { depuisParametres = false; page = it },
                    etatReglages.reglages.localisation,
                    { reglages.modifier(etatReglages.reglages.copy(localisation = it)) },
                    etatReglages.expirationCle,
                    conteneur.niveauEau,
                    etatReglages.reglages.photos && !etatReglages.reglages.contraste,
                    etatReglages.reglages.saints,
                    ordreTuiles(etatReglages.reglages.tuiles),
                    conteneur.iss.takeIf { etatReglages.reglages.iss },
                ) tempsFavori@{ lieu ->
                    val chargement = depot.charger(lieu)
                    val previsions = chargement.previsions ?: return@tempsFavori null
                    val limite = Instant.now().minus(Duration.ofHours(1))
                    val actuelle = previsions.heures.firstOrNull { it.instant > limite } ?: return@tempsFavori null
                    TempsFavori(actuelle, chargement.erreur?.let { heure(previsions.releve, previsions.lieu.fuseau) })
                } }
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
    cartes: SourceCartes,
    vigilance: VigilanceViewModel,
    ouvrir: (Page) -> Unit,
    localisationActive: Boolean,
    garderLocalisation: (Boolean) -> Unit,
    expirationCle: Instant?,
    niveauEau: DepotEau,
    photos: Boolean,
    saints: Boolean,
    ordre: List<Tuile>,
    iss: SourceIss?,
    tempsActuel: suspend (Lieu) -> TempsFavori?,
) {
    var onglet by rememberSaveable { mutableStateOf(Onglet.AUJOURDHUI) }
    var demandee by rememberSaveable { mutableStateOf(false) }
    val etat by accueil.etat.collectAsStateWithLifecycle()
    val selection by lieux.selection.collectAsStateWithLifecycle()
    val villes by lieux.etat.collectAsStateWithLifecycle()
    val premiere = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { accordee ->
        // Refusée : on la coupe, et elle ne sera plus demandée sans un geste.
        if (!accordee) garderLocalisation(false)
        lieux.suivrePosition()
    }
    val demander = demandeDePosition { voulue -> garderLocalisation(voulue); lieux.suivrePosition() }

    LaunchedEffect(Unit) {
        if (!demandee && localisationActive && !localisation.autorisee()) {
            demandee = true
            premiere.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    // Depuis un autre onglet, le retour ramène à l'accueil au lieu de quitter.
    BackHandler(onglet != Onglet.AUJOURDHUI) { onglet = Onglet.AUJOURDHUI }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { accueil.actualiser() }

    val lieu = selection.lieuAffiche()
    LaunchedEffect(lieu) { lieu?.let(accueil::afficher) }
    val etatVigilance by vigilance.etat.collectAsStateWithLifecycle()
    LaunchedEffect(lieu) { vigilance.afficher(lieu) }
    // Au retour des paramètres ou de l'arrière-plan : la clé ou la carte ont pu changer.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vigilance.afficher(lieu) }

    fun maPosition() {
        if (localisationActive && localisation.autorisee()) lieux.suivrePosition()
        else demander()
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
            else -> stringResource(onglet.nom)
        },
        sousTitre = sousTitre.takeIf { onglet == Onglet.AUJOURDHUI },
        actions = {
            if (onglet == Onglet.AUJOURDHUI && lieu != null) {
                Favori(villes.favoris.any { it.memeVille(lieu) }) { lieux.basculerFavori(lieu) }
            }
        },
        entrees = buildList {
            // Services propres à la France : masqués ailleurs.
            if (lieu != null) {
                val france = modules(lieu).servicesFrancais
                Page.entries.filter { it == Page.MARINE || (france && it.france) }.forEach { add(EntreeMenu(it.titre, it.icone) { ouvrir(it) }) }
            }
            listOf(Page.PARAMETRES, Page.SOURCES).forEach {
                add(EntreeMenu(it.titre, it.icone, enBas = it == Page.SOURCES) { ouvrir(it) })
            }
        },
    ) { modifier ->
        when (onglet) {
            Onglet.AUJOURDHUI -> when {
                lieu != null -> AccueilEcran(
                    etat, { accueil.actualiser(forcer = true); vigilance.afficher(lieu, forcer = true) }, modifier,
                    eau = {
                        if (modules(lieu).servicesFrancais) CarteEau(niveauEau, lieu, { ouvrir(Page.EAU) })
                    },
                    enTete = {
                        BandeauCle(expirationCle, etatVigilance, { ouvrir(Page.PARAMETRES) })
                        BandeauVigilance(etatVigilance, { onglet = Onglet.VIGILANCE })
                    },
                    iss = { iss?.let { CarteIss(it, lieu) } },
                    photos = photos,
                    saints = saints,
                    ordre = ordre,
                )
                initial is LieuInitial.Aucun -> SansLieu(initial.raison, ::maPosition, { onglet = Onglet.VILLES }, modifier)
                else -> Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    Attente(stringResource(R.string.recherche_position))
                }
            }
            Onglet.CARTES -> CartesEcran(cartes, lieu, modifier)
            Onglet.VIGILANCE -> if (lieu != null) VigilanceEcran(
                    etatVigilance, lieu, modules(lieu), { ouvrir(Page.PARAMETRES) },
                    { vigilance.afficher(lieu, forcer = true) }, modifier,
                )
                else SansLieu(RaisonSansPosition.INDISPONIBLE, ::maPosition, { onglet = Onglet.VILLES }, modifier)
            Onglet.VILLES -> VillesEcran(
                villes, lieux, tempsActuel, ::maPosition,
                { lieux.choisir(it); onglet = Onglet.AUJOURDHUI }, modifier,
            )
        }
    }
}

private enum class Page(
    @StringRes val titre: Int,
    @DrawableRes val icone: Int,
    val france: Boolean = false,
    @DrawableRes val illustration: Int? = null,
) {
    EAU(R.string.eau, R.drawable.ic_goutte, true, R.drawable.ic_page_eau),
    MONTAGNE(R.string.montagne, R.drawable.ic_menu_montagne, true, R.drawable.ic_page_montagne),
    MARINE(R.string.marine, R.drawable.ic_menu_mer, illustration = R.drawable.ic_page_mer),
    FORETS(R.string.forets, R.drawable.ic_menu_foret, true, R.drawable.ic_page_foret),
    PARAMETRES(R.string.parametres, R.drawable.ic_menu_parametres, illustration = R.drawable.ic_page_parametres), SOURCES(R.string.sources_licences, R.drawable.ic_menu_sources),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sous(page: Page, retour: () -> Unit, contenu: @Composable (Modifier) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(page.titre)) },
                // Décorative : le titre dit déjà de quoi il s'agit.
                actions = {
                    page.illustration?.let { Image(painterResource(it), null, Modifier.padding(end = 12.dp).size(64.dp, 37.dp)) }
                },
                navigationIcon = {
                    IconButton(retour) {
                        Icon(painterResource(R.drawable.ic_retour), stringResource(R.string.retour))
                    }
                },
            )
        },
    ) { marges -> contenu(Modifier.padding(marges)) }
}

@Composable
private fun SansLieu(raison: RaisonSansPosition, reessayer: () -> Unit, chercher: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(
            stringResource(
                if (raison == RaisonSansPosition.REFUSEE) R.string.position_refusee else R.string.position_indisponible,
            ),
        )
        TextButton(reessayer) {
            Text(stringResource(if (raison == RaisonSansPosition.REFUSEE) R.string.activer_localisation else R.string.reessayer))
        }
        TextButton(chercher) { Text(stringResource(R.string.chercher_ville)) }
    }
}
