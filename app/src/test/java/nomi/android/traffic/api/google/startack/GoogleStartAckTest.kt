package nomi.android.traffic.api.google.startack

import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.voice.VoiceLang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.After
import org.junit.Before
import org.junit.Test

class GoogleStartAckTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleStartAck.resetForTest()
    }

    @After
    fun tearDown() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleStartAck.resetForTest()
    }

    @Test
    fun `speaks once when guidance becomes live`() {
        assertNull(GoogleStartAck.onScreen(live = false))
        assertEquals(GoogleLines.startAck(), GoogleStartAck.onScreen(live = true))
        assertNull(GoogleStartAck.onScreen(live = true))
    }

    @Test
    fun `does not speak again after a live flicker until reset`() {
        assertEquals(GoogleLines.startAck(), GoogleStartAck.onScreen(live = true))
        assertNull(GoogleStartAck.onScreen(live = false))
        assertNull(GoogleStartAck.onScreen(live = true))
        GoogleStartAck.reset()
        assertEquals(GoogleLines.startAck(), GoogleStartAck.onScreen(live = true))
    }

    @Test
    fun `english phone gets english ack`() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
        GoogleStartAck.resetForTest()
        assertEquals(
            "Transit voice alert. Guidance starting.",
            GoogleStartAck.onScreen(live = true),
        )
    }
}
