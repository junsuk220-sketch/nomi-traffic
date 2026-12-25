package nomi.android.traffic.api.google.board

import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.api.google.read.GoogleSay
import nomi.android.traffic.api.google.read.GoogleStep

/**
 * Google's "탑승" / "Board" notification appears at the stop, before the rider
 * is on the bus. Speak it once per line and stop. Naver boarding speech is untouched.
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
        return if (line.endsWith("선") || line.contains("Line", ignoreCase = true)) {
            GoogleLines.boardTrain(line)
        } else {
            GoogleLines.boardBus(line)
        }
    }

    @Synchronized
    fun reset() {
        spokenKey = null
    }

    internal fun resetForTest() = reset()
}
