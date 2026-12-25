package nomi.android.traffic.voice

/**
 * Revised Romanization of Hangul, used only when a station is not in the
 * sign dictionary. Pronunciation changes that station names actually use
 * (liaison, nasalization, 종로-style liquid) are applied first.
 */
internal object RevisedRomanization {

    fun romanize(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return text
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch in '가'..'힣') {
                val start = i
                while (i < text.length && text[i] in '가'..'힣') i++
                out.append(romanizeWord(text.substring(start, i)))
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun romanizeWord(word: String): String {
        val syllables = word.map { syllable(it) }.toMutableList()
        for (n in 0 until syllables.lastIndex) {
            pronounce(syllables[n], syllables[n + 1])
        }
        val spelled = syllables.joinToString("") { spell(it) }
        return spelled.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private data class Syl(var onset: Int, val vowel: Int, var coda: Int)

    private fun syllable(ch: Char): Syl {
        val n = ch - '가'
        return Syl(n / 588, (n % 588) / 28, n % 28)
    }

    private fun pronounce(a: Syl, b: Syl) {
        val coda = a.coda
        if (coda == 0) return
        if (b.onset == IEUNG) {
            when (coda) {
                HIEUT -> a.coda = 0
                IEUNG_CODA -> Unit
                else -> {
                    a.coda = 0
                    b.onset = liaisonOnset(coda)
                }
            }
            return
        }
        // ㅎ aspiration
        if (coda == HIEUT || coda == 27) {
            val aspirated = when (b.onset) {
                KIYEOK -> KHIEUKH
                TIKEUT -> THIEUTH
                PIEUP -> PHIEUPH
                CIEUC -> CHIEUCH
                else -> null
            }
            if (aspirated != null) {
                a.coda = 0
                b.onset = aspirated
                return
            }
        }
        if (b.onset == HIEUT) {
            val aspirated = when (baseCoda(coda)) {
                1, 2, 24 -> KHIEUKH
                7, 19, 20, 22, 23, 25, 27 -> THIEUTH
                17, 26 -> PHIEUPH
                12, 14 -> CHIEUCH
                else -> null
            }
            if (aspirated != null) {
                a.coda = if (coda == 3 || coda == 5 || coda == 6 || coda == 9 || coda == 10 || coda == 11 || coda == 15) coda else 0
                b.onset = aspirated
                return
            }
        }
        val base = baseCoda(coda)
        when {
            base in NASAL_G && b.onset in NASAL_NEXT -> a.coda = IEUNG_CODA
            base in setOf(1, 2, 24) && b.onset == RIEUL -> {
                a.coda = IEUNG_CODA
                b.onset = NIEUN
            }
            base in NASAL_D && b.onset in NASAL_NEXT -> a.coda = NIEUN_CODA
            base in NASAL_B && b.onset in NASAL_NEXT -> a.coda = MIEUM_CODA
            coda == NIEUN_CODA && b.onset == RIEUL -> {
                a.coda = RIEUL_CODA
                b.onset = RIEUL
            }
            coda == RIEUL_CODA && b.onset == NIEUN -> b.onset = RIEUL
            coda in setOf(MIEUM_CODA, IEUNG_CODA) && b.onset == RIEUL -> b.onset = NIEUN
        }
    }

    private fun baseCoda(coda: Int): Int = when (coda) {
        3, 5, 6 -> 1
        9, 10, 11, 13, 15 -> 8
        12, 14 -> 17
        18 -> 17
        else -> coda
    }

    private fun liaisonOnset(coda: Int): Int = when (coda) {
        1, 2, 24 -> KIYEOK
        4 -> NIEUN
        7, 19, 20, 22, 23, 25, 27 -> TIKEUT
        8 -> RIEUL
        16 -> MIEUM
        17, 18 -> PIEUP
        21 -> IEUNG
        else -> KIYEOK
    }

    private fun spell(s: Syl): String = ONSET[s.onset] + VOWEL[s.vowel] + CODA[s.coda]

    private const val KIYEOK = 0
    private const val NIEUN = 2
    private const val TIKEUT = 3
    private const val RIEUL = 5
    private const val MIEUM = 6
    private const val PIEUP = 7
    private const val IEUNG = 11
    private const val CIEUC = 12
    private const val CHIEUCH = 14
    private const val KHIEUKH = 15
    private const val THIEUTH = 16
    private const val PHIEUPH = 17
    private const val HIEUT = 18
    private const val NIEUN_CODA = 4
    private const val RIEUL_CODA = 8
    private const val MIEUM_CODA = 16
    private const val IEUNG_CODA = 21

    private val NASAL_G = setOf(1, 2, 24)
    private val NASAL_D = setOf(7, 19, 20, 22, 23, 25, 27)
    private val NASAL_B = setOf(17, 18)
    private val NASAL_NEXT = setOf(NIEUN, MIEUM)

    private val ONSET = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h",
    )
    private val VOWEL = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo",
        "u", "wo", "we", "wi", "yu", "eu", "ui", "i",
    )
    private val CODA = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l",
        "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t",
    )
}
