package nomi.android.traffic.api.bangmyeon

import nomi.android.traffic.NaverNearBoardNotice
import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.voice.VoiceLang
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NaverDirectionConfirmTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        NaverNearBoardNotice.reset()
        NaverDirectionConfirmShadow.reset()
    }

    @After
    fun tearDown() {
        NaverDirectionConfirmShadow.reset()
        NaverDirectionConfirmShadow.say = NavigationEventVoice::playDirectionConfirm
        NaverNearBoardNotice.reset()
        VoiceLang.forceForTest(null)
    }

    @Test
    fun `legacy cue and station direction speak boarding wording`() {
        val text = NaverDirectionConfirm.sentence(
            listOf(
                "지하철을 탈 때 방면정보를 확인하세요",
                "백석역 방면",
                "다음 정류장",
            ),
        )
        assertEquals("백석역, 백석역 방면으로 타시면 됩니다.", text)
    }

    @Test
    fun `cue split across blobs still counts`() {
        assertTrue(
            NaverDirectionConfirm.hasCue(listOf("방면정보를", "확인하세요", "마두역 방면")),
        )
    }

    @Test
    fun `walk-to-station board preview stays quiet`() {
        assertNull(
            NaverDirectionConfirm.sentence(
                listOf(
                    "정발산역 3호선까지 걷기",
                    "3호선 정발산역 승차",
                    "마두역 방면",
                    "안내 중",
                ),
            ),
        )
        assertFalse(
            NaverDirectionConfirm.atBoarding(
                listOf("정발산역 3호선까지 걷기", "3호선 정발산역 승차", "마두역 방면"),
            ),
        )
    }

    @Test
    fun `승차역 부근 with board speaks boarding direction`() {
        val text = NaverDirectionConfirm.sentence(
            listOf(
                "승차역 부근에 도착했습니다",
                "3호선 정발산역 승차",
                "마두역 방면",
                "빠른 하차: 2-4",
            ),
        )
        assertEquals("마두역, 마두역 방면으로 타시면 됩니다.", text)
    }

    @Test
    fun `near-board latch unlocks screen board without 열차 in title`() {
        assertTrue(NaverNearBoardNotice.note("승차역 부근에 도착했습니다."))
        val text = NaverDirectionConfirm.sentence(
            listOf("3호선 정발산역 승차", "마두역 방면", "실시간"),
            nearBoardSeen = true,
        )
        assertEquals("마두역, 마두역 방면으로 타시면 됩니다.", text)
    }

    @Test
    fun `302 train board extracts direction before fast-car text`() {
        val text = NaverDirectionConfirm.sentence(
            listOf(
                "김포공항역 5호선 열차 승차",
                "송정역 방면 빠른 하차: 5-2",
            ),
        )
        assertEquals("송정역, 송정역 방면으로 타시면 됩니다.", text)
    }

    @Test
    fun `도보 후 열차 승차 title counts as boarding`() {
        val text = NaverDirectionConfirm.sentence(
            listOf(
                "정발산역 3호선 도보 후 열차 승차",
                "마두역 방면 빠른 하차: 2-4",
            ),
        )
        assertEquals("마두역, 마두역 방면으로 타시면 됩니다.", text)
    }

    @Test
    fun `bus stop direction without subway board stays quiet`() {
        assertNull(
            NaverDirectionConfirm.sentence(
                listOf("99", "고양세무서 방면", "12분", "12정류장"),
            ),
        )
    }

    @Test
    fun `direction alone without board or cue never speaks`() {
        assertNull(NaverDirectionConfirm.sentence(listOf("마두역 방면", "다음 정류장")))
    }

    @Test
    fun `place drops the trailing 역`() {
        assertEquals("마두", NaverDirectionConfirm.placeOf(listOf("마두역 방면")))
        assertEquals("백석", NaverDirectionConfirm.placeOf(listOf("백석 방면")))
        assertEquals("정발산", NaverDirectionConfirm.placeOf(listOf("정발산역 방면")))
        assertEquals("송정", NaverDirectionConfirm.placeOf(listOf("송정역 방면 빠른 하차: 5-2")))
    }

    @Test
    fun `english boarding direction keeps station name`() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
        assertEquals("This train is bound for Madu.", NaverDirectionConfirm.line("마두"))
    }

    @Test
    fun `screen board after near-board speaks once per place`() {
        val said = capture()
        assertTrue(NaverNearBoardNotice.note("승차역 부근입니다."))
        val screen = listOf("3호선 정발산역 승차", "마두역 방면")
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 1_000L)
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 2_000L)
        assertEquals(listOf("마두역, 마두역 방면으로 타시면 됩니다."), said)
    }

    @Test
    fun `notification train board speaks the direction`() {
        val said = capture()
        NaverDirectionConfirmShadow.onNotification(
            listOf("김포공항역 5호선 열차 승차", "송정역 방면 빠른 하차: 5-2"),
            nowMs = 1_000L,
        )
        assertEquals(listOf("송정역, 송정역 방면으로 타시면 됩니다."), said)
    }

    @Test
    fun `walk notification does not speak early`() {
        val said = capture()
        NaverDirectionConfirmShadow.onNotification(
            listOf("정발산역 3호선까지 걷기", "마두역 방면 빠른 하차: 2-4"),
            nowMs = 1_000L,
        )
        assertTrue(said.isEmpty())
    }

    @Test
    fun `second subway board in the same ride may speak again`() {
        val said = capture()
        NaverDirectionConfirmShadow.onNotification(
            listOf("정발산역 3호선 열차 승차", "마두역 방면"),
            nowMs = 1_000L,
        )
        NaverDirectionConfirmShadow.onNotification(
            listOf("김포공항역 5호선 열차 승차", "송정역 방면"),
            nowMs = 2_000L,
        )
        assertEquals(
            listOf(
                "마두역, 마두역 방면으로 타시면 됩니다.",
                "송정역, 송정역 방면으로 타시면 됩니다.",
            ),
            said,
        )
    }

    @Test
    fun `next guidance may repeat the same place`() {
        val said = capture()
        assertTrue(NaverNearBoardNotice.note("승차역 부근입니다."))
        val screen = listOf("3호선 정발산역 승차", "마두역 방면")
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 1_000L)
        NaverDirectionConfirmShadow.onScreen(emptyList(), live = false, nowMs = 2_000L)
        NaverNearBoardNotice.reset()
        assertTrue(NaverNearBoardNotice.note("승차역 부근입니다."))
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 3_000L)
        assertEquals(2, said.size)
        assertFalse(NaverDirectionConfirm.hasCue(listOf("마두역 방면")))
    }

    private fun capture(): MutableList<String> {
        val said = mutableListOf<String>()
        NaverDirectionConfirmShadow.say = { said += it }
        return said
    }
}
