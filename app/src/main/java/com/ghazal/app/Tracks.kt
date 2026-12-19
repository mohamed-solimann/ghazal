package com.ghazal.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/** One professional field: its own words and workplace sentences. Telecom is one of them, not the only one. */
data class TrackWord(val en: String, val ar: String, val ex: String, val exAr: String)
data class TrackPhrase(val en: String, val ar: String)
data class Track(
    val id: String,
    val ar: String,
    val en: String,
    val desc: String,
    val words: List<TrackWord>,
    val phrases: List<TrackPhrase>
)

fun loadTracks(ctx: Context): List<Track> {
    return try {
        val raw = ctx.assets.open("tracks.json").bufferedReader().use { it.readText() }
        val arr = JSONObject(raw).optJSONArray("tracks") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val ws = o.optJSONArray("words")
            val ps = o.optJSONArray("phrases")
            val words = ArrayList<TrackWord>()
            if (ws != null) for (j in 0 until ws.length()) {
                val w = ws.optJSONObject(j) ?: continue
                words.add(TrackWord(w.optString("en"), w.optString("ar"), w.optString("ex"), w.optString("exAr")))
            }
            val phrases = ArrayList<TrackPhrase>()
            if (ps != null) for (j in 0 until ps.length()) {
                val p = ps.optJSONObject(j) ?: continue
                phrases.add(TrackPhrase(p.optString("en"), p.optString("ar")))
            }
            Track(o.optString("id"), o.optString("ar"), o.optString("en"), o.optString("desc"), words, phrases)
        }
    } catch (e: Exception) {
        emptyList()
    }
}

fun trackById(tracks: List<Track>, id: String): Track? = tracks.firstOrNull { it.id == id }

/** The learner's field words become study cards, so they come back in the daily review. */
fun trackCards(t: Track): List<Word> = t.words.map { Word(it.en, it.ar, "track", 0, it.ex, it.exAr) }

@Composable
fun TrackPickScreen(
    tracks: List<Track>,
    current: String,
    onPick: (Track) -> Unit,
    onSkip: () -> Unit
) {
    var picked by remember { mutableStateOf(current) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Txt("مجالك إيه؟", size = 24.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Txt(
            "اختار المجال اللي شغلك فيه، والكورس هيعلّمك كلمات وجُمل المجال ده مع الإنجليزي العام. " +
                "تقدر تغيّره في أي وقت.",
            size = 12.sp, color = Gz.Muted, lineHeight = 19.sp
        )
        Spacer(Modifier.height(16.dp))

        tracks.forEach { t ->
            val on = picked == t.id
            Column(
                Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (on) Gz.TealLight else Gz.Card)
                    .border(1.dp, if (on) Gz.Teal else Gz.Line, RoundedCornerShape(18.dp))
                    .clickable { picked = t.id }
                    .padding(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                            .background(if (on) Gz.Teal else Gz.Sand2),
                        contentAlignment = Alignment.Center
                    ) {
                        EnTxt(
                            t.en.split(" ").mapNotNull { w -> w.firstOrNull { it.isLetter() } }
                                .take(2).joinToString("").uppercase(),
                            size = 12.sp, weight = FontWeight.Bold,
                            color = if (on) androidx.compose.ui.graphics.Color.White else Gz.TealDark
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Txt(t.ar, size = 15.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
                    if (on) VIcon(Icons.Filled.Check, Gz.TealDark, 20.dp)
                    else VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Muted, 18.dp)
                }
                Spacer(Modifier.height(7.dp))
                Txt(
                    t.desc, size = 11.sp, color = Gz.Muted, lineHeight = 17.sp,
                    maxLines = 1, align = TextAlign.Right, mod = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(3.dp))
                EnTxt(
                    "${t.words.size} words · ${t.phrases.size} sentences", size = 10.sp, color = Gz.Muted,
                    align = TextAlign.Right, mod = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        PBtn(
            "ابدأ بمجالي",
            mod = Modifier.fillMaxWidth(),
            bg = if (picked.isBlank()) Gz.Sand2 else Gz.Teal,
            fg = if (picked.isBlank()) Gz.Muted else androidx.compose.ui.graphics.Color.White
        ) {
            trackById(tracks, picked)?.let { onPick(it) }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().clickable { onSkip() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Txt("أكمّل من غير مجال دلوقتي", size = 12.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun TrackScreen(
    track: Track,
    store: Store,
    speak: (String) -> Unit,
    onBack: () -> Unit,
    onChange: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("مجالك", size = 11.sp, color = Gz.Muted)
                Txt(track.ar, size = 22.sp, weight = FontWeight.Bold)
            }
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight)
                    .clickable { onChange() }.padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Txt("تغيير", size = 11.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
        }
        Spacer(Modifier.height(4.dp))
        EnTxt(track.en, size = 12.sp, color = Gz.Muted)
        Spacer(Modifier.height(14.dp))

        GCard(pad = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { VIcon(Icons.Filled.Star, Gz.TealDark, 18.dp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Txt("كلماتك بقت في المراجعة", size = 13.sp, weight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Txt(
                        "${track.words.size} كلمة من ${track.ar} دخلت بطاقات المراجعة اليومية.",
                        size = 11.sp, color = Gz.Muted, lineHeight = 17.sp
                    )
                }
            }
        }

        SectionHead("جُمل الشغل") {
            Row(Modifier.clickable { speak(track.phrases.joinToString(". ") { it.en }) }, verticalAlignment = Alignment.CenterVertically) {
                VIcon(Icons.Filled.PlayArrow, Gz.Teal, 16.dp)
                Spacer(Modifier.width(3.dp))
                Txt("اسمع الكل", size = 11.sp, weight = FontWeight.Bold, color = Gz.Teal)
            }
        }
        track.phrases.forEach { p ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp))
                    .background(Gz.Card).border(1.dp, Gz.Line, RoundedCornerShape(16.dp))
                    .clickable { speak(p.en) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    EnTxt(
                        p.en, size = 13.sp, weight = FontWeight.Bold,
                        align = TextAlign.Start, mod = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(3.dp))
                    Txt(
                        p.ar, size = 12.sp, color = Gz.Muted,
                        align = TextAlign.Start, mod = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.width(8.dp))
                VIcon(Icons.Filled.PlayArrow, Gz.Teal, 18.dp)
            }
        }

        SectionHead("كلمات المجال")
        track.words.forEach { w ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp))
                    .background(Gz.Card).border(1.dp, Gz.Line, RoundedCornerShape(16.dp))
                    .clickable { speak(w.en) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        EnTxt(w.en, size = 14.sp, weight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Txt(w.ar, size = 12.sp, color = Gz.TealDark, weight = FontWeight.Bold)
                    }
                    if (w.ex.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        EnTxt(
                            w.ex, size = 11.sp, color = Gz.Muted,
                            align = TextAlign.Start, mod = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(2.dp))
                        Txt(
                            w.exAr, size = 11.sp, color = Gz.Muted, lineHeight = 16.sp,
                            align = TextAlign.Start, mod = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                VIcon(Icons.Filled.PlayArrow, Gz.Teal, 18.dp)
            }
        }

        Spacer(Modifier.height(10.dp))
        PBtn("رجوع", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, mod = Modifier.fillMaxWidth()) { onBack() }
        Spacer(Modifier.height(24.dp))
    }
}
