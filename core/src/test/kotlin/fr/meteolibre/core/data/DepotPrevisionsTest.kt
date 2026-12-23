package fr.meteolibre.core.data

import fr.meteolibre.core.domain.ErreurSource
import fr.meteolibre.core.domain.Lieu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class DepotPrevisionsTest {
    @get:Rule val dossier = TemporaryFolder()

    private val lille = Lieu("Lille", 50.63, 3.06, "FR", "59", ZoneId.of("Europe/Paris"))
    private val debut = Instant.parse("2026-12-23T11:00:00Z")
    private var maintenant = debut
    private var horsLigne = false
    private var appels = 0

    private val horloge = object : Clock() {
        override fun instant() = maintenant
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = this
    }
    private val corps = javaClass.getResource("/openmeteo/lille.json")!!.readText()
    private val source = OpenMeteo({ _, _ ->
        appels++
        if (horsLigne) throw IOException()
        ReponseHttp(200, corps)
    }, horloge)

    private fun charger(forcer: Boolean = false) =
        runBlocking { DepotPrevisions(source, dossier.root, horloge).charger(lille, forcer) }

    @Test fun cacheServiPendantTrenteMinutes() {
        charger()
        maintenant = debut.plusSeconds(29 * 60)
        assertEquals(debut, charger().previsions!!.releve)
        assertEquals(1, appels)
        maintenant = debut.plusSeconds(31 * 60)
        assertEquals(maintenant, charger().previsions!!.releve)
        assertEquals(2, appels)
    }

    @Test fun actualisationForcee() {
        charger()
        charger(forcer = true)
        assertEquals(2, appels)
    }

    @Test fun sansReseauLeCacheGardeSonHeure() {
        charger()
        horsLigne = true
        maintenant = debut.plusSeconds(3 * 3600)
        val r = charger()
        assertEquals(debut, r.previsions!!.releve)
        assertEquals(ErreurSource.Reseau, r.erreur)
    }

    @Test fun sansReseauNiCache() {
        horsLigne = true
        val r = charger()
        assertNull(r.previsions)
        assertEquals(ErreurSource.Reseau, r.erreur)
    }

    @Test fun cacheAbimeIgnore() {
        charger()
        dossier.root.listFiles()!!.single().writeText("illisible")
        assertEquals(2, run { charger(); appels })
    }
}
