package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.PositionDatee
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

private const val TAILLE_HISTORIQUE = 8

@Serializable
private data class LieuStocke(
    val nom: String,
    val latitude: Double,
    val longitude: Double,
    val pays: String,
    val departement: String? = null,
    val fuseau: String,
) {
    fun lieu() = Lieu(nom, latitude, longitude, pays, departement, ZoneId.of(fuseau))
}

private fun Lieu.stocke() = LieuStocke(nom, latitude, longitude, pays, departement, fuseau.id)

@Serializable
private data class Contenu(
    val favoris: List<LieuStocke> = emptyList(),
    val historique: List<LieuStocke> = emptyList(),
    val position: LieuStocke? = null,
    val positionRelevee: Long = 0,
)

/** Deux résultats de recherche désignent la même ville, même si leurs coordonnées diffèrent un peu. */
fun Lieu.memeVille(autre: Lieu) =
    nom == autre.nom && pays == autre.pays && departement == autre.departement && proche(autre, 0.2)

/** [ecart] en degrés. Des villes homonymes d'un même pays sont bien plus éloignées. */
fun Lieu.proche(autre: Lieu, ecart: Double) =
    abs(latitude - autre.latitude) < ecart && abs(longitude - autre.longitude) < ecart

/** Favoris, historique et dernière position, dans un seul petit fichier. */
class Villes(private val fichier: File) {
    private var contenu: Contenu = lire()

    val favoris: List<Lieu> get() = contenu.favoris.map { it.lieu() }
    val historique: List<Lieu> get() = contenu.historique.map { it.lieu() }
    val dernierePosition: PositionDatee?
        get() = contenu.position?.let { PositionDatee(it.lieu(), Instant.ofEpochMilli(contenu.positionRelevee)) }

    fun estFavori(lieu: Lieu) = favoris.any { it.memeVille(lieu) }

    fun basculerFavori(lieu: Lieu) = modifier(
        if (estFavori(lieu)) contenu.copy(favoris = contenu.favoris.filterNot { it.lieu().memeVille(lieu) })
        else contenu.copy(favoris = contenu.favoris + lieu.stocke()),
    )

    /** [decalage] : -1 monte le favori d'une place, +1 le descend. */
    fun deplacerFavori(lieu: Lieu, decalage: Int) {
        val i = favoris.indexOfFirst { it.memeVille(lieu) }
        val j = i + decalage
        if (i < 0 || j !in contenu.favoris.indices) return
        val liste = contenu.favoris.toMutableList()
        liste.add(j, liste.removeAt(i))
        modifier(contenu.copy(favoris = liste))
    }

    fun ajouterHistorique(lieu: Lieu) = modifier(
        contenu.copy(
            historique = (listOf(lieu.stocke()) + contenu.historique.filterNot { it.lieu().memeVille(lieu) }).take(TAILLE_HISTORIQUE),
        ),
    )

    fun retenirPosition(position: PositionDatee) =
        modifier(contenu.copy(position = position.lieu.stocke(), positionRelevee = position.releve.toEpochMilli()))

    private fun lire(): Contenu = try {
        Json.decodeFromString<Contenu>(fichier.readText())
    } catch (e: IOException) {
        Contenu()
    } catch (e: IllegalArgumentException) {
        Contenu()
    }

    private fun modifier(nouveau: Contenu) {
        contenu = nouveau
        try {
            fichier.parentFile?.mkdirs()
            val temporaire = File(fichier.path + ".tmp")
            temporaire.writeText(Json.encodeToString(nouveau))
            temporaire.renameTo(fichier)
        } catch (e: IOException) {
            // La liste reste valable pour la session en cours.
        }
    }
}
