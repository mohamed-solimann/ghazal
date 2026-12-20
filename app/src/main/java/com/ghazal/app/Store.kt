package com.ghazal.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    var seen: Int = 0,
    var ex: String = "",
    var exAr: String = ""
)

data class LessonRec(var done: Boolean = false, var best: Int = 0, var attempts: Int = 0)

data class SavedWord(val en: String, val ar: String, val pos: String = "", val added: Long = 0L)

class AppState {
    var xp: Int = 0
    var streak: Int = 0
    var best: Int = 0
    var goal: Int = 50
    var lastDay: String = ""
    var name: String = "محمد"
    var speakMeaning: Boolean = false
    var xpBase: Int = 0
    var placementDone: Boolean = false
    var startUnit: Int = 1
    var track: String = ""
    var trackAt: Long = 0L
    /** seconds actually studied, per day; the daily goal and the streak are counted from this */
    val studySec: MutableMap<String, Int> = mutableMapOf()
    val xpEvents: MutableMap<String, Int> = mutableMapOf()
    val days: MutableMap<String, Int> = mutableMapOf()
    val lessons: MutableMap<String, LessonRec> = mutableMapOf()
    val cards: MutableMap<String, Card> = mutableMapOf()
    val badges: MutableSet<String> = mutableSetOf()
    val badgeDates: MutableMap<String, Long> = mutableMapOf()
    val saved: MutableMap<String, SavedWord> = mutableMapOf()

    fun bump(): AppState {
        val n = AppState()
        n.xp = xp; n.streak = streak; n.best = best; n.goal = goal; n.lastDay = lastDay
        n.name = name; n.speakMeaning = speakMeaning; n.xpBase = xpBase
        n.placementDone = placementDone; n.startUnit = startUnit
        n.track = track; n.trackAt = trackAt
        n.studySec.putAll(studySec)
        n.xpEvents.putAll(xpEvents)
        n.days.putAll(days); n.lessons.putAll(lessons); n.cards.putAll(cards); n.badges.addAll(badges)
        n.badgeDates.putAll(badgeDates); n.saved.putAll(saved)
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
    Badge("ten", "10 دروس", "خلصت 10 دروس", "10"),
    Badge("unit1", "وحدة كاملة", "خلصت وحدة كاملة", "وحدة"),
    Badge("words50", "50 كلمة", "حفظت 50 كلمة", "50"),
    Badge("words150", "150 كلمة", "حفظت 150 كلمة", "150"),
    Badge("streak3", "3 أيام", "3 أيام متصلة", "3"),
    Badge("streak7", "أسبوع", "7 أيام متصلة", "7"),
    Badge("perfect", "علامة كاملة", "100% في اختبار", "100"),
    Badge("xp500", "500 نقطة", "جمعت 500 نقطة", "500"),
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
        val raw = prefs.getString("state", null) ?: return AppState()
        return try {
            parse(JSONObject(raw))
        } catch (e: Exception) {
            AppState()
        }
    }

    fun parse(o: JSONObject): AppState {
        val s = AppState()
        s.xp = o.optInt("xp", 0)
        s.streak = o.optInt("streak", 0)
        s.best = o.optInt("best", 0)
        s.goal = o.optInt("goal", 50)
        s.lastDay = o.optString("lastDay", "")
        s.name = o.optString("name", "محمد").ifBlank { "محمد" }
        s.speakMeaning = o.optBoolean("speakMeaning", false)
        s.xpBase = o.optInt("xpBase", 0)
        s.placementDone = o.optBoolean("placementDone", false)
        s.startUnit = o.optInt("startUnit", 1).coerceAtLeast(1)
        s.track = o.optString("track", "")
        s.trackAt = o.optLong("trackAt", 0L)
        o.optJSONObject("studySec")?.let { d -> d.keys().forEach { k -> s.studySec[k] = d.optInt(k, 0) } }
        o.optJSONObject("xpEvents")?.let { d ->
            d.keys().forEach { k -> s.xpEvents[k] = d.optInt(k, 0) }
        }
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
                    c.optInt("unit"), c.optInt("box"), c.optLong("due"), c.optInt("seen"),
                    c.optString("ex"), c.optString("exAr")
                )
            }
        }
        o.optJSONArray("badges")?.let { a ->
            for (i in 0 until a.length()) s.badges.add(a.getString(i))
        }
        o.optJSONObject("badgeDates")?.let { d ->
            d.keys().forEach { k -> s.badgeDates[k] = d.optLong(k, 0L) }
        }
        o.optJSONObject("saved")?.let { d ->
            d.keys().forEach { k ->
                val w = d.getJSONObject(k)
                s.saved[k] = SavedWord(w.optString("en"), w.optString("ar"), w.optString("pos"), w.optLong("added"))
            }
        }
        // old installs carry one running number: keep it as a base so nothing is lost or double counted
        if (s.xpEvents.isEmpty() && s.xp > 0 && s.xpBase == 0) s.xpBase = s.xp
        s.xp = s.xpBase + s.xpEvents.values.sum()
        return s
    }

    var onLocalChange: (() -> Unit)? = null

    fun save() {
        persist()
        state = state.bump()
        onLocalChange?.invoke()
    }

    private fun persist() {
        prefs.edit().putString("state", buildJson().toString()).apply()
    }

    fun buildJson(): JSONObject {
        val o = JSONObject()
        o.put("v", 2)
        o.put("xp", state.xpBase + state.xpEvents.values.sum())
        o.put("xpBase", state.xpBase)
        o.put("placementDone", state.placementDone)
        o.put("startUnit", state.startUnit)
        o.put("track", state.track)
        o.put("trackAt", state.trackAt)
        val ss = JSONObject()
        state.studySec.forEach { (k, v) -> ss.put(k, v) }
        o.put("studySec", ss)
        val xe = JSONObject()
        state.xpEvents.forEach { (k, v) -> xe.put(k, v) }
        o.put("xpEvents", xe)
        o.put("streak", state.streak)
        o.put("best", state.best)
        o.put("goal", state.goal)
        o.put("lastDay", state.lastDay)
        o.put("name", state.name)
        o.put("speakMeaning", state.speakMeaning)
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
                    .put("ex", c.ex).put("exAr", c.exAr)
            )
        }
        o.put("cards", cards)
        val b = JSONArray()
        state.badges.forEach { b.put(it) }
        o.put("badges", b)
        val bd = JSONObject()
        state.badgeDates.forEach { (k, v) -> bd.put(k, v) }
        o.put("badgeDates", bd)
        val sw = JSONObject()
        state.saved.forEach { (k, w) ->
            sw.put(k, JSONObject().put("en", w.en).put("ar", w.ar).put("pos", w.pos).put("added", w.added))
        }
        o.put("saved", sw)
        return o
    }

    /** Union this device's progress with the cloud copy; the rules live in StateJson. */
    fun mergeFrom(remote: JSONObject): JSONObject {
        val merged = StateJson.merge(buildJson(), remote)
        val s = try {
            parse(merged)
        } catch (e: Exception) {
            return buildJson()
        }
        state = s
        persist()
        return merged
    }

    /* ---------- cards ---------- */

    fun ensureCards(vocab: List<Word>) {
        var changed = false
        vocab.forEach { w ->
            val k = w.en.lowercase()
            val existing = state.cards[k]
            if (existing == null) {
                state.cards[k] = Card(w.en, w.ar, w.pos, w.unit, ex = w.ex, exAr = w.exAr)
                changed = true
            } else {
                if (existing.ar != w.ar) {
                    existing.ar = w.ar
                    changed = true
                }
                if (existing.ex != w.ex || existing.exAr != w.exAr) {
                    existing.ex = w.ex
                    existing.exAr = w.exAr
                    changed = true
                }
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

    /* ---------- word bank ---------- */

    fun isSaved(en: String): Boolean = state.saved.containsKey(en.trim().lowercase())

    fun toggleSaved(en: String, ar: String, pos: String = "") {
        val k = en.trim().lowercase()
        if (state.saved.containsKey(k)) state.saved.remove(k)
        else state.saved[k] = SavedWord(en.trim(), ar.trim(), pos, System.currentTimeMillis())
        save()
    }

    fun savedWords(): List<SavedWord> = state.saved.values.sortedByDescending { it.added }

    /** the learner picked a field: remember it, and let its words join the review cards */
    fun setTrack(id: String, vocab: List<Word> = emptyList()) {
        state.track = id
        state.trackAt = System.currentTimeMillis()
        if (vocab.isNotEmpty()) ensureCards(vocab)
        save()
    }

    fun setPlacement(unit: Int) {
        state.placementDone = true
        state.startUnit = unit.coerceAtLeast(1)
        save()
    }

    fun setSpeakMeaning(on: Boolean) {
        state.speakMeaning = on
        save()
    }

    fun setName(n: String) {
        state.name = n.trim()
        save()
    }

    fun badgeDate(id: String): Long = state.badgeDates[id] ?: 0L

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

    /* ---------- daily goal: ten minutes of real study, and the streak follows it ---------- */

    val goalMinutes: Int get() = 10
    fun goalSeconds(): Int = goalMinutes * 60
    fun todaySeconds(): Int = state.studySec[Clock.today()] ?: 0
    fun goalMet(): Boolean = todaySeconds() >= goalSeconds()
    fun goalMinutesDone(): Int = (todaySeconds() / 60).coerceAtMost(goalMinutes)

    /** called by the clock while a lesson, a test or a review is on screen */
    fun addStudySeconds(n: Int) {
        if (n <= 0) return
        val today = Clock.today()
        val total = (state.studySec[today] ?: 0) + n
        state.studySec[today] = total
        if (total >= goalSeconds() && state.lastDay != today) {
            state.streak = if (state.lastDay == Clock.yesterday()) state.streak + 1 else 1
            state.lastDay = today
            if (state.streak > state.best) state.best = state.streak
        }
        save()
    }

    fun addXp(amount: Int) {
        if (amount <= 0) return
        state.xpEvents[java.util.UUID.randomUUID().toString()] = amount
        state.xp += amount
        val today = Clock.today()
        state.days[today] = (state.days[today] ?: 0) + amount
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
            state.badgeDates[unlocked.id] = System.currentTimeMillis()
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
    private val clips = Clips(ctx)
    private var tts: TextToSpeech? = null
    private var ready = false
    private var arOk = false
    private val main = Handler(Looper.getMainLooper())
    private var queue: List<Pair<String, Locale>> = emptyList()
    private var at = 0
    private var token = 0
    var onQueueEnd: (() -> Unit)? = null

    /** true when the device actually has an arabic voice, so meaning playback is possible */
    val arabicVoice: Boolean get() = arOk

    init {
        tts = TextToSpeech(ctx) { status ->
            val e = tts
            if (status == TextToSpeech.SUCCESS && e != null) {
                e.language = Locale.US
                arOk = try {
                    e.isLanguageAvailable(Locale("ar")) >= TextToSpeech.LANG_AVAILABLE
                } catch (ex: Exception) {
                    false
                }
                e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { advance(id) }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { advance(id) }
                })
                ready = true
            }
        }
    }

    private fun advance(id: String?) {
        val parts = id?.split("-") ?: return
        if (parts.size < 3 || parts[0] != "q") return
        val t = parts[1].toIntOrNull() ?: return
        main.post { if (t == token) say(t) }
    }

    private fun say(t: Int) {
        val e = tts ?: return
        if (t != token) return
        if (at >= queue.size) {
            onQueueEnd?.invoke()
            return
        }
        val (text, lang) = queue[at]
        at += 1
        e.setLanguage(lang)
        e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "q-$t-$at")
    }

    fun speak(text: String, slow: Boolean = false) {
        // course words and sentences have a real recorded voice; only unknown text uses the phone
        if (!slow && clips.play(text)) return
        val engine = tts ?: return
        if (!ready) return
        token += 1
        queue = emptyList()
        engine.stop()
        engine.setLanguage(Locale.US)
        engine.setSpeechRate(if (slow) 0.62f else 0.92f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "one")
    }

    /** play a whole list in order; withMeaning adds the arabic after each english word */
    fun playAll(items: List<Pair<String, String>>, withMeaning: Boolean) {
        val engine = tts ?: return
        if (!ready) return
        val list = mutableListOf<Pair<String, Locale>>()
        items.forEach { (en, ar) ->
            if (en.isNotBlank()) list.add(en to Locale.US)
            if (withMeaning && arOk && ar.isNotBlank()) list.add(ar to Locale("ar"))
        }
        if (list.isEmpty()) return
        token += 1
        queue = list
        at = 0
        engine.stop()
        engine.setSpeechRate(0.92f)
        say(token)
    }

    fun stop() {
        token += 1
        queue = emptyList()
        tts?.stop()
        clips.stop()
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
        clips.shutdown()
    }

    /** how many course clips are on the device */
    fun clipCount(): Int = clips.count()
}
