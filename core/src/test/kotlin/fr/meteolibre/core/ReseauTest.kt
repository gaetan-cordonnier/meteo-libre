package fr.meteolibre.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Contrôle réseau : toute adresse écrite dans le code doit figurer dans docs/reference/api.md. */
class ReseauTest {
    private val sources = listOf(File("src/main/kotlin"), File("../app/src/main/kotlin"))

    private fun texte() = sources.flatMap { it.walk().filter { f -> f.extension == "kt" }.toList() }
        .joinToString("\n") { it.readText() }

    private fun autorises(): Set<String> {
        val section = File("../docs/reference/api.md").readText().substringAfter("## Domaines contactés")
            .substringBefore("Hors de cette liste")
        return Regex("`([a-z0-9.-]+\\.[a-z]+)`").findAll(section).map { it.groupValues[1] }.toSet()
    }

    @Test fun aucunDomaineNonDeclare() {
        // Les commentaires citent l'origine du code porté : ils ne sont pas contactés.
        val code = texte().lines().filterNot { it.trim().startsWith("*") || it.trim().startsWith("/*") || it.trim().startsWith("//") }
        val hotes = code.flatMap { Regex("https?://([A-Za-z0-9.-]+)").findAll(it).map { m -> m.groupValues[1] } }.toSet()
        assertTrue("sources introuvables", hotes.size > 5)
        assertEquals(emptySet<String>(), hotes - autorises())
    }

    @Test fun aucuneAdresseEnClair() = assertTrue("http://" !in texte())
}
