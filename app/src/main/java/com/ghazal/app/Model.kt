package com.ghazal.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Word(
    val en: String,
    val ar: String,
    val pos: String,
    val unit: Int = 0,
    val ex: String = "",
    val exAr: String = ""
)
data class DLine(val who: String, val en: String, val ar: String)
data class Question(val q: String, val opts: List<String>, val a: Int, val why: String)

sealed class Block {
    data class Para(val text: String, val lead: Boolean = false) : Block()
    data class Rule(val text: String) : Block()
    data class Note(val text: String) : Block()
    data class Table(val head: List<String>, val rows: List<List<String>>) : Block()
    data class Ex(val items: List<Word>) : Block()
    data class Words(val items: List<Word>) : Block()
    data class Dialogue(val lines: List<DLine>) : Block()
    data class Listen(val en: String, val ar: String, val hint: String) : Block()
    data class Passage(val title: String, val paras: List<String>) : Block()
}

data class Lesson(
    val id: String,
    val type: String,
    val title: String,
    val titleEn: String,
    val minutes: Int,
    val goal: String,
    val blocks: List<Block>,
    val quiz: List<Question>
)

data class CourseUnit(
    val id: String,
    val num: Int,
    val title: String,
    val titleEn: String,
    val desc: String,
    val lessons: List<Lesson>
)

data class Level(val code: String, val title: String, val desc: String, val units: List<CourseUnit>)

data class Course(val levels: List<Level>, val extra: List<Word>) {
    val a1: Level get() = levels[0]
    fun allLessons(): List<Lesson> = a1.units.flatMap { it.lessons }
    fun lesson(id: String): Lesson? = allLessons().firstOrNull { it.id == id }
    fun unitOf(lessonId: String): CourseUnit? = a1.units.firstOrNull { u -> u.lessons.any { it.id == lessonId } }
    fun unit(id: String): CourseUnit? = a1.units.firstOrNull { it.id == id }

    /** every vocabulary card: words inside lessons first, then the extra bank */
    fun vocab(): List<Word> {
        val out = LinkedHashMap<String, Word>()
        a1.units.forEach { u ->
            u.lessons.forEach { l ->
                l.blocks.forEach { b ->
                    if (b is Block.Words) b.items.forEach { w ->
                        val k = w.en.lowercase()
                        if (!out.containsKey(k)) out[k] = w.copy(unit = u.num)
                    }
                }
            }
        }
        extra.forEach { w ->
            val k = w.en.lowercase()
            if (!out.containsKey(k)) out[k] = w
        }
        return out.values.toList()
    }
}

/* ---------- text helpers ---------- */

private const val AR_DIGITS = "٠١٢٣٤٥٦٧٨٩"
private const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

/** one number system everywhere: western digits, also inside arabic copy */
fun westernDigits(raw: String): String {
    var bad = false
    for (c in raw) if (AR_DIGITS.indexOf(c) >= 0 || FA_DIGITS.indexOf(c) >= 0) { bad = true; break }
    if (!bad) return raw
    val sb = StringBuilder(raw.length)
    for (c in raw) {
        val a = AR_DIGITS.indexOf(c)
        val f = if (a < 0) FA_DIGITS.indexOf(c) else -1
        val d = if (a >= 0) a else f
        if (d >= 0) sb.append(('0' + d)) else sb.append(c)
    }
    return sb.toString()
}

private val TAGS = Regex("<[^>]+>")
private val EN_SPAN = Regex("<span class=\"en\">(.*?)</span>", RegexOption.DOT_MATCHES_ALL)
private val LATIN = Regex("([A-Za-z][A-Za-z0-9 _.,'\"?!;:()/&+\\-]*)")

/** strip the little HTML the content carries, then isolate latin runs so bidi keeps them together */
fun fmt(raw: String): String {
    var s = raw
    s = s.replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n")
    s = TAGS.replace(s, "")
    s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'")
    s = westernDigits(s)
    return LATIN.replace(s) { m -> "\u2066" + m.value + "\u2069" }
}

fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it, "") }

/** one piece of a mixed sentence: english pieces must be laid out ltr on their own */
data class Seg(val latin: Boolean, val text: String)

private val LATIN_SEG = Regex("[A-Za-z0-9][A-Za-z0-9 _.,'\"?!;:()/&+\\-]*")

/** markup-free plain text, for fields that are rendered as one run */
fun plain(raw: String): String {
    var s = raw.replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n")
    s = TAGS.replace(s, "")
    s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'")
    return westernDigits(s)
}

fun segments(raw: String): List<Seg> {
    var s = raw.replace("<br>", "\n").replace("<br/>", "\n").replace("<br />", "\n")
    s = TAGS.replace(s, "")
    s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'")
    s = westernDigits(s)
    val out = mutableListOf<Seg>()
    var last = 0
    for (m in LATIN_SEG.findAll(s)) {
        if (m.range.first > last) out.add(Seg(false, s.substring(last, m.range.first)))
        out.add(Seg(true, m.value))
        last = m.range.last + 1
    }
    if (last < s.length) out.add(Seg(false, s.substring(last)))
    return out
}

object CourseRepo {
    fun load(ctx: Context): Course {
        val raw = ctx.assets.open("course.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val levels = mutableListOf<Level>()
        val arr = root.getJSONArray("levels")
        for (i in 0 until arr.length()) {
            val l = arr.getJSONObject(i)
            val units = mutableListOf<CourseUnit>()
            val ua = l.optJSONArray("units") ?: JSONArray()
            for (j in 0 until ua.length()) units.add(parseUnit(ua.getJSONObject(j)))
            levels.add(Level(l.getString("code"), l.getString("title"), l.getString("desc"), units))
        }
        val extra = mutableListOf<Word>()
        val ea = root.optJSONArray("extra") ?: JSONArray()
        for (i in 0 until ea.length()) {
            val w = ea.getJSONObject(i)
            extra.add(
                Word(
                    w.getString("en"), w.getString("ar"), w.optString("pos", ""), w.optInt("unit", 0),
                    w.optString("ex", ""), w.optString("exAr", "")
                )
            )
        }
        return Course(levels, extra)
    }

    private fun parseUnit(o: JSONObject): CourseUnit {
        val lessons = mutableListOf<Lesson>()
        val la = o.getJSONArray("lessons")
        for (i in 0 until la.length()) lessons.add(parseLesson(la.getJSONObject(i)))
        return CourseUnit(
            o.getString("id"), o.getInt("num"), o.getString("title"),
            o.optString("titleEn", ""), o.optString("desc", ""), lessons
        )
    }

    private fun parseLesson(o: JSONObject): Lesson {
        val blocks = mutableListOf<Block>()
        val ba = o.getJSONArray("blocks")
        for (i in 0 until ba.length()) parseBlock(ba.getJSONObject(i))?.let { blocks.add(it) }
        val quiz = mutableListOf<Question>()
        val qa = o.getJSONArray("quiz")
        for (i in 0 until qa.length()) {
            val q = qa.getJSONObject(i)
            quiz.add(Question(q.getString("q"), q.getJSONArray("opts").strings(), q.getInt("a"), q.optString("why", "")))
        }
        return Lesson(
            o.getString("id"), o.optString("type", "grammar"), o.getString("title"),
            o.optString("titleEn", ""), o.optInt("minutes", 8), o.optString("goal", ""), blocks, quiz
        )
    }

    private fun parseBlock(o: JSONObject): Block? = when (o.optString("t")) {
        "lead" -> Block.Para(o.optString("text"), true)
        "p" -> Block.Para(o.optString("text"), false)
        "rule" -> Block.Rule(o.optString("text"))
        "note" -> Block.Note(o.optString("text"))
        "table" -> {
            val head = o.getJSONArray("head").strings()
            val rows = mutableListOf<List<String>>()
            val ra = o.getJSONArray("rows")
            for (i in 0 until ra.length()) rows.add(ra.getJSONArray(i).strings())
            Block.Table(head, rows)
        }
        "ex", "words" -> {
            val items = mutableListOf<Word>()
            val ia = o.getJSONArray("items")
            for (i in 0 until ia.length()) {
                val w = ia.getJSONObject(i)
                items.add(
                    Word(
                        w.getString("en"), w.getString("ar"), w.optString("pos", ""), 0,
                        w.optString("ex", ""), w.optString("exAr", "")
                    )
                )
            }
            if (o.optString("t") == "ex") Block.Ex(items) else Block.Words(items)
        }
        "dialogue" -> {
            val lines = mutableListOf<DLine>()
            val la2 = o.getJSONArray("lines")
            for (i in 0 until la2.length()) {
                val d = la2.getJSONObject(i)
                lines.add(DLine(d.optString("who", "A"), d.getString("en"), d.optString("ar", "")))
            }
            Block.Dialogue(lines)
        }
        "listen" -> Block.Listen(o.optString("en"), o.optString("ar"), o.optString("hint"))
        "passage" -> Block.Passage(o.optString("title"), o.getJSONArray("paras").strings())
        else -> null
    }
}

fun typeLabel(t: String): String = when (t) {
    "grammar" -> "قواعد"
    "vocab" -> "كلمات"
    "reading" -> "قراءة"
    "listening" -> "استماع"
    else -> "درس"
}
