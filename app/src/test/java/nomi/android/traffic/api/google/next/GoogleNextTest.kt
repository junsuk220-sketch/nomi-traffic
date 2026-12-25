package nomi.android.traffic.api.google.next

import nomi.android.traffic.voice.VoiceLang

import nomi.android.traffic.api.google.read.GoogleStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Calendar

class GoogleNextTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleNext.resetForTest()
    }

    private fun at(hour: Int, minute: Int) = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `speaks the later 기타 clock once on wait`() {
        val now = at(17, 34)
        GoogleNext.onScreen(
            listOf(
                "\u200b7727\u200b",
                "오후 5:43에 출발",
                "기타: 오후 5:52(실시간)",
            ),
            live = true,
            nowMillis = now,
        )
        val wait = GoogleStep.Wait("7727", "일산동구청", "오후 5:43", null)
        assertEquals("다음 버스는 18분 후입니다.", GoogleNext.onStep(wait, now))
        assertNull(GoogleNext.onStep(wait, now))
    }
}
