package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TuilesTest {
    @Test
    fun `sans choix, l'ordre est celui d'origine`() {
        assertEquals(Tuile.entries.toList(), ordreTuiles(emptyList()))
    }

    @Test
    fun `un nom inconnu est ignoré et les tuiles absentes suivent`() {
        val ordre = ordreTuiles(listOf("ISS", "DISPARUE", "SOLEIL", "ISS"))

        assertEquals(listOf(Tuile.ISS, Tuile.SOLEIL), ordre.take(2))
        assertEquals(Tuile.entries.size, ordre.distinct().size)
        assertEquals(Tuile.entries.size, ordre.size)
    }

    @Test
    fun `une tuile déposée plus loin décale les autres, sans sortir de la liste`() {
        val origine = ordreTuiles(emptyList())

        assertEquals(listOf("QUINZAINE", "PLUIE", "HEURES", "EAU"), placer(origine, Tuile.HEURES, 2).take(4))
        assertEquals(listOf("SOLEIL", "HEURES", "QUINZAINE"), placer(origine, Tuile.SOLEIL, 0).take(3))
        assertEquals(origine.map { it.name }, placer(origine, origine.first(), -1))
        assertEquals("HEURES", placer(origine, Tuile.HEURES, 99).last())
    }
}
