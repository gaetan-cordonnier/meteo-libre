package fr.meteolibre.app

import fr.meteolibre.core.NOM_APPLICATION
import org.junit.Assert.assertEquals
import org.junit.Test

class AppTest {
    @Test fun utiliseLeModuleCore() = assertEquals("MétéoLibre", NOM_APPLICATION)
}
