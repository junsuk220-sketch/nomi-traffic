package nomi.android.traffic.api.google.direction

import nomi.android.traffic.voice.VoiceLang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class GoogleDirectionTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GoogleDirection.resetForTest()
    }

    @Test
    fun `speaks naver-shaped place once near the station`() {
        val blobs = listOf(
            "도보 약 1분",
            "4호선",
            "진접역 방면",
            "한눈에 보기 종료",
        )
        assertEquals("진접, 진접 방면입니다.", GoogleDirection.onScreen(blobs, live = true))
        assertNull(GoogleDirection.onScreen(blobs, live = true))
    }

    @Test
    fun `stays silent when still far or mid-ride`() {
        assertNull(
            GoogleDirection.onScreen(
                listOf("도보 약 9분", "4호선", "진접역 방면"),
                live = true,
            ),
        )
        assertNull(
            GoogleDirection.onScreen(
                listOf("역 5개 이동", "4호선", "진접역 방면"),
                live = true,
            ),
        )
    }

    @Test
    fun `needs a subway line`() {
        assertNull(
            GoogleDirection.onScreen(
                listOf("도보 약 1분", "7727", "삼송역사거리 방면"),
                live = true,
            ),
        )
    }
}
