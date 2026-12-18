package com.ghazal.app

import android.content.Context
import org.json.JSONObject

/** One sound the learner got wrong, described in a way a beginner can act on. */
data class SoundFix(
    val want: String,
    val said: String?,
    val missing: Boolean = false,
    val extra: Boolean = false
)

data class WordCheck(val word: String, val ok: Boolean, val known: Boolean, val fix: SoundFix?)

data class PronResult(val score: Int, val heard: String, val words: List<WordCheck>) {
    val fix: WordCheck? get() = words.firstOrNull { !it.ok }
}

/**
 * Offline pronunciation check. The dictionary says which sounds a word is made of, so a word
 * the recogniser heard differently can be explained by the sound that differs. When a word is
 * not in the dictionary nothing is claimed about its sounds - the word itself is named instead.
 */
object Pron {

    private var dict: Map<String, List<String>> = emptyMap()
    private var ready = false

    fun load(ctx: Context) {
        if (ready) return
        ready = true
        try {
            val raw = ctx.assets.open("pron.json").bufferedReader().use { it.readText() }
            val words = JSONObject(raw).getJSONObject("words")
            val m = HashMap<String, List<String>>(words.length() * 2)
            words.keys().forEach { k ->
                val a = words.getJSONArray(k)
                val list = ArrayList<String>(a.length())
                for (i in 0 until a.length()) list.add(a.getString(i))
                m[k] = list
            }
            dict = m
        } catch (e: Exception) {
            dict = emptyMap()
        }
    }

    fun phones(word: String): List<String>? = dict[word.lowercase().trim { it <= ' ' || it in ".,?!;:\"'" }]

    private fun tokens(text: String): List<String> =
        Regex("[a-zA-Z]+(?:'[a-zA-Z]+)?").findAll(text).map { it.value.lowercase() }.toList()

    /** align two sequences; pairs are (expected, heard), null where one side has nothing */
    private fun <T> align(a: List<T>, b: List<T>, same: (T, T) -> Boolean): List<Pair<T?, T?>> {
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) for (j in 1..m) {
            val cost = if (same(a[i - 1], b[j - 1])) 0 else 1
            dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
        }
        val out = ArrayList<Pair<T?, T?>>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + if (same(a[i - 1], b[j - 1])) 0 else 1) {
                out.add(a[i - 1] to b[j - 1]); i--; j--
            } else if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
                out.add(a[i - 1] to null); i--
            } else {
                out.add(null to b[j - 1]); j--
            }
        }
        out.reverse()
        return out
    }

    fun score(expected: String, heard: String): PronResult {
        val exp = tokens(expected)
        val got = tokens(heard)
        if (exp.isEmpty()) return PronResult(0, heard, emptyList())
        val checks = ArrayList<WordCheck>()
        align(exp, got) { x, y -> x == y }.forEach { (e, h) ->
            when {
                e == null && h != null -> checks.add(WordCheck(h, false, false, null))
                e != null && h == null -> {
                    val p = phones(e)
                    checks.add(
                        WordCheck(e, false, p != null,
                            if (p == null) null else SoundFix(p.joinToString(" "), null, missing = true))
                    )
                }
                e != null && h != null -> {
                    if (e == h) {
                        checks.add(WordCheck(e, true, true, null))
                    } else {
                        val want = phones(e)
                        val said = phones(h)
                        checks.add(WordCheck(e, false, want != null && said != null, compare(want, said)))
                    }
                }
            }
        }
        val good = checks.count { it.ok }
        val score = Math.round(100f * good / checks.size)
        return PronResult(score, heard, checks)
    }

    private fun compare(want: List<String>?, said: List<String>?): SoundFix? {
        if (want == null || said == null) return null
        val pairs = align(want, said) { x, y -> x == y }
        // a swapped sound is the useful case: say which sound should have been there
        pairs.firstOrNull { (w, s) -> w != null && s != null }?.let { (w, s) ->
            return SoundFix(w!!, s, false, false)
        }
        pairs.firstOrNull { (w, s) -> w != null && s == null }?.let { (w, _) ->
            return SoundFix(w!!, null, missing = true)
        }
        pairs.firstOrNull { (w, s) -> w == null && s != null }?.let { (_, s) ->
            return SoundFix(s!!, null, extra = true)
        }
        return null
    }

    /** how a sound is described to a beginner: an english example plus a short arabic hint */
    fun hint(ipa: String): Pair<String, String> = HINTS[ipa] ?: ("" to "")

    fun sentence(result: PronResult): String {
        val w = result.fix ?: return ""
        val f = w.fix
        if (f == null) return "كلمة «${w.word}» مش واضحة. جرّب تقولها تاني."
        if (f.extra) {
            val (ex, h) = hint(f.want)
            return "في صوت زيادة «${f.want}»${if (ex.isNotBlank()) " زي في $ex" else ""}. ${h}"
        }
        if (f.missing) {
            val (ex, h) = hint(f.want)
            return "ناقص صوت «${f.want}»${if (ex.isNotBlank()) " زي في $ex" else ""}. ${h}"
        }
        val (ex, h) = hint(f.want)
        val said = f.said?.let { s ->
            val (sex, _) = hint(s)
            " إنت قلت «$s»" + (if (sex.isNotBlank()) " زي في $sex" else "")
        } ?: ""
        val want = "المطلوب «${f.want}»" + (if (ex.isNotBlank()) " زي في $ex" else "")
        return "$want،$said. $h"
    }

    private val HINTS: Map<String, Pair<String, String>> = mapOf(
        "θ" to ("three" to "ث: طرف لسانك بين سنانك، من غير صوت"),
        "ð" to ("this" to "ذ: زي ث بس بصوت"),
        "t" to ("tea" to "ت: لسانك على سقف بقك وبعدين ينزل"),
        "d" to ("day" to "د"),
        "s" to ("see" to "س: صفير رفيع من غير صوت"),
        "z" to ("zoo" to "ز: زي س بس بصوت"),
        "p" to ("pen" to "پ: الشفتين يقفلوا ويفتحوا من غير صوت"),
        "b" to ("book" to "ب: زي پ بس بصوت"),
        "v" to ("very" to "ڤ: سنانك فوق شفتك السفلى"),
        "f" to ("fish" to "ف: زي ڤ من غير صوت"),
        "dʒ" to ("job" to "ج: زي الجيم المصرية في «جميل»"),
        "ʒ" to ("measure" to "ج خفيفة: زي في measure"),
        "tʃ" to ("chair" to "تش: زي في chair"),
        "ʃ" to ("she" to "ش: زي في she"),
        "k" to ("cat" to "ك: من الزور، من غير صوت"),
        "ɡ" to ("go" to "ج قوية: زي في go"),
        "h" to ("hat" to "ه: نفس خارج"),
        "l" to ("like" to "ل: لسانك يلمس سقف بقك"),
        "m" to ("man" to "م: الشفتين مقفولين"),
        "n" to ("no" to "ن: لسانك على سقف بقك"),
        "ŋ" to ("sing" to "ن غنّاء: زي آخر sing، من غير ج"),
        "ɹ" to ("red" to "ر إنجليزي: اللسان مش بيرتعش"),
        "r" to ("red" to "ر إنجليزي: اللسان مش بيرتعش"),
        "w" to ("we" to "و: الشفتين مستديرين"),
        "j" to ("yes" to "ي"),
        "ɪ" to ("sit" to "كسرة قصيرة زي في sit"),
        "iː" to ("see" to "ي طويلة زي في see"),
        "e" to ("bed" to "فتحة قصيرة زي في bed"),
        "æ" to ("cat" to "a مفتوحة: الفم واسع زي في cat"),
        "ʌ" to ("cup" to "a قصيرة من الزور زي في cup"),
        "ɑ" to ("car" to "a طويلة مفتوحة زي في car"),
        "ɔ" to ("more" to "o مفتوحة زي في more"),
        "oʊ" to ("go" to "او زي في go"),
        "uː" to ("food" to "و طويلة زي في food"),
        "ʊ" to ("book" to "و قصيرة زي في book"),
        "ə" to ("about" to "صوت خفيف ساكن زي أول about"),
        "əɹ" to ("under" to "ar خفيفة في آخر الكلمة زي under"),
        "ɜːɹ" to ("bird" to "إيه ممدودة زي في bird"),
        "eɪ" to ("day" to "إيه زي في day"),
        "aɪ" to ("my" to "آي زي في my"),
        "aʊ" to ("now" to "آو زي في now"),
        "ɔɪ" to ("boy" to "أوي زي في boy")
    )
}
