package nomi.android.traffic.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test

class VoiceLangTest {

    @Before
    fun setUp() {
        VoiceLang.resetForTest()
    }

    @After
    fun tearDown() {
        VoiceLang.resetForTest()
    }

    @Test
    fun `forced english works without android context`() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
        assertTrue(VoiceLang.english())
    }

    @Test
    fun `forced korean works without android context`() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        assertFalse(VoiceLang.english())
    }
}
