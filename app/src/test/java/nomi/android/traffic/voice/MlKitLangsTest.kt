package nomi.android.traffic.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MlKitLangsTest {

    @Test
    fun `korean and english do not need a pack`() {
        assertFalse(MlKitLangs.needsPack("ko"))
        assertFalse(MlKitLangs.needsPack("ko-KR"))
        assertFalse(MlKitLangs.needsPack("en"))
        assertFalse(MlKitLangs.needsPack("en-US"))
    }

    @Test
    fun `french spanish and chinese need a pack`() {
        assertTrue(MlKitLangs.needsPack("fr"))
        assertTrue(MlKitLangs.needsPack("fr-FR"))
        assertTrue(MlKitLangs.needsPack("es"))
        assertTrue(MlKitLangs.needsPack("zh-CN"))
    }

    @Test
    fun `unsupported language does not need a pack`() {
        assertFalse(MlKitLangs.needsPack("xx"))
        assertEquals("id", MlKitLangs.normalize("in"))
    }

    @Test
    fun `french download copy is already in french`() {
        val copy = LangPackCopy.lines("fr")
        assertTrue(copy.body.contains("français"))
        assertTrue(copy.download.contains("Télécharger"))
    }
}
