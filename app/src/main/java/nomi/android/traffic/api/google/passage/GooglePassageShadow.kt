package nomi.android.traffic.api.google.passage

import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import java.io.File

/** Host for GooglePassage. */
object GooglePassageShadow {

    private val log = GoogleCellLog("GOOGLE_PASSAGE", "nomi-google-passage.log")

    fun attach(filesDir: File) = log.attach(filesDir)

    fun onScreen(blobs: List<String>, live: Boolean) {
        val text = GooglePassage.onScreen(blobs, live) ?: return
        log.emit("speak text=$text")
        NavigationEventVoice.playGoogle(text)
    }

    fun end() {
        GooglePassage.reset()
        log.emit("reset trip_end")
    }
}
