package fr.meteolibre.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.meteolibre.app.R
import kotlinx.coroutines.launch

enum class Onglet(@StringRes val nom: Int, @DrawableRes val icone: Int) {
    AUJOURDHUI(R.string.onglet_aujourdhui, R.drawable.ic_aujourdhui),
    JOURS(R.string.onglet_jours, R.drawable.ic_jours),
    CARTES(R.string.onglet_cartes, R.drawable.ic_cartes),
    VIGILANCE(R.string.onglet_vigilance, R.drawable.ic_vigilance),
    VILLES(R.string.onglet_villes, R.drawable.ic_villes),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Navigation(
    onglet: Onglet,
    changer: (Onglet) -> Unit,
    titre: String,
    sousTitre: String?,
    actions: @Composable () -> Unit,
    entrees: List<Pair<Int, () -> Unit>>,
    contenu: @Composable (Modifier) -> Unit,
) {
    val tiroir = rememberDrawerState(DrawerValue.Closed)
    val portee = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = tiroir,
        gesturesEnabled = tiroir.isOpen,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.padding(12.dp)) {
                    entrees.forEach { (nom, ouvrir) ->
                        NavigationDrawerItem(
                            label = { Text(stringResource(nom)) }, selected = false,
                            // Fermé avant de changer de page, sinon il est restauré ouvert au retour.
                            onClick = { portee.launch { tiroir.snapTo(DrawerValue.Closed); ouvrir() } },
                        )
                    }
                    Text(stringResource(R.string.a_propos), Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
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
                    actions = { actions() },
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
