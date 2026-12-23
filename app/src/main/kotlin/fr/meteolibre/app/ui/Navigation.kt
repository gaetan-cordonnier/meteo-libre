package fr.meteolibre.app.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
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
                Box(
                    Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(8.dp, 240.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                )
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
                NavigationBar {
                    Onglet.entries.forEach {
                        NavigationBarItem(
                            selected = it == onglet,
                            onClick = { changer(it) },
                            icon = { Icon(painterResource(it.icone), contentDescription = null) },
                            label = { Text(stringResource(it.nom)) },
                        )
                    }
                }
            },
        ) { marges -> contenu(Modifier.padding(marges)) }
    }
}
