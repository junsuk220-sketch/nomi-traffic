package nomi.android.traffic.api.google.board

import nomi.android.traffic.api.google.read.GoogleSay
import nomi.android.traffic.api.google.read.GoogleStep

/**
 * Google's "탑승" notification appears at the stop, before the rider is on the bus.
 * Speak it once per line and stop. Naver boarding speech is untouched.
 */
object GoogleBoard {

    private var spokenKey: String? = null

    @Synchronized
    fun onStep(step: GoogleStep): String? {
        if (step !is GoogleStep.Board) return null
        val key = "${step.line.trim()}|${step.stop.orEmpty().trim()}"
        if (key == spokenKey) return null
        spokenKey = key
        val line = GoogleSay.line(step.line)
        return if (line.endsWith("선")) {
            "$line 열차에 탑승하세요."
        } else {
            "$line 버스에 탑승하세요."
        }
    }

    @Synchronized
    fun reset() {
        spokenKey = null
    }

    internal fun resetForTest() = reset()
}
