package com.ghazal.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/** One line of a spoken scene: what the partner says, and the words a good answer contains. */
data class TalkTurn(
    val say: String,
    val sayAr: String,
    val expect: List<String>,
    val model: String,
    val modelAr: String,
    val hint: String
)

data class TalkScene(val id: String, val ar: String, val en: String, val desc: String, val turns: List<TalkTurn>)

fun loadTalk(ctx: Context): List<TalkScene> = try {
    val raw = ctx.assets.open("talk.json").bufferedReader().use { it.readText() }
    val arr = JSONObject(raw).optJSONArray("scenes") ?: JSONArray()
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        val ta = o.optJSONArray("turns") ?: JSONArray()
        val turns = (0 until ta.length()).mapNotNull { j ->
            val t = ta.optJSONObject(j) ?: return@mapNotNull null
            val ex = t.optJSONArray("expect")
            val expect = ArrayList<String>()
            if (ex != null) for (k in 0 until ex.length()) expect.add(ex.optString(k))
            TalkTurn(
                t.optString("say"), t.optString("sayAr"), expect,
                t.optString("model"), t.optString("modelAr"), t.optString("hint")
            )
        }
        TalkScene(o.optString("id"), o.optString("ar"), o.optString("en"), o.optString("desc"), turns)
    }
} catch (e: Exception) {
    emptyList()
}

private fun norm(s: String): String =
    s.lowercase().replace(Regex("[^a-z0-9' ]"), " ").replace(Regex("\\s+"), " ").trim()

/** what the learner said, against the words this turn expects */
fun answerScore(said: String, turn: TalkTurn): Int {
    val s = norm(said)
    if (s.isBlank()) return 0
    if (turn.expect.any { norm(it).isNotBlank() && s.contains(norm(it)) }) return 2
    val modelWords = norm(turn.model).split(" ").filter { it.length > 2 }
    if (modelWords.isEmpty()) return 0
    val hit = modelWords.count { s.contains(it) }
    return if (hit * 100 / modelWords.size >= 50) 1 else 0
}

@Composable
fun TalkPickScreen(scenes: List<TalkScene>, onPick: (TalkScene) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Txt("اتكلم", size = 24.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Txt(
            "موقف حقيقي، والتطبيق بيكلمك، وانت بترد بصوتك. بيسمعك ويقولك لو إجابتك تمام " +
                "وإيه اللي كان أحسن تقوله.",
            size = 12.sp, color = Gz.Muted, lineHeight = 19.sp
        )
        Spacer(Modifier.height(16.dp))
        scenes.forEach { s ->
            Column(
                Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(18.dp))
                    .background(Gz.Card).border(1.dp, Gz.Line, RoundedCornerShape(18.dp))
                    .clickable { onPick(s) }.padding(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Gz.TealLight),
                        contentAlignment = Alignment.Center
                    ) { VIcon(Icons.Filled.Mic, Gz.TealDark, 20.dp) }
                    Spacer(Modifier.width(12.dp))
                    Txt(s.ar, size = 15.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
                    VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Teal, 18.dp)
                }
                Spacer(Modifier.height(7.dp))
                Txt(
                    s.desc, size = 11.sp, color = Gz.Muted, lineHeight = 17.sp,
                    maxLines = 1, align = TextAlign.Right, mod = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(3.dp))
                EnTxt(
                    "${s.turns.size} questions", size = 10.sp, color = Gz.Muted,
                    align = TextAlign.Right, mod = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PBtn("رجوع", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, mod = Modifier.fillMaxWidth()) { onBack() }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun TalkScreen(
    scene: TalkScene,
    store: Store,
    speak: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val mic = remember { Mic(ctx) }
    var idx by remember { mutableStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf("") }
    var scored by remember { mutableStateOf(-1) }
    var showModel by remember { mutableStateOf(false) }
    var good by remember { mutableStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }

    val turn = scene.turns.getOrNull(idx)

    DisposableEffect(Unit) { onDispose { mic.stop() } }
    LaunchedEffect(idx) {
        heard = ""; scored = -1; showModel = false; problem = ""
        turn?.let { speak(it.say) }
    }

    fun listen() {
        problem = ""
        heard = ""
        scored = -1
        showModel = false
        mic.onText = { text ->
            listening = false
            heard = text
            scored = if (turn != null) answerScore(text, turn) else 0
            if (scored == 2) good += 1
            showModel = true
        }
        mic.onFail = { code ->
            listening = false
            problem = when (code) {
                Mic.ERR_PERMISSION -> "التطبيق مش مسموح له يستخدم المايك. فعّله من إعدادات الأندرويد."
                Mic.ERR_NO_ENGINE -> "الموبايل مش لاقي خدمة تحويل الكلام لنص. نزّل حزمة اللغة الإنجليزية من إعدادات أندرويد."
                Mic.ERR_NO_MATCH, Mic.ERR_TIMEOUT -> "ماسمعتش كلام واضح. جرّب تاني وقول الجملة أهدى."
                else -> "مش عارف أسمع دلوقتي. جرّب تاني."
            }
        }
        listening = true
        mic.start()
    }

    if (finished) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(30.dp))
            Box(
                Modifier.size(74.dp).clip(CircleShape).background(Gz.TealLight),
                contentAlignment = Alignment.Center
            ) { VIcon(Icons.Filled.Check, Gz.TealDark, 36.dp) }
            Spacer(Modifier.height(14.dp))
            Txt("خلصت: ${scene.ar}", size = 20.sp, weight = FontWeight.Bold, align = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Txt("${good} من ${scene.turns.size} إجابات تمام", size = 14.sp, color = Gz.Muted, align = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            PBtn("جرّب الموقف تاني", mod = Modifier.fillMaxWidth()) {
                idx = 0; good = 0; finished = false
            }
            Spacer(Modifier.height(8.dp))
            PBtn("رجوع", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, mod = Modifier.fillMaxWidth()) { onBack() }
        }
        return
    }

    if (turn == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Txt("الموقف ده فاضي", color = Gz.Muted) }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt(scene.ar, size = 20.sp, weight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                EnTxt("${idx + 1} / ${scene.turns.size}", size = 11.sp, color = Gz.Muted)
            }
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight)
                    .clickable { onBack() }.padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Txt("خروج", size = 11.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
        }
        Spacer(Modifier.height(14.dp))

        // the partner
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Gz.Card)
                .border(1.dp, Gz.Line, RoundedCornerShape(18.dp)).padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt("الطرف التاني", size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.clickable { speak(turn.say) }) { VIcon(Icons.Filled.PlayArrow, Gz.Teal, 16.dp) }
            }
            Spacer(Modifier.height(6.dp))
            EnTxt(turn.say, size = 15.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Txt(turn.sayAr, size = 12.sp, color = Gz.Muted, lineHeight = 18.sp, align = TextAlign.Right,
                mod = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(84.dp).clip(CircleShape)
                    .background(if (listening) Gz.TealDark else Gz.Teal)
                    .clickable { if (!listening) listen() },
                contentAlignment = Alignment.Center
            ) { VIcon(Icons.Filled.Mic, Color.White, 34.dp) }
        }
        Spacer(Modifier.height(8.dp))
        Txt(
            when {
                listening -> "بسمعك… اتكلم عادي"
                scored == 2 -> "إجابة تمام"
                scored == 1 -> "قريبة، ينفع أحسن"
                scored == 0 && heard.isNotBlank() -> "مش اللي متوقع، شوف الإجابة"
                else -> "دوس على المايك ورد بصوتك"
            },
            size = 12.sp, weight = FontWeight.Bold,
            color = if (scored == 2) Gz.TealDark else Gz.Muted,
            align = TextAlign.Center, mod = Modifier.fillMaxWidth()
        )

        if (problem.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Gz.Sand2).padding(12.dp)
            ) { Txt(problem, size = 11.sp, color = Gz.Ink2, lineHeight = 17.sp) }
        }

        if (heard.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gz.Card)
                    .border(1.dp, Gz.Line, RoundedCornerShape(16.dp)).padding(12.dp)
            ) {
                Txt("اللي سمعته", size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted)
                Spacer(Modifier.height(4.dp))
                EnTxt(heard, size = 13.sp)
            }
        }

        if (showModel) {
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gz.TealLight).padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt("إجابة أحسن", size = 10.sp, weight = FontWeight.Bold, color = Gz.TealDark)
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.clickable { speak(turn.model) }) { VIcon(Icons.Filled.PlayArrow, Gz.TealDark, 16.dp) }
                }
                Spacer(Modifier.height(4.dp))
                EnTxt(turn.model, size = 14.sp, weight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                Txt(turn.modelAr, size = 11.sp, color = Gz.Ink2, lineHeight = 17.sp, align = TextAlign.Right,
                    mod = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Txt(turn.hint, size = 10.sp, color = Gz.Muted, lineHeight = 16.sp, align = TextAlign.Right,
                    mod = Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(14.dp))
        Row {
            PBtn(
                "اسمع تاني", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, size = 12.sp, padV = 10.dp,
                mod = Modifier.weight(1f)
            ) { speak(turn.say) }
            Spacer(Modifier.width(8.dp))
            PBtn(
                if (showModel) "التالي" else "وريني الإجابة",
                size = 12.sp, padV = 10.dp, mod = Modifier.weight(1f)
            ) {
                if (!showModel) {
                    showModel = true
                    speak(turn.model)
                } else {
                    if (idx + 1 >= scene.turns.size) {
                        if (good > 0) store.addXp(10)
                        finished = true
                    } else idx += 1
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
