package nomi.android.traffic.api.google.next

import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import nomi.android.traffic.api.google.read.GoogleStep
import java.io.File

/** Host for GoogleNext. */
object GoogleNextShadow {

    private val log = GoogleCellLog("GOOGLE_NEXT", "nomi-google-next.log")

    fun attach(filesDir: File) = log.attach(filesDir)

    fun onScreen(blobs: List<String>, live: Boolean, nowMillis: Long) {
        GoogleNext.onScreen(blobs, live, nowMillis)
    }

    fun tick(step: GoogleStep) {
        val text = GoogleNext.onStep(step, System.currentTimeMillis()) ?: return
        log.emit("speak text=$text")
        NavigationEventVoice.playGoogle(text)
    }

    fun end() {
        GoogleNext.reset()
        log.emit("reset trip_end")
    }
}
