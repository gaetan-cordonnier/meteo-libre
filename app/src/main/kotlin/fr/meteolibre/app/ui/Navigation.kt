package fr.meteolibre.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import kotlinx.coroutines.launch

enum class Onglet(@StringRes val nom: Int, @DrawableRes val icone: Int) {
    AUJOURDHUI(R.string.onglet_aujourdhui, R.drawable.ic_aujourdhui),
    CARTES(R.string.onglet_cartes, R.drawable.ic_cartes),
    VIGILANCE(R.string.onglet_vigilance, R.drawable.ic_vigilance),
    VILLES(R.string.onglet_villes, R.drawable.ic_villes),
}

class EntreeMenu(
    @StringRes val nom: Int,
    @DrawableRes val icone: Int,
    val enBas: Boolean = false,
    val ouvrir: () -> Unit,
)

@Composable
private fun Entree(entree: EntreeMenu, fermerPuis: (() -> Unit) -> Unit) = NavigationDrawerItem(
    label = { Text(stringResource(entree.nom)) }, selected = false,
    icon = { Icon(painterResource(entree.icone), contentDescription = null) },
    onClick = { fermerPuis(entree.ouvrir) },
)

/** Entrée secondaire : petite et grisée, avec une cible tactile de 48 dp. */
@Composable
private fun EntreeDiscrete(entree: EntreeMenu, fermerPuis: (() -> Unit) -> Unit) = Row(
    Modifier.fillMaxWidth().clickable { fermerPuis(entree.ouvrir) }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    val gris = MaterialTheme.colorScheme.onSurfaceVariant
    Icon(painterResource(entree.icone), contentDescription = null, Modifier.size(16.dp), tint = gris)
    Text(stringResource(entree.nom), style = MaterialTheme.typography.bodySmall, color = gris)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(
    onglet: Onglet,
    changer: (Onglet) -> Unit,
    titre: String,
    sousTitre: String?,
    actions: @Composable () -> Unit,
    entrees: List<EntreeMenu>,
    contenu: @Composable (Modifier) -> Unit,
) {
    val tiroir = rememberDrawerState(DrawerValue.Closed)
    val portee = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = tiroir,
        gesturesEnabled = tiroir.isOpen,
        drawerContent = {
            ModalDrawerSheet {
                Box(Modifier.fillMaxHeight()) {
                // Poignée décorative : elle indique que le menu se referme en glissant vers la gauche.
                PoigneeCreusee(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(14.dp, 240.dp))
                Column(Modifier.fillMaxHeight().padding(12.dp)) {
                    val fermerPuis: (() -> Unit) -> Unit = { action ->
                        // Fermé avant de changer de page, sinon il est restauré ouvert au retour.
                        portee.launch { tiroir.snapTo(DrawerValue.Closed); action() }
                    }
                    // Le haut défile en grande police, les sources restent en bas.
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        entrees.filterNot { it.enBas }.forEach { Entree(it, fermerPuis) }
                    }
                    entrees.filter { it.enBas }.forEach { EntreeDiscrete(it, fermerPuis) }
                    Text(
                        stringResource(R.string.a_propos), Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(titre)
                            sousTitre?.let {
                                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton({ portee.launch { tiroir.open() } }) {
                            Icon(painterResource(R.drawable.ic_menu), stringResource(R.string.menu))
                        }
                    },
                    actions = {
                        // La barre centre les actions sur tout le titre : remonter de la moitié du sous-titre
                        // les aligne sur le nom de la ville.
                        val decalage = if (sousTitre == null) 0.dp else {
                            with(LocalDensity.current) { MaterialTheme.typography.labelLarge.lineHeight.toDp() / 2 }
                        }
                        // 3 dp plus bas : à l'œil, le nom se centre sur ses minuscules.
                        Box(Modifier.offset(y = if (sousTitre == null) 0.dp else 3.dp - decalage)) { actions() }
                    },
                )
            },
            bottomBar = {
                // Quatre onglets côte à côte : au-delà de 1,3 les libellés se coupent en deux.
                val densite = LocalDensity.current
                val limitee = if (densite.fontScale <= 1.3f) densite else Density(densite.density, 1.3f)
                CompositionLocalProvider(LocalDensity provides limitee) {
                    // Teintée pour se détacher des cartes blanches, avec l'onglet ouvert sur une pastille pleine.
                    val couleurs = MaterialTheme.colorScheme
                    NavigationBar(containerColor = couleurs.surfaceContainerHighest) {
                        Onglet.entries.forEach {
                            NavigationBarItem(
                                selected = it == onglet,
                                onClick = { changer(it) },
                                icon = { Icon(painterResource(it.icone), contentDescription = null) },
                                label = { Text(stringResource(it.nom)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = couleurs.primary,
                                    selectedIconColor = couleurs.onPrimary,
                                    selectedTextColor = couleurs.onSurface,
                                    unselectedIconColor = couleurs.onSurface,
                                    unselectedTextColor = couleurs.onSurface,
                                ),
                            )
                        }
                    }
                }
            },
        ) { marges -> contenu(Modifier.padding(marges)) }
    }
}

/** Rainure en creux (neumorphisme) : ombre intérieure en haut à gauche, reflet en bas à droite. */
@Composable
private fun PoigneeCreusee(modifier: Modifier) {
    val menu = MaterialTheme.colorScheme.surfaceContainerLow
    val sombre = menu.luminance() < 0.5f
    val fond = lerp(menu, Color.Black, if (sombre) 0.22f else 0.08f)
    val ombre = Color.Black.copy(alpha = if (sombre) 0.2f else 0.07f)
    val reflet = Color.White.copy(alpha = if (sombre) 0.07f else 0.45f)
    Canvas(modifier) {
        val arrondi = CornerRadius(size.width / 2)
        val rainure = Path().apply { addRoundRect(RoundRect(size.toRect(), arrondi)) }
        drawPath(rainure, fond)
        clipPath(rainure) {
            // Des traits superposés et décalés donnent un bord flou, y compris avant Android 12.
            for (i in 1..4) {
                val d = i.dp.toPx() * 0.8f
                drawRoundRect(ombre, Offset(d / 2, d / 2), size, arrondi, style = Stroke(d))
                drawRoundRect(reflet, Offset(-d / 2, -d / 2), size, arrondi, style = Stroke(d))
            }
        }
    }
}
