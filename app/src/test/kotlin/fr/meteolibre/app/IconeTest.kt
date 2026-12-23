package fr.meteolibre.app

import fr.meteolibre.app.ui.dessin
import fr.meteolibre.core.domain.Icone
import org.junit.Assert.assertEquals
import org.junit.Test

class IconeTest {
    @Test fun chaqueIconeASonDessin() =
        assertEquals(Icone.entries.size, Icone.entries.map { it.dessin() }.toSet().size)
}
