package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Couleur
import fr.meteolibre.core.domain.ErreurSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class VigilanceTest {
    @get:Rule val dossier = TemporaryFolder()

    private val maintenant = Instant.parse("2026-12-23T11:00:00Z")
    private val carte = javaClass.getResource("/meteofrance/vigilance_carte.json")!!.readText()

    private fun depot(statut: Int = 200, corps: String? = carte, cle: String? = "jeton", heure: Instant = maintenant) =
        DepotVigilance(
            { _, entetes ->
                assertEquals("jeton", entetes["apikey"])
                ReponseHttp(statut, corps ?: throw IOException())
            },
            { cle }, File(dossier.root, "v"), Clock.fixed(heure, ZoneOffset.UTC),
        )

    private fun charger(d: DepotVigilance, departement: String = "59", forcer: Boolean = false) =
        runBlocking { d.charger(departement, forcer) }

    @Test fun carteReelleDuJourEtDuLendemain() {
        val v = charger(depot()).vigilance!!
        assertEquals(2, v.periodes.size)
        assertEquals(Instant.parse("2026-12-23T09:00:07Z"), v.releve)
        assertEquals(v.periodes[0].couleur, v.periodes[0].phenomenes.maxOf { it.couleur })
    }

    @Test fun littoralFusionneAvecSonDepartement() {
        fun domaine(id: String, type: Int, couleur: Int) =
            """{"domain_id":"$id","phenomenon_items":[{"phenomenon_id":"$type","phenomenon_max_color_id":$couleur}]}"""
        val corps = """{"product":{"update_time":"2026-12-23T09:00:00Z","periods":[{"begin_validity_time":"2026-12-23T09:00:00Z",
            "end_validity_time":"2026-12-23T23:00:00Z","timelaps":{"domain_ids":[${domaine("59", 1, 2)},${domaine("5910", 9, 3)}]}}]}}"""
        val periode = charger(depot(corps = corps)).vigilance!!.periodes.single()
        assertEquals(Couleur.ORANGE, periode.couleur)
        assertEquals(listOf(9, 1), periode.phenomenes.map { it.type })
    }

    @Test fun sansCle() {
        val r = charger(depot(cle = null))
        assertNull(r.vigilance)
        assertEquals(ErreurSource.Cle, r.erreur)
    }

    @Test fun cleRefuseeEtQuota() {
        assertEquals(ErreurSource.Cle, charger(depot(401, "")).erreur)
        assertEquals(ErreurSource.Quota, charger(depot(429, "")).erreur)
        assertEquals(ErreurSource.Format, charger(depot(corps = "{}")).erreur)
    }

    @Test fun horsLigneLeCacheResteTantQuIlEstValide() {
        charger(depot())
        val plusTard = charger(depot(corps = null, heure = maintenant.plusSeconds(3600)))
        assertNotNull(plusTard.vigilance)
        assertEquals(ErreurSource.Reseau, plusTard.erreur)
        // Trois jours après, une carte périmée ne doit pas passer pour la vigilance du jour.
        assertNull(charger(depot(corps = null, heure = maintenant.plusSeconds(3 * 86400))).vigilance)
    }

    @Test fun dateMalFormee() {
        val corps = carte.replace("2026-12-23T09:00:07Z", "hier")
        assertEquals(ErreurSource.Format, charger(depot(corps = corps)).erreur)
    }

    @Test fun lesPeriodesTermineesSontRetirees() {
        val v = charger(depot()).vigilance!!
        assertEquals(1, v.valideA(v.periodes[0].fin.plusSeconds(1))!!.periodes.size)
        assertNull(v.valideA(v.periodes.last().fin))
    }

    @Test fun departementAbsent() = assertNull(charger(depot(), "99").vigilance)

    @Test fun couleurDeChaqueDepartementPourLaCarte() {
        val carte = charger(depot()).vigilance!!.periodes[0].departements
        // Les 96 départements de métropole, sans le total national ni les bandes littorales.
        assertEquals(96, carte.size)
        assertEquals(Couleur.JAUNE, carte["64"])
        assertEquals(Couleur.VERT, carte["59"])
        assertNull(carte["FRA"])
        assertNull(carte["5910"])
    }
}
