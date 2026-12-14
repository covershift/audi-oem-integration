package io.github.covershift.audioem
import org.junit.Assert.assertEquals
import org.junit.Test
class FisTextTest {
    @Test fun accents() { assertEquals("MANA NINO", FisText.normalize("Maná Niño")) }
    @Test fun limits() { assertEquals("CORAZON", FisText.line("Corazón")) }
    @Test fun idle() { assertEquals("CARPLAY" to "", FisText.preview(true,false,"OLD","OLD")) }
    @Test fun disconnect() { assertEquals("" to "", FisText.preview(false,true,"OLD","OLD")) }
    @Test fun missing() { assertEquals("CARPLAY" to "", FisText.preview(true,true,null,null)) }
}
