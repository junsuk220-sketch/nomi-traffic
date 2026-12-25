package nomi.android.traffic.api.walkpath

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WalkPathGuideTest {

    @Test
    fun `button label is detected`() {
        assertTrue(WalkPathGuide.buttonVisible(listOf("도보길안내 >")))
        assertTrue(WalkPathGuide.buttonVisible(listOf("도보 길 안내")))
        assertTrue(WalkPathGuide.buttonVisible(listOf("도보")))
        assertFalse(WalkPathGuide.buttonVisible(listOf("안내 중", "3호선")))
    }

    @Test
    fun `leg key prefers 까지 걷기`() {
        assertEquals(
            "walk|정발산역 3호선",
            WalkPathGuide.legKey(
                listOf("안내 중", "정발산역 3호선까지 걷기", "도보길안내 >"),
            ),
        )
    }

    @Test
    fun `leg key uses exit destination`() {
        assertEquals(
            "exit|정발산역",
            WalkPathGuide.legKey(
                listOf("정발산역 2번 출구까지", "도보 731m · 10분", "도보길안내"),
            ),
        )
    }

    @Test
    fun `no button means no leg`() {
        assertNull(
            WalkPathGuide.legKey(listOf("안내 중", "정발산역 2번 출구까지")),
        )
    }

    @Test
    fun `walk leg visible from exit distance`() {
        assertTrue(
            WalkPathGuide.walkLegVisible(
                listOf("안내 중", "정발산역 2번 출구까지", "도보 731m · 10분"),
            ),
        )
        assertFalse(WalkPathGuide.walkLegVisible(listOf("안내 중", "3호선 정발산역 승차")))
    }
}
