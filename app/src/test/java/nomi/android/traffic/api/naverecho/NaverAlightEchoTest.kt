package nomi.android.traffic.api.naverecho

import nomi.android.traffic.voice.EnglishSpeech
import nomi.android.traffic.voice.VoiceLang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test

class NaverAlightEchoTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.ENGLISH)
        NaverAlightEcho.resetForTest()
    }

    @After
    fun tearDown() {
        VoiceLang.resetForTest()
        NaverAlightEcho.resetForTest()
    }

    @Test
    fun `korean mode stays silent`() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        assertNull(NaverAlightEcho.consider("하차까지 1개 역", "대곡역에서 하차").line)
        assertNull(NaverAlightEcho.consider("이번 역에서 하차", "대곡역").line)
        assertFalse(NaverAlightEcho.consider("하차까지 1개 정류장", "다음 정류장에서 하차").waitForName)
    }

    @Test
    fun `dec 24 bus soon then this stop`() {
        val unnamed = NaverAlightEcho.consider("하차까지 1개 정류장", "다음 정류장에서 하차")
        assertTrue(unnamed.waitForName)
        assertNull(unnamed.line)
        val stop = EnglishSpeech.station("당산역.삼성래미안아파트")
        assertEquals(
            "The next stop is $stop. Please prepare to get off.",
            NaverAlightEcho.consider("하차까지 1개 정류장", "당산역.삼성래미안아파트에서 하차").line,
        )
        assertNull(NaverAlightEcho.flushPendingSoon())
        assertEquals(
            "This stop is $stop. Please get off here.",
            NaverAlightEcho.consider("이번 정류장에서 하차", "당산역.삼성래미안아파트").line,
        )
        assertNull(NaverAlightEcho.consider("이번 정류장에서 하차", "당산역.삼성래미안아파트").line)
    }

    @Test
    fun `subway soon alight and transfer`() {
        assertEquals(
            "The next stop is Daegok. Please prepare to get off.",
            NaverAlightEcho.consider("하차까지 1개 역", "대곡역에서 하차").line,
        )
        assertEquals(
            "This stop is Daegok. Please get off here.",
            NaverAlightEcho.consider("이번 역에서 하차", "대곡역").line,
        )
        assertEquals(
            "Please get off here and transfer. The doors are on your right. You can transfer to Gyeongui-Jungang Line.",
            NaverAlightEcho.consider(
                "이번 역(대곡역)에서 하차 후 환승",
                "내리는 문 오른쪽, 대곡역 경의중앙선으로 환승",
            ).line,
        )
    }

    @Test
    fun `door and exit after this stop`() {
        assertEquals(
            "This stop is Jeongbalsan. Please get off here.",
            NaverAlightEcho.consider("이번 역에서 하차", "정발산역").line,
        )
        assertEquals(
            "The doors are on your right. Use exit 1.",
            NaverAlightEcho.consider(
                "이번 역(정발산역)에서 하차",
                "내리는 문 오른쪽, 1번 출구로 나가기",
            ).line,
        )
    }

    @Test
    fun `nameless soon still says the action`() {
        assertTrue(NaverAlightEcho.consider("하차까지 1개 정류장", "다음 정류장에서 하차").waitForName)
        assertEquals(
            "The next stop is coming up. Please prepare to get off.",
            NaverAlightEcho.flushPendingSoon(),
        )
        assertNull(NaverAlightEcho.flushPendingSoon())
    }

    @Test
    fun `riding remaining stops is not an alight cue`() {
        assertNull(NaverAlightEcho.consider("대곡역으로 이동 중", "하차까지 1개 역").line)
        assertNull(NaverAlightEcho.consider("하차까지 2개 정류장", "다음 정류장에서 하차").line)
    }

    @Test
    fun `bus transfer without a line`() {
        assertEquals(
            "Please get off here and transfer.",
            NaverAlightEcho.consider("이번 정류장에서 하차 후 환승", "롯데백화점").line,
        )
    }
}
