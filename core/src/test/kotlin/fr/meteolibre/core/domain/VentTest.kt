package fr.meteolibre.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VentTest {
    @Test fun seuilsDesRafales() {
        assertNull(niveauRafales(null))
        assertNull(niveauRafales(29.4))
        // Le seuil s'applique au nombre affiché, donc arrondi.
        assertEquals(Couleur.JAUNE, niveauRafales(29.5))
        assertEquals(Couleur.JAUNE, niveauRafales(49.4))
        assertEquals(Couleur.ORANGE, niveauRafales(49.5))
        assertEquals(Couleur.ORANGE, niveauRafales(79.4))
        assertEquals(Couleur.ROUGE, niveauRafales(79.5))
    }

    @Test fun huitDirections() {
        assertEquals(0, secteurVent(0))
        assertEquals(0, secteurVent(360))
        assertEquals(0, secteurVent(338))
        assertEquals(1, secteurVent(23))
        assertEquals(2, secteurVent(90))
        assertEquals(6, secteurVent(270))
    }
}
