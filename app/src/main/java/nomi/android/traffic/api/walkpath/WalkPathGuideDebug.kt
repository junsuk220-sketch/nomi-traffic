package nomi.android.traffic.api.walkpath

import android.util.Log
import nomi.android.traffic.FieldLogs
import java.io.File

/** Field-only logs for auto-tapping Naver `도보길안내`. */
internal object WalkPathGuideDebug {
    const val TAG = "WALK_PATH"
    private const val BUILD = "vc216-walk-path"
    const val FILE_NAME = "nomi-walkpath.log"

    @Volatile
    private var dir: File? = null

    fun attach(filesDir: File) {
        if (!FieldLogs.enabled) return
        dir = filesDir
    }

    fun emit(message: String) {
        val line = "[WALK_PATH] $message build=$BUILD"
        try {
            Log.i(TAG, line)
        } catch (_: Throwable) {
        }
        val folder = dir ?: return
        try {
            File(folder, FILE_NAME).appendText("${System.currentTimeMillis()} $line\n")
        } catch (_: Throwable) {
        }
    }
}
