package nomi.android.traffic.api.google.startack

import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import java.io.File

/** Host for GoogleStartAck. */
object GoogleStartAckShadow {

    private val log = GoogleCellLog("GOOGLE_STARTACK", "nomi-google-startack.log")

    fun attach(filesDir: File) = log.attach(filesDir)

    fun onScreen(live: Boolean) {
        val text = GoogleStartAck.onScreen(live) ?: return
        log.emit("speak text=$text")
        NavigationEventVoice.playGoogle(text)
    }

    fun end() {
        GoogleStartAck.reset()
        log.emit("reset trip_end")
    }
}
