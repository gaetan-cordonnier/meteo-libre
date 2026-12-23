package fr.meteolibre.app

import android.content.Context
import fr.meteolibre.app.position.Localisation
import fr.meteolibre.app.stockage.Coffre
import fr.meteolibre.core.data.DepotEau
import fr.meteolibre.core.data.DepotPrevisions
import fr.meteolibre.core.data.DepotVigilance
import fr.meteolibre.core.data.EtatAlertes
import fr.meteolibre.core.data.Geocodage
import fr.meteolibre.core.data.HttpJdk
import fr.meteolibre.core.data.OpenMeteo
import fr.meteolibre.core.data.SourceCartes
import fr.meteolibre.core.data.SourceEau
import fr.meteolibre.core.data.SourceForets
import fr.meteolibre.core.data.SourceIss
import fr.meteolibre.core.data.SourceMarees
import fr.meteolibre.core.data.SourceMer
import fr.meteolibre.core.data.SourceMontagne
import fr.meteolibre.core.data.StockageReglages
import fr.meteolibre.core.data.Villes
import java.io.File

/** Dépendances partagées par l'écran et les tâches en arrière-plan. */
class Conteneur(contexte: Context) {
    private val application = contexte.applicationContext
    private val dossier = application.filesDir
    private val http = HttpJdk()

    val coffre = Coffre(application)
    val geocodage = Geocodage(http)
    val cartes = SourceCartes(http)
    val eau = SourceEau(http)
    val niveauEau = DepotEau(http, File(dossier, "eau"))
    val mer = SourceMer(http)
    val iss = SourceIss(http)
    val marees = SourceMarees(http, File(dossier, "ports_marees.json"))
    val montagne = SourceMontagne(http, coffre::lire, File(dossier, "massifs.geojson"))
    val forets = SourceForets(http, coffre::lire)
    val previsions = DepotPrevisions(OpenMeteo(http), File(dossier, "previsions"))
    val vigilances = DepotVigilance(http, coffre::lire, File(dossier, "vigilance"))
    val localisation = Localisation(application, geocodage, application.getString(R.string.ma_position))
    val reglages = StockageReglages(File(dossier, "reglages.json"))
    val alertes = EtatAlertes(File(dossier, "alertes.json"))

    /** Relu à chaque appel : l'écran et l'arrière-plan écrivent tous deux ce fichier. */
    fun villes() = Villes(File(dossier, "villes.json"))
}
