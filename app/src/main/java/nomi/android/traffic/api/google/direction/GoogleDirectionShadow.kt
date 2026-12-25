package nomi.android.traffic.api.google.direction

import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import java.io.File

/** Host for GoogleDirection. */
object GoogleDirectionShadow {

    private val log = GoogleCellLog("GOOGLE_DIRECTION", "nomi-google-direction.log")

    fun attach(filesDir: File) = log.attach(filesDir)

    fun onScreen(blobs: List<String>, live: Boolean) {
        val text = GoogleDirection.onScreen(blobs, live) ?: return
        log.emit("speak text=$text")
        NavigationEventVoice.playGoogle(text)
    }

    fun end() {
        GoogleDirection.reset()
        log.emit("reset trip_end")
    }
}
