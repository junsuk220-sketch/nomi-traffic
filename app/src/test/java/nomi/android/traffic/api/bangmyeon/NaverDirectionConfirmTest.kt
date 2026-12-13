package nomi.android.traffic.api.bangmyeon

import nomi.android.traffic.NavigationEventVoice
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NaverDirectionConfirmTest {

    @After
    fun tearDown() {
        NaverDirectionConfirmShadow.reset()
        NaverDirectionConfirmShadow.say = NavigationEventVoice::playDirectionConfirm
    }

    @Test
    fun `cue and station direction speak the place twice`() {
        val text = NaverDirectionConfirm.sentence(
            listOf(
                "지하철을 탈 때 방면정보를 확인하세요",
                "백석역 방면",
                "다음 정류장",
            ),
        )
        assertEquals("백석, 백석 방면입니다.", text)
    }

    @Test
    fun `cue with spaces still counts`() {
        assertTrue(NaverDirectionConfirm.hasCue(listOf("방면 정보를 확인하세요")))
        assertTrue(NaverDirectionConfirm.hasCue(listOf("방면정보 확인하세요")))
    }

    @Test
    fun `no Naver cue says nothing`() {
        assertNull(NaverDirectionConfirm.sentence(listOf("백석역 방면", "다음 정류장")))
    }

    @Test
    fun `cue without a direction says nothing`() {
        assertNull(NaverDirectionConfirm.sentence(listOf("방면정보를 확인하세요", "3호선")))
    }

    @Test
    fun `place drops the trailing 역`() {
        assertEquals("마두", NaverDirectionConfirm.placeOf(listOf("마두역 방면")))
        assertEquals("백석", NaverDirectionConfirm.placeOf(listOf("백석 방면")))
        assertEquals("정발산", NaverDirectionConfirm.placeOf(listOf("정발산역 방면")))
    }

    @Test
    fun `bus stop numbers are not a subway direction`() {
        assertNull(NaverDirectionConfirm.placeOf(listOf("12345 방면")))
    }

    @Test
    fun `screen cue and direction speak once per guidance`() {
        val said = capture()
        val screen = listOf("방면정보를 확인하세요", "백석역 방면")
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 1_000L)
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 2_000L)
        assertEquals(listOf("백석, 백석 방면입니다."), said)
    }

    @Test
    fun `notification cue waits for the screen direction`() {
        val said = capture()
        NaverDirectionConfirmShadow.onNotification(listOf("방면정보를 확인하세요"), nowMs = 1_000L)
        assertTrue(said.isEmpty())
        NaverDirectionConfirmShadow.onScreen(listOf("정발산역 방면"), live = true, nowMs = 5_000L)
        assertEquals(listOf("정발산, 정발산 방면입니다."), said)
    }

    @Test
    fun `direction alone without any cue never speaks`() {
        val said = capture()
        NaverDirectionConfirmShadow.onScreen(listOf("정발산역 방면"), live = true, nowMs = 1_000L)
        NaverDirectionConfirmShadow.onNotification(listOf("정발산역 방면"), nowMs = 2_000L)
        assertTrue(said.isEmpty())
    }

    @Test
    fun `cue too old for the direction says nothing`() {
        val said = capture()
        NaverDirectionConfirmShadow.onNotification(listOf("방면정보를 확인하세요"), nowMs = 1_000L)
        NaverDirectionConfirmShadow.onScreen(
            listOf("정발산역 방면"),
            live = true,
            nowMs = 1_000L + NaverDirectionConfirmShadow.CUE_WAIT_MS + 1,
        )
        assertTrue(said.isEmpty())
    }

    @Test
    fun `next guidance may speak again`() {
        val said = capture()
        val screen = listOf("방면정보를 확인하세요", "백석역 방면")
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 1_000L)
        NaverDirectionConfirmShadow.onScreen(emptyList(), live = false, nowMs = 2_000L)
        NaverDirectionConfirmShadow.onScreen(screen, live = true, nowMs = 3_000L)
        assertEquals(2, said.size)
    }

    private fun capture(): MutableList<String> {
        val said = mutableListOf<String>()
        NaverDirectionConfirmShadow.say = { said += it }
        return said
    }
}
