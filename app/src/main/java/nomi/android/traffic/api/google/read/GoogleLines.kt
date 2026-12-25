package nomi.android.traffic.api.google.read

import nomi.android.traffic.voice.EnglishSpeech
import nomi.android.traffic.voice.VoiceLang

/** Spoken Google lines in Korean or English. Facts come from the caller. */
object GoogleLines {

    private fun en() = VoiceLang.english()

    fun startAck(): String =
        if (en()) "Transit voice alert. Guidance starting."
        else "교통음성알림, 안내를 시작합니다."

    fun walk(minutes: Int): String =
        if (en()) "About ${EnglishSpeech.minutes(minutes)} on foot."
        else "걸어서 약 ${minutes}분입니다."

    fun boardBus(line: String): String {
        val bus = line.trim().removeSuffix("번")
        return if (en()) "Please board bus $bus."
        else "$line 버스에 탑승하세요."
    }

    fun boardTrain(line: String): String {
        val named = line.trim().removeSuffix("번")
        return if (en()) "Please board the ${EnglishSpeech.line(named)} train."
        else "$line 열차에 탑승하세요."
    }

    fun busSoon(bus: String): String {
        val named = bus.trim().removeSuffix("번")
        return if (en()) "Bus $named is now approaching."
        else "$bus, $bus 버스, 곧 도착합니다."
    }

    fun busInMinutes(bus: String, minutes: Int): String {
        val named = bus.trim().removeSuffix("번")
        return if (en()) "Bus $named arrives in ${EnglishSpeech.minutes(minutes)}."
        else "$bus, $bus 버스가 ${minutes}분 후 도착해요."
    }

    fun trainSoon(line: String): String {
        val named = line.trim().removeSuffix("번")
        return if (en()) "The ${EnglishSpeech.line(named)} train is now approaching."
        else "$line, 곧 도착합니다."
    }

    fun trainInMinutes(line: String, minutes: Int): String {
        val named = line.trim().removeSuffix("번")
        return if (en()) "The ${EnglishSpeech.line(named)} train arrives in ${EnglishSpeech.minutes(minutes)}."
        else "${trainSubject(line)} ${minutes}분 후 도착합니다."
    }

    fun rideStart(stop: String, noun: String, left: Int, minutes: Int?): String {
        val unit = unitWord(noun)
        return if (en()) {
            val time = minutes?.let { ", ${EnglishSpeech.minutes(it)}" }.orEmpty()
            "$left $unit left to ${EnglishSpeech.station(stop)}$time."
        } else {
            val time = minutes?.let { ", ${it}분" }.orEmpty()
            "${stop}까지 $noun ${left}개$time 남았습니다."
        }
    }

    fun getOffNext(stop: String, noun: String): String =
        if (en()) "The next stop is ${EnglishSpeech.station(stop)}."
        else "다음 $noun ${stop}에서 내리세요."

    fun prepareAlight(stop: String, noun: String): String =
        if (en()) "The next stop is ${EnglishSpeech.station(stop)}."
        else "다음 $noun ${stop}에서 하차 준비하세요."

    fun alightHere(stop: String, noun: String): String =
        if (en()) "This stop is ${EnglishSpeech.station(stop)}."
        else "이번 $noun ${stop}에서 하차하세요."

    fun transfer(bus: Boolean, line: String, minutes: Int?): String {
        val named = line.trim().removeSuffix("번")
        val vehicle = if (en()) {
            if (bus) "bus" else "train"
        } else {
            if (bus) "버스" else "열차"
        }
        val whenPart = when {
            minutes != null && en() -> " It arrives in ${EnglishSpeech.minutes(minutes)}."
            minutes != null -> " ${minutes}분 후 도착합니다."
            en() -> " Please check the arrival time on your phone screen."
            else -> " 도착 시간은 휴대폰 화면에서 확인해 주세요."
        }
        val spoken = if (!bus && en()) EnglishSpeech.line(named) else named
        return when {
            en() && !bus -> "You can transfer to $spoken.$whenPart"
            en() -> "The next $vehicle is $spoken.$whenPart"
            else -> "다음 ${vehicle}는 ${line}입니다.$whenPart"
        }
    }

    fun nextVehicle(bus: Boolean, minutes: Int): String {
        val vehicle = if (en()) {
            if (bus) "bus" else "train"
        } else {
            if (bus) "버스" else "열차"
        }
        return if (en()) "The next $vehicle arrives in ${EnglishSpeech.minutes(minutes)}."
        else "다음 ${vehicle}는 ${minutes}분 후입니다."
    }

    fun seat(levelKo: String, levelEn: String): String =
        if (en()) "Bus seats: $levelEn."
        else "버스 좌석은 ${levelKo}입니다."

    fun direction(place: String): String =
        if (en()) "This train is bound for ${EnglishSpeech.station(place)}."
        else "$place, $place 방면입니다."

    fun passageEnter(number: String): String =
        if (en()) "Enter through exit $number."
        else "${number}번 출구를 통해 들어가세요."

    fun passageExit(number: String): String =
        if (en()) "Exit through exit $number."
        else "${number}번 출구를 통해 나가세요."

    fun nextAfterBrief(bus: Boolean, minutes: Int): String =
        " " + nextVehicle(bus, minutes)

    private fun trainSubject(line: String): String =
        if (line.endsWith("선") || line.endsWith("호선")) "${line}이" else "${line}가"

    private fun unitWord(noun: String): String = when {
        !en() -> noun
        noun.contains("역") || noun.contains("station", ignoreCase = true) -> "stations"
        else -> "stops"
    }
}
