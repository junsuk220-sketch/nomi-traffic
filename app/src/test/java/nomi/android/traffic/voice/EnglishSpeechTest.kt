package nomi.android.traffic.voice

import nomi.android.traffic.NavigationEventSpeech
import nomi.android.traffic.api.briefing.StartBriefingLine
import nomi.android.traffic.briefRouteKey
import nomi.android.traffic.eventfirst.Departure
import nomi.android.traffic.eventfirst.EventFirstDecision
import nomi.android.traffic.eventfirst.EventFirstSpeech
import nomi.android.traffic.eventfirst.NaverTransitEvent
import nomi.android.traffic.observe.TransitRow
import nomi.android.traffic.scope.GuidanceKind
import nomi.product.nav.NavigationBusArrival
import nomi.product.nav.NavigationBusInfo
import nomi.product.nav.NavigationEvent
import nomi.product.nav.NavigationEventSource
import nomi.product.nav.NavigationEventType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class EnglishSpeechTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
    }

    @After
    fun tearDown() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
    }

    @Test
    fun `sign names match the subway english announcement spelling`() {
        assertEquals("Jeongbalsan", EnglishSpeech.station("정발산역"))
        assertEquals("Madu", EnglishSpeech.station("마두"))
        assertEquals("Hongik Univ.", EnglishSpeech.station("홍대입구역"))
        assertEquals("Jongno 3-ga", EnglishSpeech.station("종로3가역"))
        assertEquals("Line 3", EnglishSpeech.line("3호선"))
        assertEquals("Ogeum", EnglishSpeech.bound("오금행"))
        assertEquals("Baengma", EnglishSpeech.station("백마"))
        assertEquals("Dongnimmun", EnglishSpeech.station("독립문"))
        assertEquals("Jongno", RevisedRomanization.romanize("종로"))
    }

    @Test
    fun `subway wait line is spoken like the train announcement`() {
        val event = NavigationEvent(
            source = NavigationEventSource.NAVER,
            type = NavigationEventType.TRANSIT,
            notificationId = 0,
            channel = "transit",
            title = "정발산역 3호선까지 걷기",
            action = "",
            distanceMeters = null,
            rawText = "subway",
            busInfo = NavigationBusInfo(
                raw = "오금행 (5분), 수서행 (16분)",
                arrivals = listOf(
                    NavigationBusArrival("3호선", "5분"),
                    NavigationBusArrival("3호선", "16분"),
                ),
            ),
            timestampMillis = 0L,
        )
        assertEquals(
            "The train bound for Ogeum arrives in 5 minutes. " +
                "The next train bound for Suseo arrives in 16 minutes.",
            NavigationEventSpeech.line(event),
        )
    }

    @Test
    fun `soon train uses the approaching announcement`() {
        val text = StartBriefingLine.text(
            kind = GuidanceKind.SUBWAY,
            first = TransitRow("3호선", "곧 도착", service = "오금행"),
            next = null,
        )
        assertEquals("The train bound for Ogeum is now approaching.", text)
    }

    @Test
    fun `english briefing still keys the locked route`() {
        assertEquals("3호선", briefRouteKey("The Line 3 train arrives in 5 minutes."))
        assertEquals("인천1호선", briefRouteKey("The Incheon Line 1 train arrives in 5 minutes."))
        assertEquals("M7412", briefRouteKey("Bus M7412 arrives in 6 minutes."))
        assertEquals("M7412", briefRouteKey("Bus M7412 arrives in 6 minutes.")?.removeSuffix("번"))
    }

    @Test
    fun `event-first english train wait uses the subway announcement`() {
        val train = NaverTransitEvent.WaitTrain(
            station = "부평구청역",
            line = "7호선",
            departures = listOf(
                Departure("장암행", "5분", 5),
                Departure("장암행", "18분", 18),
            ),
            atMs = 0L,
        )
        assertEquals(
            "The train bound for Jangam arrives in 5 minutes. " +
                "The next train bound for Jangam arrives in 18 minutes.",
            EventFirstSpeech.line(
                train,
                EventFirstDecision.speak(
                    EventFirstDecision.Reason.SPEAK_BRIEF,
                    EventFirstDecision.SpeechType.TRAIN_BRIEF,
                ),
            ),
        )
        val transfer = NaverTransitEvent.AlightTransfer(
            station = "부평구청역",
            transferLine = "7호선",
            doorSide = "오른쪽",
            atMs = 0L,
        )
        assertEquals(
            "This stop is Bupyeong-gu Office. The doors are on your right. You can transfer to Line 7.",
            EventFirstSpeech.line(
                transfer,
                EventFirstDecision.speak(
                    EventFirstDecision.Reason.SPEAK_TRANSFER,
                    EventFirstDecision.SpeechType.TRANSFER_WITH_ALIGHT,
                ),
            ),
        )
    }

    @Test
    fun `leftover hangul is not sent to the english voice`() {
        val spoken = EnglishSpeech.forSpeech("3호선 수서행 arrives in 2 minutes.")
        assertEquals("Line 3 Suseo arrives in 2 minutes.", spoken)
        assertFalse(spoken.any { it in '가'..'힣' })
    }
}
