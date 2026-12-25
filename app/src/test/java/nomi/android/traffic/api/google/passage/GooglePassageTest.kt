package nomi.android.traffic.api.google.passage

import nomi.android.traffic.voice.VoiceLang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class GooglePassageTest {

    @Before
    fun setUp() {
        VoiceLang.forceForTest(VoiceLang.Mode.KOREAN)
        GooglePassage.resetForTest()
    }

    @Test
    fun `enter while walking speaks once`() {
        val blobs = listOf("도보 약 9분", "5 통해 나가기", "5 통해 들어가기", "2 통해 들어가기")
        assertEquals("5번 출구를 통해 들어가세요.", GooglePassage.onScreen(blobs, live = true))
        assertNull(GooglePassage.onScreen(blobs, live = true))
    }

    @Test
    fun `exit only when one stop remains`() {
        assertNull(
            GooglePassage.onScreen(
                listOf("정류장 5개 이동", "2 통해 나가기"),
                live = true,
            ),
        )
        assertEquals(
            "2번 출구를 통해 나가세요.",
            GooglePassage.onScreen(listOf("정류장 1개 이동", "2 통해 나가기"), live = true),
        )
    }
}
