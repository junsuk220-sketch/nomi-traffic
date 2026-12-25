package nomi.android.traffic.api.walkpath

/**
 * Pure: when Naver live guidance shows the blue `도보길안내` control on a walk
 * leg, return a once-per-leg key. Does not click.
 */
object WalkPathGuide {

    private val BUTTON = Regex("""도보\s*길\s*안내""")
    private val WALK_TO = Regex("""(.+?)까지\s*걷기""")
    private val EXIT_TO = Regex("""(.+?(?:역)?)\s*\d+번\s*출구까지""")
    private val TO_DEST = Regex("""(.+?)까지$""")

    /**
     * Field: the blue FAB often exposes only content-desc `도보`, not the
     * painted label `도보길안내`. Prefer the full label when present.
     */
    fun buttonVisible(blobs: List<String>): Boolean =
        blobs.any { isButtonLabel(it, null) }

    fun isButtonLabel(text: String?, contentDesc: String?): Boolean {
        val t = text?.trim().orEmpty()
        val d = contentDesc?.trim().orEmpty()
        if (BUTTON.containsMatchIn(t) || BUTTON.containsMatchIn(d)) return true
        // Exact only — route summaries say "도보 10분 이동".
        return t == "도보" || d == "도보"
    }

    /**
     * @return leg key when the walk-path button is named in [blobs], else null.
     */
    fun legKey(blobs: List<String>): String? {
        if (!buttonVisible(blobs)) return null
        return destinationKey(blobs) ?: "dobogil"
    }

    /**
     * When the FAB lives in an overlay window it may be absent from screen
     * blobs; still key the click by walk destination if we can read one.
     */
    fun fallbackLegKey(blobs: List<String>): String =
        destinationKey(blobs) ?: "dobogil"

    /** True when the live sheet shows a walk leg (FAB should be available). */
    fun walkLegVisible(blobs: List<String>): Boolean {
        if (buttonVisible(blobs)) return true
        return blobs.any {
            val t = it.trim()
            t.contains("출구까지") ||
                t.contains("까지 걷기") ||
                Regex("""도보\s*\d+\s*m""").containsMatchIn(t) ||
                Regex("""도보\s*\d+\s*분""").containsMatchIn(t) ||
                t == "도보"
        }
    }

    private fun destinationKey(blobs: List<String>): String? {
        for (blob in blobs) {
            val text = blob.trim()
            WALK_TO.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { return "walk|$it" }
            EXIT_TO.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { return "exit|$it" }
        }
        for (blob in blobs) {
            val text = blob.trim()
            if (text.contains("출구까지") || text.endsWith("까지")) {
                TO_DEST.find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let { return "to|$it" }
            }
        }
        return null
    }
}
