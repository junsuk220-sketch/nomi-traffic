package nomi.android.traffic.api.google.alight

import nomi.android.traffic.voice.EnglishSpeech
import nomi.android.traffic.voice.VoiceLang

import nomi.android.traffic.api.google.prepare.GooglePrepare
import nomi.android.traffic.api.google.read.GoogleStepReader
import nomi.android.traffic.api.google.transfer.GoogleTransfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** 2026-09-26 20:36 "다음 경유지". One phrase. Transfer stays in its own cell. */
class GoogleAlightTest {

    private val arrive = "오후 9:53 도착"

    private fun alight(text: String) =
        GoogleStepReader.read("저동초교삼거리에서 하차", text, arrive)!!

    private fun at(hour: Int, minute: Int) = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, hour)
        set(java.util.Calendar.MINUTE, minute)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleAlight.resetForTest()
        GooglePrepare.resetForTest()
        GoogleTransfer.resetForTest()
    }

    @Test
    fun `next stop wording is not this stop`() {
        assertNull(GoogleAlight.onStep(alight("정류장 2개 · 1분 · 999(으)로 환승 · 오후 8:56")))
        assertNull(GoogleAlight.onStep(alight("다음 경유지 · 1분 · 999(으)로 환승 · 오후 8:56")))
        assertEquals(
            "이번 정류장 저동초교삼거리에서 하차하세요.",
            GoogleAlight.onStep(alight("다음 경유지 · 0분 · 999(으)로 환승 · 오후 8:56")),
        )
        assertNull(GoogleAlight.onStep(alight("다음 경유지 · 0분 · 999(으)로 환승 · 오후 8:56")))
    }

    @Test
    fun `transfer notification speaks this stop if zero minutes never came`() {
        assertNull(GoogleAlight.onStep(alight("다음 경유지 · 1분 · 999(으)로 환승 · 오후 8:56")))
        val transfer = GoogleStepReader.read("999(으)로 환승", "저동초교삼거리 · 오후 8:56 출발", arrive)!!
        assertEquals("이번 정류장 저동초교삼거리에서 하차하세요.", GoogleAlight.onStep(transfer))
    }

    @Test
    fun `arrival speaks this stop when the last cue still had minutes`() {
        assertNull(GoogleAlight.onStep(alight("다음 경유지 · 1분")))
        val arrived = GoogleStepReader.read("도착", "우림보보카운티2 개방화장실", null)!!
        assertEquals("이번 정류장 저동초교삼거리에서 하차하세요.", GoogleAlight.onStep(arrived))
    }

    @Test
    fun `transfer line does not change this phrase`() {
        val step = alight("다음 경유지 · 1분 · 999(으)로 환승 · 오후 8:56")
        assertNull(GoogleAlight.onStep(step))
        assertEquals(
            "다음 버스는 999번입니다. 12분 후 도착합니다.",
            GoogleTransfer.onStep(step, at(20, 44)),
        )
        assertEquals(
            "이번 정류장 저동초교삼거리에서 하차하세요.",
            GoogleAlight.onStep(alight("다음 경유지 · 0분 · 999(으)로 환승 · 오후 8:56")),
        )
    }

    @Test
    fun `two stops stays silent in prepare`() {
        val two = alight("정류장 2개 · 2분 · 999(으)로 환승 · 오후 8:56")
        assertNull(GoogleAlight.onStep(two))
        assertNull(GooglePrepare.onStep(two))
    }

    @Test
    fun `english this stop tells the rider to get off here`() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
        assertNull(GoogleAlight.onStep(alight("다음 경유지 · 1분")))
        val arrived = GoogleStepReader.read("도착", "우림보보카운티2 개방화장실", null)!!
        assertEquals(
            "This stop is ${EnglishSpeech.station("저동초교삼거리")}. Please get off here.",
            GoogleAlight.onStep(arrived),
        )
    }

    @Test
    fun `trip end lets the same stop speak again`() {
        val here = alight("다음 경유지 · 0분 · 999(으)로 환승 · 오후 8:56")
        GoogleAlight.onStep(here)
        GoogleAlight.reset()
        assertEquals("이번 정류장 저동초교삼거리에서 하차하세요.", GoogleAlight.onStep(here))
    }
}
