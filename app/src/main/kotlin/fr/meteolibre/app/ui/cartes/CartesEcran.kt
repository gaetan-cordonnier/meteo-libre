package fr.meteolibre.app.ui.cartes

import fr.meteolibre.app.ui.Attente
import fr.meteolibre.app.ui.theme.LocalMonochrome
import org.maplibre.android.maps.MapLibreMapOptions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import fr.meteolibre.app.R
import fr.meteolibre.app.ui.degres
import fr.meteolibre.app.ui.dessin
import fr.meteolibre.app.ui.heure
import fr.meteolibre.app.ui.theme.marge
import fr.meteolibre.core.data.ImageRadar
import fr.meteolibre.core.data.SourceCartes
import fr.meteolibre.core.data.TempsVille
import fr.meteolibre.core.data.ZOOM_MAXIMAL_RADAR
import fr.meteolibre.core.data.urlSatellite
import fr.meteolibre.core.domain.Icone
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import fr.meteolibre.core.domain.temps
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.time.Instant
import java.time.ZoneId

private const val STYLE = "https://tiles.openfreemap.org/styles/liberty"

private val METROPOLE = LatLngBounds.from(51.2, 9.6, 41.3, -5.2)

private enum class Vue(val nom: Int, val zoom: Double) {
    RADAR(R.string.carte_radar, 6.0),
    SATELLITE(R.string.carte_satellite, 4.5),
    PREVISIONS(R.string.carte_previsions, 4.1),
}

private sealed interface Donnees {
    data object EnCours : Donnees
    data object Echec : Donnees
    data class Radar(val images: List<ImageRadar>) : Donnees
    data class Villes(val villes: List<TempsVille>) : Donnees
    data class Satellite(val instant: Instant) : Donnees
}

@Composable
fun CartesEcran(source: SourceCartes, lieu: Lieu?, modifier: Modifier = Modifier) {
    var vue by rememberSaveable { mutableStateOf(Vue.RADAR) }
    var essai by remember { mutableIntStateOf(0) }
    var donnees by remember { mutableStateOf<Donnees>(Donnees.EnCours) }
    LaunchedEffect(vue, essai) {
        donnees = Donnees.EnCours
        donnees = when (vue) {
            Vue.RADAR -> (source.radar() as? Resultat.Succes)?.valeur?.let { Donnees.Radar(it) } ?: Donnees.Echec
            Vue.PREVISIONS -> (source.villes() as? Resultat.Succes)?.valeur?.let { Donnees.Villes(it) } ?: Donnees.Echec
            Vue.SATELLITE -> (source.satellite() as? Resultat.Succes)?.valeur?.let { Donnees.Satellite(it) } ?: Donnees.Echec
        }
    }
    Column(modifier.fillMaxSize()) {
        // Passe à la ligne en grande police au lieu de couper le dernier libellé.
        FlowRow(Modifier.padding(horizontal = marge), Arrangement.spacedBy(8.dp)) {
            Vue.entries.forEach { FilterChip(it == vue, { vue = it }, { Text(stringResource(it.nom)) }) }
        }
        val radar = (donnees as? Donnees.Radar)?.images.orEmpty()
        // Le radar se lit dès l'ouverture, sauf si les animations du téléphone sont coupées.
        val contexte = LocalContext.current
        val animations = remember {
            Settings.Global.getFloat(contexte.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }
        var anime by remember(donnees) { mutableStateOf(animations && radar.size > 1) }
        var image by remember(donnees) { mutableIntStateOf(if (anime) 0 else radar.lastIndex.coerceAtLeast(0)) }
        val cycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(anime, radar) {
            if (!anime || radar.size < 2) return@LaunchedEffect
            // Rien ne tourne quand l'application n'est plus à l'écran.
            cycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    // L'image la plus récente reste plus longtemps avant que la boucle reprenne.
                    delay(if (image == radar.lastIndex) 2000L else 600L)
                    image = (image + 1) % radar.size
                }
            }
        }
        Carte(vue, donnees, image, lieu, Modifier.weight(1f).fillMaxWidth())
        Column(Modifier.padding(horizontal = marge, vertical = 4.dp)) {
            when (val d = donnees) {
                Donnees.EnCours -> Attente(stringResource(R.string.chargement_carte), Modifier.fillMaxWidth())
                Donnees.Echec -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.carte_indisponible), Modifier.weight(1f))
                    TextButton({ essai++ }) { Text(stringResource(R.string.reessayer)) }
                }
                is Donnees.Radar -> if (d.images.isEmpty()) {
                    Text(stringResource(R.string.radar_vide))
                } else {
                    val curseur = stringResource(R.string.radar_curseur)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton({
                            // Relancée depuis la fin, la lecture repart du début sans attendre.
                            if (!anime && image == d.images.lastIndex) image = 0
                            anime = !anime
                        }) { Text(stringResource(if (anime) R.string.pause else R.string.lecture)) }
                        Text(
                            heure(d.images[image].instant, lieu?.fuseau ?: ZoneId.systemDefault()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Slider(
                            image.toFloat(), { image = it.toInt(); anime = false },
                            Modifier.weight(1f).padding(start = 12.dp).semantics { contentDescription = curseur },
                            valueRange = 0f..d.images.lastIndex.toFloat().coerceAtLeast(1f),
                        )
                    }
                }
                is Donnees.Satellite -> Text(
                    stringResource(R.string.satellite_heure, heure(d.instant, lieu?.fuseau ?: ZoneId.systemDefault())),
                    style = MaterialTheme.typography.titleMedium,
                )
                else -> Unit
            }
            Text(
                stringResource(
                    when (vue) {
                        Vue.RADAR -> R.string.attribution_radar
                        Vue.SATELLITE -> R.string.attribution_satellite
                        Vue.PREVISIONS -> R.string.attribution_previsions
                    },
                ),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun Carte(vue: Vue, donnees: Donnees, image: Int, lieu: Lieu?, modifier: Modifier) {
    val contexte = LocalContext.current
    val cycle = LocalLifecycleOwner.current.lifecycle
    val monochrome = LocalMonochrome.current
    val vueCarte = remember {
        MapLibre.getInstance(contexte)
        // En noir et blanc, la carte doit être une texture : une surface à part échapperait au filtre.
        MapView(contexte, MapLibreMapOptions.createFromAttributes(contexte).textureMode(monochrome)).apply { onCreate(null) }
    }
    var carte by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    DisposableEffect(vueCarte) {
        val observateur = LifecycleEventObserver { _, evenement ->
            when (evenement) {
                Lifecycle.Event.ON_START -> vueCarte.onStart()
                Lifecycle.Event.ON_RESUME -> vueCarte.onResume()
                Lifecycle.Event.ON_PAUSE -> vueCarte.onPause()
                Lifecycle.Event.ON_STOP -> vueCarte.onStop()
                else -> Unit
            }
        }
        cycle.addObserver(observateur)
        vueCarte.getMapAsync {
            // Le nord reste en haut : une carte tournée par mégarde est difficile à relire.
            it.uiSettings.isRotateGesturesEnabled = false
            carte = it
        }
        onDispose {
            cycle.removeObserver(observateur)
            vueCarte.onPause()
            vueCarte.onStop()
            vueCarte.onDestroy()
        }
    }
    LaunchedEffect(carte, lieu, vue) {
        // Les prévisions ne couvrent que la métropole ; radar et satellite servent aussi en voyage.
        val france = vue == Vue.PREVISIONS
        carte?.setMinZoomPreference(if (france) Vue.PREVISIONS.zoom else 0.0)
        carte?.setLatLngBoundsForCameraTarget(if (france) METROPOLE else null)
        carte?.cameraPosition = CameraPosition.Builder()
            // La carte des prévisions montre la France entière.
            .target(if (vue == Vue.PREVISIONS || lieu == null) LatLng(46.5, 2.2) else LatLng(lieu.latitude, lieu.longitude))
            .zoom(vue.zoom).build()
    }
    // Le style est rechargé quand les données changent : c'est la façon la plus sûre d'ôter les anciennes couches.
    LaunchedEffect(carte, donnees) {
        style = null
        carte?.setStyle(Style.Builder().fromUri(STYLE)) { nouveau ->
            when (donnees) {
                is Donnees.Radar -> donnees.images.forEachIndexed { i, r ->
                    ajouterTuiles(nouveau, "radar$i", r.tuiles, ZOOM_MAXIMAL_RADAR, opacite = 0f)
                }
                is Donnees.Satellite -> ajouterTuiles(nouveau, "satellite", urlSatellite(donnees.instant), 9, opacite = 1f)
                is Donnees.Villes -> ajouterVilles(contexte, nouveau, donnees.villes)
                else -> Unit
            }
            style = nouveau
        }
    }
    LaunchedEffect(style, image) {
        val nombre = (donnees as? Donnees.Radar)?.images?.size ?: return@LaunchedEffect
        repeat(nombre) { i ->
            style?.getLayer("radar$i")?.setProperties(PropertyFactory.rasterOpacity(if (i == image) 0.8f else 0f))
        }
    }
    val enonce = (donnees as? Donnees.Villes)?.villes?.filter { it.ville.rang == 0 }?.joinToString(". ") {
        "${it.ville.nom}, ${temps(it.codeMeteo, it.estJour).libelle}, ${degres(it.temperature)}"
    }
    AndroidView({ vueCarte }, if (enonce == null) modifier else modifier.semantics { contentDescription = enonce })
}

private fun ajouterTuiles(style: Style, id: String, tuiles: String, zoomMaximal: Int, opacite: Float) {
    val jeu = TileSet("2.2.0", tuiles).apply { maxZoom = zoomMaximal.toFloat() }
    style.addSource(RasterSource(id, jeu, 256))
    val couche = RasterLayer(id, id).withProperties(PropertyFactory.rasterOpacity(opacite))
    // Sous les frontières et les noms, pour savoir où l'on regarde.
    val repere = style.layers.firstOrNull { it.id.startsWith("boundary") }
    if (repere == null) style.addLayer(couche) else style.addLayerBelow(couche, repere.id)
}

private fun image(contexte: Context, icone: Icone): Bitmap {
    val cote = (32 * contexte.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(cote, cote, Bitmap.Config.ARGB_8888)
    val dessin = checkNotNull(contexte.getDrawable(icone.dessin()))
    dessin.setBounds(0, 0, cote, cote)
    dessin.draw(Canvas(bitmap))
    return bitmap
}

private fun ajouterVilles(contexte: Context, style: Style, villes: List<TempsVille>) {
    Icone.entries.forEach { style.addImage(it.name, image(contexte, it)) }
    // Les couches ajoutées en dernier se placent les premières : les grandes villes réservent leur place.
    coucheVilles(style, "moyennes", villes.filter { it.ville.rang == 2 }, toujours = false, zoomMinimal = 6.5f)
    coucheVilles(style, "autres", villes.filter { it.ville.rang == 1 }, toujours = false)
    coucheVilles(style, "villes", villes.filter { it.ville.rang == 0 }, toujours = true)
}

/** Sans [toujours], une ville ne s'affiche que si elle n'en touche aucune autre : zoomer en révèle. */
private fun coucheVilles(style: Style, id: String, villes: List<TempsVille>, toujours: Boolean, zoomMinimal: Float = 0f) {
    val points = villes.map { v ->
        Feature.fromGeometry(Point.fromLngLat(v.ville.longitude, v.ville.latitude)).apply {
            addStringProperty("icone", temps(v.codeMeteo, v.estJour).icone.name)
            addStringProperty("texte", "${v.ville.nom}\n${degres(v.temperature)}")
        }
    }
    style.addSource(GeoJsonSource(id, FeatureCollection.fromFeatures(points)))
    style.addLayer(
        SymbolLayer(id, id).withProperties(
            PropertyFactory.iconImage("{icone}"),
            PropertyFactory.iconSize(0.85f),
            PropertyFactory.iconAllowOverlap(toujours),
            PropertyFactory.textAllowOverlap(toujours),
            PropertyFactory.textField("{texte}"),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(12f),
            PropertyFactory.textOffset(arrayOf(0f, 2.3f)),
            PropertyFactory.textHaloColor("#FFFFFF"),
            PropertyFactory.textHaloWidth(1.5f),
        ).apply { minZoom = zoomMinimal },
    )
}
