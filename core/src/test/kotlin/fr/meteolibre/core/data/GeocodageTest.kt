package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Coordonnees
import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.ZoneId

class GeocodageTest {
    private fun fixture(nom: String) = javaClass.getResource("/lieux/$nom.json")!!.readText()

    private fun geocodage(france: String?, monde: String?) = Geocodage { url, _ ->
        val corps = (if ("geo.api.gouv.fr" in url) france else monde) ?: throw IOException()
        ReponseHttp(200, corps)
    }

    private fun chercher(g: Geocodage, texte: String = "lil") = runBlocking { g.chercher(texte) }
    private fun lieux(r: Resultat<List<Lieu>>) = (r as Resultat.Succes).valeur

    @Test fun communesPuisMonde() {
        val r = lieux(chercher(geocodage(fixture("communes"), fixture("monde"))))
        assertEquals("Lille", r.first().nom)
        assertEquals("59", r.first().departement)
        assertEquals(50.6311, r.first().latitude, 0.0001)
        val madrid = r.first { it.pays == "ES" }
        assertEquals(ZoneId.of("Europe/Madrid"), madrid.fuseau)
    }

    @Test fun listeVide() = assertEquals(emptyList<Lieu>(), lieux(chercher(geocodage("[]", """{"generationtime_ms":0.1}"""))))

    @Test fun moinsDeDeuxCaracteresSansRequete() =
        assertEquals(emptyList<Lieu>(), lieux(chercher(geocodage(null, null), " l ")))

    @Test fun doublonsEtCommunesDuMondeIgnores() {
        val doublon = """[{"nom":"Lille","centre":{"coordinates":[3.0,50.6]},"codeDepartement":"59"},
            {"nom":"Lille","centre":{"coordinates":[3.1,50.7]},"codeDepartement":"59"}]"""
        val monde = """{"results":[{"name":"Lille","latitude":50.6,"longitude":3.0,"country_code":"FR"}]}"""
        assertEquals(1, lieux(chercher(geocodage(doublon, monde))).size)
    }

    @Test fun homonymesEloignesConserves() {
        val monde = """{"results":[{"name":"Springfield","latitude":39.8,"longitude":-89.6,"country_code":"US"},
            {"name":"Springfield","latitude":37.2,"longitude":-93.3,"country_code":"US"}]}"""
        assertEquals(2, lieux(chercher(geocodage("[]", monde))).size)
    }

    @Test fun villesFrancaisesDeSecours() {
        val monde = """{"results":[{"name":"Lille","latitude":50.6,"longitude":3.0,"country_code":"FR"}]}"""
        assertEquals("FR", lieux(chercher(geocodage(null, monde))).single().pays)
    }

    @Test fun uneSourceEnPanne() {
        assertEquals("ES", lieux(chercher(geocodage(null, fixture("monde")))).first().pays)
        assertEquals(Resultat.Echec(ErreurSource.Reseau), chercher(geocodage(null, null)))
    }

    @Test fun communeDeLaPosition() {
        val position = Coordonnees(50.63, 3.06)
        val trouvee = runBlocking { geocodage(fixture("commune_position"), null).communeA(position) }
        val lieu = (trouvee as Resultat.Succes).valeur!!
        assertEquals("Lille", lieu.nom)
        assertEquals(50.63, lieu.latitude, 0.0)
        val ailleurs = runBlocking { geocodage("[]", null).communeA(position) }
        assertNull((ailleurs as Resultat.Succes).valeur)
    }
}
