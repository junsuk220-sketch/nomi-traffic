package nomi.android.traffic.api.briefing

import nomi.android.traffic.TransitSoonEta
import nomi.android.traffic.observe.TransitRow
import nomi.android.traffic.scope.GuidanceKind
import nomi.android.traffic.voice.EnglishSpeech
import nomi.android.traffic.voice.VoiceLang

/**
 * Start-briefing letters only. Same wording as the current trip-start lines.
 * Does not invent ETA or walk minutes.
 */
internal object StartBriefingLine {

    fun text(
        kind: GuidanceKind,
        first: TransitRow,
        next: TransitRow?,
        walkMinutes: Int? = null,
    ): String? {
        val line = first.line.trim()
        if (line.isEmpty()) return null
        val vehicle = vehicleClause(kind, line, first.eta, first.service) ?: return null
        val nextTail = next?.let { nextClause(kind, it) }
        val walk = walkMinutes?.takeIf { it > 0 }
        if (walk == null) {
            return if (nextTail == null) vehicle else "$vehicle $nextTail"
        }
        val walkTail = when {
            VoiceLang.english() && kind == GuidanceKind.SUBWAY ->
                "About ${EnglishSpeech.minutes(walk)} on foot to the station."
            VoiceLang.english() ->
                "About ${EnglishSpeech.minutes(walk)} on foot to the stop."
            kind == GuidanceKind.SUBWAY ->
                "역까지는 걸어서 약 ${walk}분입니다."
            else ->
                "정류장까지는 걸어서 약 ${walk}분입니다."
        }
        return if (nextTail == null) "$vehicle $walkTail" else "$vehicle $walkTail $nextTail"
    }

    private fun vehicleClause(
        kind: GuidanceKind,
        line: String,
        eta: String,
        service: String?,
    ): String? {
        val subway = kind == GuidanceKind.SUBWAY
        val named = namedSubway(line, service)
        val en = VoiceLang.english()
        if (eta.isBlank()) {
            return when {
                subway && en -> unavailable(line, service)
                subway && named == line -> "$line 열차 도착 예정 정보가 없습니다."
                subway -> "$named 열차 도착 예정 정보가 없습니다."
                en -> "Arrival time for bus $line is unavailable."
                else -> "${line}번 버스 도착 예정 정보가 없습니다."
            }
        }
        if (TransitSoonEta.matches(eta)) {
            return when {
                subway && en -> approaching(line, service)
                subway -> "$named, 곧 도착합니다."
                en -> "Bus $line is now approaching."
                else -> "${line}번, ${line}번 버스, 곧 도착합니다."
            }
        }
        val minutes = TransitSoonEta.minutes(eta) ?: return null
        if (minutes < 1) return null
        return when {
            subway && en -> arrivesIn(line, service, minutes)
            subway && named == line -> "${subwaySubject(line)} ${minutes}분 후 출발합니다."
            subway -> "${named}이 ${minutes}분 후 출발합니다."
            en -> "Bus $line arrives in ${EnglishSpeech.minutes(minutes)}."
            else -> "${line}번, ${line}번 버스가 ${minutes}분 후 도착합니다."
        }
    }

    private fun nextClause(kind: GuidanceKind, next: TransitRow): String? {
        val subway = kind == GuidanceKind.SUBWAY
        val service = next.service?.trim().orEmpty()
        val en = VoiceLang.english()
        if (TransitSoonEta.matches(next.eta)) {
            return when {
                subway && en && service.isEmpty() -> "The next train is now approaching."
                subway && en -> nextApproaching(service)
                subway && service.isEmpty() -> "다음 열차는 곧 도착합니다."
                subway -> "다음 열차는 $service, 곧 도착합니다."
                en -> "The next bus is ${next.line}. It is now approaching."
                else -> "다음은 ${next.line}번, 곧 도착합니다."
            }
        }
        val minutes = TransitSoonEta.minutes(next.eta) ?: return null
        if (minutes < 1) return null
        val whenText = EnglishSpeech.minutes(minutes)
        return when {
            subway && en && service.isEmpty() -> "The next train arrives in $whenText."
            subway && en -> nextArrives(service, whenText)
            subway && service.isEmpty() -> "다음 열차는 ${minutes}분 후 도착입니다."
            subway -> "다음 열차는 $service, ${minutes}분 후 도착입니다."
            en -> "The next bus is ${next.line}. It arrives in $whenText."
            else -> "다음은 ${next.line}번, ${minutes}분 후 도착입니다."
        }
    }

    private fun unavailable(line: String, service: String?): String {
        val kind = service?.trim().orEmpty()
        return if (isHeadsign(kind)) {
            "Arrival time for the train bound for ${EnglishSpeech.bound(kind)} is unavailable."
        } else {
            "Arrival time for the ${EnglishSpeech.line(line)} train is unavailable."
        }
    }

    private fun approaching(line: String, service: String?): String {
        val kind = service?.trim().orEmpty()
        return when {
            kind == "급행" -> "The ${EnglishSpeech.line(line)} express train is now approaching."
            isHeadsign(kind) -> "The train bound for ${EnglishSpeech.bound(kind)} is now approaching."
            else -> "The ${EnglishSpeech.line(line)} train is now approaching."
        }
    }

    private fun arrivesIn(line: String, service: String?, minutes: Int): String {
        val kind = service?.trim().orEmpty()
        val whenText = EnglishSpeech.minutes(minutes)
        return when {
            kind == "급행" -> "The ${EnglishSpeech.line(line)} express train arrives in $whenText."
            isHeadsign(kind) -> "The train bound for ${EnglishSpeech.bound(kind)} arrives in $whenText."
            else -> "The ${EnglishSpeech.line(line)} train arrives in $whenText."
        }
    }

    private fun nextApproaching(service: String): String = when {
        service == "급행" -> "The next express train is now approaching."
        service == "일반" -> "The next local train is now approaching."
        else -> "The next train bound for ${EnglishSpeech.bound(service)} is now approaching."
    }

    private fun nextArrives(service: String, whenText: String): String = when {
        service == "급행" -> "The next express train arrives in $whenText."
        service == "일반" -> "The next local train arrives in $whenText."
        else -> "The next train bound for ${EnglishSpeech.bound(service)} arrives in $whenText."
    }

    /** `오금행` / `내선순환` name a direction. `급행` and `일반` name the train. */
    private fun isHeadsign(service: String): Boolean =
        service.isNotEmpty() && service != "급행" && service != "일반"

    private fun namedSubway(line: String, service: String?): String {
        val kind = service?.trim().orEmpty()
        return if (kind.isEmpty()) line else "$line $kind"
    }

    private fun subwaySubject(line: String): String =
        if (line.endsWith("선") || line.endsWith("호선")) "${line}이" else "${line}가"
}
