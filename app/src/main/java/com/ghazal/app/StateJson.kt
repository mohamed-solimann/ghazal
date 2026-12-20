package com.ghazal.app

import org.json.JSONArray
import org.json.JSONObject

/**
 * The merge rules, as plain JSON in and plain JSON out, so they can be tested without a phone.
 *
 * Two phones can both be used offline and later meet in the cloud. Every rule here only keeps
 * or adds: nothing a learner did on either phone is ever dropped by the merge.
 */
object StateJson {

    private fun copy(o: JSONObject): JSONObject = JSONObject(o.toString())

    /** fill in the fields a very old install does not have */
    private fun normal(o: JSONObject): JSONObject {
        val c = copy(o)
        if (c.optJSONObject("xpEvents") == null) c.put("xpEvents", JSONObject())
        val events = c.getJSONObject("xpEvents")
        if (c.optInt("xpBase", 0) == 0 && events.length() == 0 && c.optInt("xp", 0) > 0) {
            // an old install carried one running number; keep it as a base so it is counted once
            c.put("xpBase", c.optInt("xp", 0))
        }
        listOf("days", "lessons", "cards", "badgeDates", "saved", "studySec").forEach {
            if (c.optJSONObject(it) == null) c.put(it, JSONObject())
        }
        if (c.optJSONArray("badges") == null) c.put("badges", JSONArray())
        return c
    }

    fun merge(localRaw: JSONObject, remoteRaw: JSONObject): JSONObject {
        val l = normal(localRaw)
        val r = normal(remoteRaw)
        val out = copy(l)

        // points: a log of earned events, so two phones add up instead of overwriting
        val events = copy(l.getJSONObject("xpEvents"))
        val re = r.getJSONObject("xpEvents")
        re.keys().forEach { k -> if (!events.has(k)) events.put(k, re.optInt(k, 0)) }
        out.put("xpEvents", events)
        out.put("xpBase", maxOf(l.optInt("xpBase", 0), r.optInt("xpBase", 0)))
        var total = out.optInt("xpBase", 0)
        events.keys().forEach { total += events.optInt(it, 0) }
        out.put("xp", total)

        out.put("streak", maxOf(l.optInt("streak", 0), r.optInt("streak", 0)))
        out.put("best", maxOf(l.optInt("best", 0), r.optInt("best", 0)))
        if (r.optString("lastDay", "") > l.optString("lastDay", "")) out.put("lastDay", r.optString("lastDay", ""))

        // per day xp: keep the bigger day
        val days = copy(l.getJSONObject("days"))
        val rd = r.getJSONObject("days")
        rd.keys().forEach { k -> days.put(k, maxOf(days.optInt(k, 0), rd.optInt(k, 0))) }
        out.put("days", days)

        // minutes studied: keep the bigger day so two phones add up rather than overwrite
        val study = copy(l.getJSONObject("studySec"))
        val rstudy = r.getJSONObject("studySec")
        rstudy.keys().forEach { k -> study.put(k, maxOf(study.optInt(k, 0), rstudy.optInt(k, 0))) }
        out.put("studySec", study)

        // lessons: done stays done, the best score wins, attempts is the bigger count
        val lessons = copy(l.getJSONObject("lessons"))
        val rl = r.getJSONObject("lessons")
        rl.keys().forEach { k ->
            val cur = lessons.optJSONObject(k)
            val o = rl.getJSONObject(k)
            if (cur == null) {
                lessons.put(k, copy(o))
            } else {
                lessons.put(
                    k,
                    JSONObject()
                        .put("done", cur.optBoolean("done") || o.optBoolean("done"))
                        .put("best", maxOf(cur.optInt("best", 0), o.optInt("best", 0)))
                        .put("attempts", maxOf(cur.optInt("attempts", 0), o.optInt("attempts", 0)))
                )
            }
        }
        out.put("lessons", lessons)

        // words: the phone that studied the word more knows the true revision state
        val cards = copy(l.getJSONObject("cards"))
        val rc = r.getJSONObject("cards")
        rc.keys().forEach { k ->
            val cur = cards.optJSONObject(k)
            val o = rc.getJSONObject(k)
            if (cur == null) {
                cards.put(k, copy(o))
            } else {
                val pick = if (o.optInt("seen", 0) > cur.optInt("seen", 0) ||
                    (o.optInt("seen", 0) == cur.optInt("seen", 0) && o.optLong("due", 0) > cur.optLong("due", 0))
                ) o else cur
                val other = if (pick === o) cur else o
                val merged = copy(pick)
                if (merged.optString("en").isBlank()) merged.put("en", other.optString("en"))
                if (merged.optString("ar").isBlank()) merged.put("ar", other.optString("ar"))
                if (merged.optString("ex").isBlank()) merged.put("ex", other.optString("ex"))
                if (merged.optString("exAr").isBlank()) merged.put("exAr", other.optString("exAr"))
                cards.put(k, merged)
            }
        }
        out.put("cards", cards)

        // badges: whoever earned it first keeps that date
        val badgeSet = linkedSetOf<String>()
        l.optJSONArray("badges")?.let { a -> for (i in 0 until a.length()) badgeSet.add(a.getString(i)) }
        r.optJSONArray("badges")?.let { a -> for (i in 0 until a.length()) badgeSet.add(a.getString(i)) }
        out.put("badges", JSONArray(badgeSet.toList()))

        val bd = copy(l.getJSONObject("badgeDates"))
        val rbd = r.getJSONObject("badgeDates")
        rbd.keys().forEach { k ->
            val cur = if (bd.has(k)) bd.optLong(k, 0L) else 0L
            val o = rbd.optLong(k, 0L)
            bd.put(k, if (cur == 0L) o else if (o == 0L) cur else minOf(cur, o))
        }
        out.put("badgeDates", bd)

        // saved words: keep the earliest time it was saved
        val saved = copy(l.getJSONObject("saved"))
        val rs = r.getJSONObject("saved")
        rs.keys().forEach { k ->
            val cur = saved.optJSONObject(k)
            val o = rs.getJSONObject(k)
            if (cur == null) {
                saved.put(k, copy(o))
            } else {
                val ca = cur.optLong("added", 0L)
                val oa = o.optLong("added", 0L)
                if (oa > 0L && (ca == 0L || oa < ca)) saved.put(k, copy(o))
            }
        }
        out.put("saved", saved)

        // the chosen field: the phone that picked one most recently wins; a blank one never overwrites
        val lTrack = l.optString("track", "")
        val rTrack = r.optString("track", "")
        val lAt = l.optLong("trackAt", 0L)
        val rAt = r.optLong("trackAt", 0L)
        when {
            rTrack.isBlank() -> { out.put("track", lTrack); out.put("trackAt", lAt) }
            lTrack.isBlank() -> { out.put("track", rTrack); out.put("trackAt", rAt) }
            rAt > lAt -> { out.put("track", rTrack); out.put("trackAt", rAt) }
            else -> { out.put("track", lTrack); out.put("trackAt", lAt) }
        }

        // a name the learner typed beats the default one
        val lName = l.optString("name", "")
        val rName = r.optString("name", "")
        if ((lName.isBlank() || lName == "محمد") && rName.isNotBlank() && rName != "محمد") out.put("name", rName)
        if (out.optString("name").isBlank()) out.put("name", "محمد")
        return out
    }
}
