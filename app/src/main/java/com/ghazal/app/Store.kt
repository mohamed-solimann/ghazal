package com.ghazal.app

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Card(
    val en: String,
    var ar: String,
    val pos: String,
    val unit: Int = 0,
    var box: Int = 0,
    var due: Long = 0L,
    var seen: Int = 0
)

data class LessonRec(var done: Boolean = false, var best: Int = 0, var attempts: Int = 0)

class AppState {
    var xp: Int = 0
    var streak: Int = 0
    var best: Int = 0
    var goal: Int = 50
    var lastDay: String = ""
    val days: MutableMap<String, Int> = mutableMapOf()
    val lessons: MutableMap<String, LessonRec> = mutableMapOf()
    val cards: MutableMap<String, Card> = mutableMapOf()
    val badges: MutableSet<String> = mutableSetOf()

    fun bump(): AppState {
        val n = AppState()
        n.xp = xp; n.streak = streak; n.best = best; n.goal = goal; n.lastDay = lastDay
        n.days.putAll(days); n.lessons.putAll(lessons); n.cards.putAll(cards); n.badges.addAll(badges)
        return n
    }
}

object Clock {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fun today(): String = fmt.format(Date())
    fun yesterday(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        return fmt.format(c.time)
    }
    fun addDays(n: Int): Long = System.currentTimeMillis() + n * 86_400_000L
    fun daysAgo(n: Int): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -n)
        return fmt.format(c.time)
    }
}

val BOXES = intArrayOf(0, 1, 3, 7, 16, 35)

data class Badge(val id: String, val title: String, val desc: String, val mark: String)

val BADGES = listOf(
    Badge("first", "أول خطوة", "خلصت أول درس", "1"),
    Badge("ten", "عشرة دروس", "خلصت ١٠ دروس", "10"),
    Badge("unit1", "وحدة كاملة", "خلصت وحدة كاملة", "وحدة"),
    Badge("words50", "٥٠ كلمة", "حفظت ٥٠ كلمة", "50"),
    Badge("words150", "١٥٠ كلمة", "حفظت ١٥٠ كلمة", "150"),
    Badge("streak3", "٣ أيام", "٣ أيام متصلة", "3"),
    Badge("streak7", "أسبوع", "٧ أيام متصلة", "7"),
    Badge("perfect", "علامة كاملة", "١٠٠٪ في اختبار", "100"),
    Badge("xp500", "٥٠٠ نقطة", "جمعت ٥٠٠ نقطة", "500"),
    Badge("a1", "A1 كامل", "خلصت مستوى A1", "A1")
)

class Store(private val ctx: Context) {

    var state by mutableStateOf(AppState())
        private set

    private val prefs = ctx.getSharedPreferences("ghazal", Context.MODE_PRIVATE)

    init {
        state = load()
    }

    /* ---------- persistence ---------- */

    private fun load(): AppState {
        val s = AppState()
        val raw = prefs.getString("state", null) ?: return s
        try {
            val o = JSONObject(raw)
            s.xp = o.optInt("xp", 0)
            s.streak = o.optInt("streak", 0)
            s.best = o.optInt("best", 0)
            s.goal = o.optInt("goal", 50)
            s.lastDay = o.optString("lastDay", "")
            o.optJSONObject("days")?.let { d ->
                d.keys().forEach { k -> s.days[k] = d.optInt(k, 0) }
            }
            o.optJSONObject("lessons")?.let { d ->
                d.keys().forEach { k ->
                    val l = d.getJSONObject(k)
                    s.lessons[k] = LessonRec(l.optBoolean("done"), l.optInt("best"), l.optInt("attempts"))
                }
            }
            o.optJSONObject("cards")?.let { d ->
                d.keys().forEach { k ->
                    val c = d.getJSONObject(k)
                    s.cards[k] = Card(
                        c.optString("en"), c.optString("ar"), c.optString("pos"),
                        c.optInt("unit"), c.optInt("box"), c.optLong("due"), c.optInt("seen")
                    )
                }
            }
            o.optJSONArray("badges")?.let { a ->
                for (i in 0 until a.length()) s.badges.add(a.getString(i))
            }
        } catch (e: Exception) {
            return AppState()
        }
        return s
    }

    fun save() {
        persist()
        state = state.bump()
    }

    private fun persist() {
        val o = JSONObject()
        o.put("xp", state.xp)
        o.put("streak", state.streak)
        o.put("best", state.best)
        o.put("goal", state.goal)
        o.put("lastDay", state.lastDay)
        val days = JSONObject()
        state.days.forEach { (k, v) -> days.put(k, v) }
        o.put("days", days)
        val lessons = JSONObject()
        state.lessons.forEach { (k, v) ->
            lessons.put(k, JSONObject().put("done", v.done).put("best", v.best).put("attempts", v.attempts))
        }
        o.put("lessons", lessons)
        val cards = JSONObject()
        state.cards.forEach { (k, c) ->
            cards.put(
                k,
                JSONObject().put("en", c.en).put("ar", c.ar).put("pos", c.pos)
                    .put("unit", c.unit).put("box", c.box).put("due", c.due).put("seen", c.seen)
            )
        }
        o.put("cards", cards)
        val b = JSONArray()
        state.badges.forEach { b.put(it) }
        o.put("badges", b)
        prefs.edit().putString("state", o.toString()).apply()
    }

    /* ---------- cards ---------- */

    fun ensureCards(vocab: List<Word>) {
        var changed = false
        vocab.forEach { w ->
            val k = w.en.lowercase()
            val existing = state.cards[k]
            if (existing == null) {
                state.cards[k] = Card(w.en, w.ar, w.pos, w.unit)
                changed = true
            } else if (existing.ar != w.ar) {
                existing.ar = w.ar
                changed = true
            }
        }
        if (changed) save()
    }

    fun dueCards(): List<Card> {
        val now = System.currentTimeMillis()
        return state.cards.values.filter { it.seen > 0 && it.due <= now }
            .sortedWith(compareBy({ it.due }, { it.box }))
    }

    fun newCards(limit: Int): List<Card> =
        state.cards.values.filter { it.seen == 0 }.sortedBy { it.unit }.take(limit)

    fun learnedCount(): Int = state.cards.values.count { it.seen > 0 }
    fun masteredCount(): Int = state.cards.values.count { it.box >= 4 }

    /* ---------- progress ---------- */

    fun lessonDone(id: String): Boolean = state.lessons[id]?.done == true

    fun unitProgress(u: CourseUnit): Float =
        if (u.lessons.isEmpty()) 0f else u.lessons.count { lessonDone(it.id) }.toFloat() / u.lessons.size

    fun courseProgress(course: Course): Float {
        val all = course.allLessons()
        if (all.isEmpty()) return 0f
        return all.count { lessonDone(it.id) }.toFloat() / all.size
    }

    fun todayXp(): Int = state.days[Clock.today()] ?: 0

    fun addXp(amount: Int) {
        if (amount <= 0) return
        state.xp += amount
        val today = Clock.today()
        state.days[today] = (state.days[today] ?: 0) + amount
        if (state.lastDay != today) {
            state.streak = if (state.lastDay == Clock.yesterday()) state.streak + 1 else 1
            state.lastDay = today
            if (state.streak > state.best) state.best = state.streak
        }
        save()
    }

    fun recordQuiz(lesson: Lesson, score: Int) {
        val rec = state.lessons[lesson.id] ?: LessonRec()
        rec.attempts += 1
        if (score > rec.best) rec.best = score
        if (score >= 60) rec.done = true
        state.lessons[lesson.id] = rec
        save()
    }

    fun grade(card: Card, kind: String) {
        card.seen += 1
        when (kind) {
            "again" -> {
                card.box = 0
                card.due = System.currentTimeMillis() + 3_600_000L
            }
            "good" -> {
                card.box = (card.box + 1).coerceAtMost(5)
                card.due = Clock.addDays(BOXES[card.box])
            }
            else -> {
                card.box = (card.box + 2).coerceAtMost(5)
                card.due = Clock.addDays(BOXES[card.box])
            }
        }
        save()
    }

    fun checkBadges(course: Course): Badge? {
        val unlocked = BADGES.firstOrNull { b ->
            !state.badges.contains(b.id) && when (b.id) {
                "first" -> course.allLessons().count { lessonDone(it.id) } >= 1
                "ten" -> course.allLessons().count { lessonDone(it.id) } >= 10
                "unit1" -> course.a1.units.any { u -> u.lessons.all { lessonDone(it.id) } }
                "words50" -> learnedCount() >= 50
                "words150" -> learnedCount() >= 150
                "streak3" -> state.best >= 3
                "streak7" -> state.best >= 7
                "perfect" -> state.lessons.values.any { it.best >= 100 }
                "xp500" -> state.xp >= 500
                "a1" -> course.allLessons().all { lessonDone(it.id) }
                else -> false
            }
        }
        if (unlocked != null) {
            state.badges.add(unlocked.id)
            save()
        }
        return unlocked
    }

    fun reset() {
        prefs.edit().remove("state").apply()
        state = AppState()
    }
}

class TtsEngine(ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ready = true
            }
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        val engine = tts ?: return
        if (!ready) return
        engine.stop()
        engine.setSpeechRate(if (slow) 0.62f else 0.92f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ghazal")
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}
