package com.ghazal.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The promise: two phones used offline cannot lose each other's work when they meet.
 * Each test is one way a learner could lose progress if the merge were wrong.
 */
class MergeTest {

    private fun phone(points: List<Int> = emptyList(), who: String = "a"): JSONObject {
        val o = JSONObject()
        val ev = JSONObject()
        // real event ids are unique per phone, so the same word never collides
        points.forEachIndexed { i, p -> ev.put("$who-e$i", p) }
        o.put("xpEvents", ev)
        o.put("xpBase", 0)
        o.put("xp", points.sum())
        o.put("days", JSONObject())
        o.put("lessons", JSONObject())
        o.put("cards", JSONObject())
        o.put("badges", JSONArray())
        o.put("badgeDates", JSONObject())
        o.put("saved", JSONObject())
        o.put("name", "محمد")
        return o
    }

    @Test
    fun pointsFromBothPhonesAddUp() {
        val a = phone(listOf(10, 25))
        val b = phone(listOf(5, 5, 5), "b")
        val m = StateJson.merge(a, b)
        assertEquals(50, m.getInt("xp"))
    }

    @Test
    fun mergeIsIdempotent() {
        val a = phone(listOf(10, 25), "a")
        val b = phone(listOf(5), "b")
        val once = StateJson.merge(a, b)
        val twice = StateJson.merge(once, b)
        assertEquals(once.getInt("xp"), twice.getInt("xp"))
        assertEquals(once.toString(), twice.toString())
    }

    @Test
    fun mergeDoesNotDependOnOrder() {
        val a = phone(listOf(10), "a")
        a.getJSONObject("lessons").put("u1l1", JSONObject().put("done", true).put("best", 80).put("attempts", 1))
        val b = phone(listOf(20), "b")
        b.getJSONObject("lessons").put("u1l1", JSONObject().put("done", false).put("best", 100).put("attempts", 2))
        val ab = StateJson.merge(a, b)
        val ba = StateJson.merge(b, a)
        assertEquals(ab.getInt("xp"), ba.getInt("xp"))
        assertEquals(ab.getJSONObject("lessons").toString(), ba.getJSONObject("lessons").toString())
    }

    @Test
    fun aFinishedLessonStaysFinished() {
        val a = phone()
        a.getJSONObject("lessons").put("u1l1", JSONObject().put("done", true).put("best", 60).put("attempts", 1))
        val b = phone()
        b.getJSONObject("lessons").put("u1l1", JSONObject().put("done", false).put("best", 90).put("attempts", 2))
        val l = StateJson.merge(a, b).getJSONObject("lessons").getJSONObject("u1l1")
        assertTrue(l.getBoolean("done"))
        assertEquals(90, l.getInt("best"))
        assertEquals(2, l.getInt("attempts"))
    }

    @Test
    fun badgesAndSavedWordsFromBothPhonesSurvive() {
        val a = phone()
        a.getJSONArray("badges").put("first")
        a.getJSONObject("badgeDates").put("first", 1000L)
        a.getJSONObject("saved").put("book", JSONObject().put("en", "book").put("ar", "كتاب").put("added", 500L))
        val b = phone()
        b.getJSONArray("badges").put("streak3")
        b.getJSONObject("badgeDates").put("streak3", 2000L)
        b.getJSONObject("saved").put("tree", JSONObject().put("en", "tree").put("ar", "شجرة").put("added", 600L))
        val m = StateJson.merge(a, b)
        val badges = m.getJSONArray("badges")
        assertEquals(2, badges.length())
        assertEquals(2, m.getJSONObject("saved").length())
    }

    @Test
    fun theWordStudiedMoreKeepsItsSchedule() {
        val a = phone()
        a.getJSONObject("cards").put(
            "three",
            JSONObject().put("en", "three").put("ar", "تلاتة").put("seen", 4).put("box", 3).put("due", 9000L)
        )
        val b = phone()
        b.getJSONObject("cards").put(
            "three",
            JSONObject().put("en", "three").put("ar", "تلاتة").put("seen", 1).put("box", 1).put("due", 100L)
        )
        val c = StateJson.merge(a, b).getJSONObject("cards").getJSONObject("three")
        assertEquals(4, c.getInt("seen"))
        assertEquals(3, c.getInt("box"))
        assertEquals(9000L, c.getLong("due"))
    }

    @Test
    fun anOldInstallWithOneNumberIsNotDoubleCounted() {
        val old = JSONObject()
        old.put("xp", 500)
        val fresh = phone(listOf(10), "b")
        val m = StateJson.merge(old, fresh)
        assertEquals(510, m.getInt("xp"))
        // and merging the same old copy again changes nothing
        assertEquals(510, StateJson.merge(m, old).getInt("xp"))
    }

    @Test
    fun aTypedNameBeatsTheDefault() {
        val a = phone()
        val b = phone()
        b.put("name", "سارة")
        assertEquals("سارة", StateJson.merge(a, b).getString("name"))
        assertEquals("سارة", StateJson.merge(b, a).getString("name"))
    }

    @Test
    fun nothingIsLostWhenOnePhoneIsEmpty() {
        val a = phone(listOf(10, 20), "a")
        a.getJSONObject("lessons").put("u1l1", JSONObject().put("done", true).put("best", 70).put("attempts", 1))
        a.getJSONArray("badges").put("first")
        val empty = phone()
        val m = StateJson.merge(a, empty)
        assertEquals(30, m.getInt("xp"))
        assertTrue(m.getJSONObject("lessons").getJSONObject("u1l1").getBoolean("done"))
        assertEquals(1, m.getJSONArray("badges").length())
    }

    @Test
    fun theChosenFieldSurvivesAMergeAndTheNewestChoiceWins() {
        val a = phone()
        val b = phone()
        a.put("track", "telecom"); a.put("trackAt", 1000L)
        b.put("track", "sales"); b.put("trackAt", 2000L)
        // the newer pick wins, whichever side it came from
        assertEquals("sales", StateJson.merge(a, b).getString("track"))
        assertEquals("sales", StateJson.merge(b, a).getString("track"))
        // a phone that never picked a field cannot erase the other phone's choice
        val blank = phone()
        assertEquals("telecom", StateJson.merge(a, blank).getString("track"))
        assertEquals("telecom", StateJson.merge(blank, a).getString("track"))
    }
}
