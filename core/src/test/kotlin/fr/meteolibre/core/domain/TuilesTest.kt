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
    fun `monter et descendre échangent deux voisines, sans sortir de la liste`() {
        val origine = ordreTuiles(emptyList())

        assertEquals(listOf("QUINZAINE", "HEURES"), deplacer(origine, Tuile.QUINZAINE, -1).take(2))
        assertEquals(listOf("QUINZAINE", "HEURES"), deplacer(origine, Tuile.HEURES, 1).take(2))
        assertEquals(origine.map { it.name }, deplacer(origine, origine.first(), -1))
        assertEquals(origine.map { it.name }, deplacer(origine, origine.last(), 1))
    }
}
