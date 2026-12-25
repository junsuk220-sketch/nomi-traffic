package nomi.android.traffic.api.google.prepare

import nomi.android.traffic.voice.VoiceLang

import nomi.android.traffic.api.google.read.GoogleStepReader
import nomi.android.traffic.api.google.ride.GoogleRide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Count 2 is the stop before 전역. This cell stays silent; ride says get off next. */
class GooglePrepareTest {

    private val arrive = "오후 9:53 도착"

    private fun alight(text: String) =
        GoogleStepReader.read("저동초교삼거리에서 하차", text, arrive)!!

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GooglePrepare.resetForTest()
        GoogleRide.resetForTest()
    }

    @Test
    fun `two stops stays silent`() {
        assertNull(GooglePrepare.onStep(alight("정류장 4개 · 3분 · 999(으)로 환승 · 오후 8:56")))
        assertNull(GooglePrepare.onStep(alight("정류장 3개 · 3분 · 999(으)로 환승 · 오후 8:56")))
        assertNull(GooglePrepare.onStep(alight("정류장 2개 · 2분 · 999(으)로 환승 · 오후 8:56")))
        assertNull(GooglePrepare.onStep(alight("정류장 2개 · 1분 · 999(으)로 환승 · 오후 8:56")))
    }

    @Test
    fun `next stop wording stays silent`() {
        assertNull(GooglePrepare.onStep(alight("다음 경유지 · 1분 · 999(으)로 환승 · 오후 8:56")))
    }

    @Test
    fun `ride count stays silent`() {
        val ride = GoogleStepReader.read("신원상가앞까지 이동", "정류장 37개 · 49분", "오후 9:27 도착")!!
        assertNull(GooglePrepare.onStep(ride))
    }

    @Test
    fun `ride cell still speaks its own count`() {
        val two = alight("정류장 2개 · 2분 · 999(으)로 환승 · 오후 8:56")
        assertNull(GooglePrepare.onStep(two))
        assertNull(GoogleRide.onStep(two))
        val ride = GoogleStepReader.read("신원상가앞까지 이동", "정류장 37개 · 49분", "오후 9:27 도착")!!
        assertEquals("신원상가앞까지 정류장 37개, 49분 남았습니다.", GoogleRide.onStep(ride))
    }

    @Test
    fun `trip end stays silent`() {
        val two = alight("정류장 2개 · 2분 · 999(으)로 환승 · 오후 8:56")
        assertNull(GooglePrepare.onStep(two))
        GooglePrepare.reset()
        assertNull(GooglePrepare.onStep(two))
    }

    @Test
    fun `subway count two stays silent`() {
        val step = GoogleStepReader.read("합정역에서 하차", "역 2개 · 3분", arrive)!!
        assertNull(GooglePrepare.onStep(step))
    }
}
