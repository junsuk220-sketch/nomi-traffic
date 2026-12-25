package nomi.android.traffic.api.google.passage

import nomi.android.traffic.api.google.read.GoogleLines

/**
 * Google's exit/enter cue on the live screen. One cue string per trip.
 */
object GooglePassage {

    private val passageKo = Regex("""(\d+)\s*통해\s*(들어가기|나가기)""")
    private val passageEn = Regex("""(?i)(?:enter|exit)\s+(?:via|through)\s+(?:exit\s+)?(\d+)""")
    private val walkAbout = Regex("""(?i)(?:도보\s*약\s*\d+\s*분|walk\s+(?:about\s+)?\d+\s*min)""")
    private val remaining = Regex("""(?i)(?:(?:정류장|역)\s*(\d+)개|(\d+)\s*(?:stops?|stations?))""")

    private val spoken = HashSet<String>()

    @Synchronized
    fun onScreen(blobs: List<String>, live: Boolean): String? {
        if (!live) return null
        val cue = currentCue(blobs) ?: return null
        if (!spoken.add(cue.key)) return null
        return if (cue.enter) GoogleLines.passageEnter(cue.number) else GoogleLines.passageExit(cue.number)
    }

    @Synchronized
    fun reset() {
        spoken.clear()
    }

    internal fun resetForTest() = reset()

    private data class Cue(val key: String, val number: String, val enter: Boolean)

    private fun currentCue(blobs: List<String>): Cue? {
        val all = ArrayList<Cue>()
        for (blob in blobs) {
            passageKo.find(blob.trim())?.let {
                all += Cue(it.value, it.groupValues[1], it.groupValues[2] == "들어가기")
            }
            passageEn.find(blob.trim())?.let {
                val enter = blob.contains("enter", ignoreCase = true)
                all += Cue(it.value, it.groupValues[1], enter)
            }
        }
        if (all.isEmpty()) return null
        val rem = blobs.mapNotNull {
            remaining.find(it)?.groupValues?.drop(1)?.firstOrNull { g -> g.isNotBlank() }?.toIntOrNull()
        }.minOrNull()
        val enters = all.filter { it.enter }
        val exits = all.filter { !it.enter }
        if (enters.isNotEmpty() && mayEnter(blobs, rem)) return enters.first()
        if (exits.isNotEmpty() && rem == 1) return exits.first()
        return null
    }

    private fun mayEnter(blobs: List<String>, rem: Int?): Boolean {
        if (rem != null && rem >= 2) return false
        return blobs.any { walkAbout.containsMatchIn(it) } ||
            blobs.any { passageKo.containsMatchIn(it) && it.contains("들어가기") } ||
            blobs.any { it.contains("enter", ignoreCase = true) && passageEn.containsMatchIn(it) }
    }
}
