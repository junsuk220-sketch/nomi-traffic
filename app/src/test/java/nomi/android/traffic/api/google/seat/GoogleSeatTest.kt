package nomi.android.traffic.api.google.seat

import nomi.android.traffic.voice.VoiceLang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class GoogleSeatTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleSeat.resetForTest()
    }

    @Test
    fun `maps google seat words to naver seat sentence`() {
        assertEquals(
            "버스 좌석은 여유입니다.",
            GoogleSeat.onScreen(listOf("7727", "좌석 여유 많음"), live = true),
        )
        assertNull(GoogleSeat.onScreen(listOf("7727", "좌석 여유 많음"), live = true))
    }

    @Test
    fun `survey checkboxes stay silent`() {
        assertNull(GoogleSeat.onScreen(listOf("혼잡함", "많이 혼잡하지 않음"), live = true))
    }
}
