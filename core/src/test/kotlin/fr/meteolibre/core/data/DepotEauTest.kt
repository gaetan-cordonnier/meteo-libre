package fr.meteolibre.core.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DepotEauTest {
    @get:Rule val dossier = TemporaryFolder()

    private val maintenant = Instant.parse("2026-12-23T12:00:00Z")

    private fun niveau(corps: String?, apres: Long = 0, latitude: Double = 50.62) = runBlocking {
        DepotEau(
            { _, _ -> ReponseHttp(200, corps ?: throw IOException()) },
            File(dossier.root, "eau"), Clock.fixed(maintenant.plusSeconds(apres), ZoneOffset.UTC),
        ).niveau(latitude, 3.14)
    }

    @Test fun niveauLePlusGraveEtAucuneRestriction() {
        assertEquals(Gravite.CRISE, niveau("""[{"niveauGravite":"vigilance"},{"niveauGravite":"crise"}]"""))
        assertNull(niveau("[]", latitude = 48.0))
    }

    @Test fun horsLigneLeCacheVautUneSemaineAuMemeEndroit() {
        niveau("""[{"niveauGravite":"alerte"}]""")
        assertEquals(Gravite.ALERTE, niveau(null, apres = 2 * 86400))
        assertNull(niveau(null, apres = 8 * 86400))
        assertNull(niveau(null, latitude = 48.0))
    }
}
