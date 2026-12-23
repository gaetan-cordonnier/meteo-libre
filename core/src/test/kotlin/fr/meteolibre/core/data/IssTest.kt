package fr.meteolibre.core.data

import fr.meteolibre.core.domain.Resultat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class IssTest {
    private fun point(t: Long, latitude: Double) =
        """{"latitude":$latitude,"longitude":-80.99,"altitude":415.5,"velocity":27607.8,"visibility":"eclipsed","timestamp":$t,"id":25544}"""

    private fun passage(corps: String) = runBlocking {
        SourceIss({ _, _ -> ReponseHttp(200, corps) }, Clock.fixed(Instant.ofEpochSecond(1000), ZoneOffset.UTC)).passage()
    }

    @Test fun laPositionPresenteEstCelleDeLInstant() {
        val p = (passage("[${point(1600, 8.0)},${point(1000, 36.8)},${point(400, 51.0)}]") as Resultat.Succes).valeur
        assertEquals(36.8, p.actuel.latitude, 0.001)
        assertEquals(listOf(400L, 1000L, 1600L), p.trace.map { it.timestamp })
        assertTrue(!p.actuel.auSoleil)
    }

    @Test fun reponseVideEstUnEchec() = assertTrue(passage("[]") is Resultat.Echec)

    @Test fun distanceLilleBrest() {
        val brest = PointIss(48.39, -4.49, 0.0, 0.0, "daylight", 0)
        assertEquals(600.0, distanceAuSol(50.63, 3.06, brest), 30.0)
    }
}
