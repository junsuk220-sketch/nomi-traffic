package nomi.android.traffic

/**
 * Records that Naver said we reached the boarding stop
 * (`승차역 부근에 도착했습니다`). Used to gate near-board speech
 * (지하철 방면 confirm). Broad scraps like `역 부근` or
 * `도보 후 열차 승차` during the walk are not this signal —
 * those need the explicit boarding-stop wording.
 */
internal object NaverNearBoardNotice {

    /** Log-once latch: the scrap repeats on every accessibility sweep. */
    @Volatile
    private var recorded = false

    /** @return true the first time this journey sees the real boarding-stop wording. */
    fun note(raw: String?): Boolean {
        if (recorded) return false
        if (!isNearBoard(raw)) return false
        recorded = true
        return true
    }

    /** Whether this journey already heard Naver's boarding-stop line. */
    fun hasSeen(): Boolean = recorded

    fun reset() {
        recorded = false
    }

    internal fun isNearBoard(raw: String?): Boolean {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return false
        if (text.contains("승차정류장 부근")) return true
        if (text.contains("승차역 부근")) return true
        if (text.contains("승착역 부근")) return true
        return false
    }
}
