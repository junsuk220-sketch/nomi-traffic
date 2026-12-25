package nomi.android.traffic.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NameGuardTest {

    @Test
    fun `station names and bus numbers stay after restore`() {
        val source = "The next stop is Gangnam. Bus 1500 arrives in 5 minutes. Use exit 2."
        val (guarded, held) = NameGuard.protect(source)
        assertTrue(held.contains("Gangnam"))
        assertTrue(held.any { it.contains("1500") })
        assertTrue(held.any { it.contains("2") || it.contains("exit 2") || it.contains("Exit 2") })
        val restored = NameGuard.restore(guarded, held)
        assertEquals(source, restored)
    }
}
