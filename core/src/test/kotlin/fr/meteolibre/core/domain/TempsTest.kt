package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TempsTest {
    private val documentes = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 97, 99)

    @Test fun chaqueCodeDocumenteEstTraduit() {
        for (code in documentes) for (jour in listOf(true, false)) {
            assertNotEquals("code $code", Icone.INCONNU, temps(code, jour).icone)
        }
    }

    @Test fun jourEtNuit() {
        assertEquals(Temps("Ensoleillé", Icone.SOLEIL), temps(0, true))
        assertEquals(Temps("Ciel dégagé", Icone.NUIT), temps(0, false))
        assertEquals(Icone.NUIT_NUAGEUSE, temps(2, false).icone)
    }

    @Test fun codeInconnuOuAbsent() {
        assertEquals(Icone.INCONNU, temps(42).icone)
        assertEquals(Icone.INCONNU, temps(null).icone)
    }
}
