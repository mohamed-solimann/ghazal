package com.ghazal.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** ready-made words to save from, grouped by the topic each unit teaches */
fun catalogGroups(course: Course): List<Pair<String, List<Word>>> {
    val all = course.vocab()
    val out = mutableListOf<Pair<String, List<Word>>>()
    course.a1.units.forEach { u ->
        val ws = all.filter { it.unit == u.num }
        if (ws.isNotEmpty()) out.add(westernDigits(u.title) to ws)
    }
    val extra = all.filter { it.unit == 0 }
    if (extra.isNotEmpty()) out.add("كلمات أساسية" to extra)
    return out
}

@Composable
private fun GField(
    value: String,
    hint: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).background(Gz.Sand)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        if (value.isEmpty()) Txt(hint, size = 13.sp, color = Gz.Muted)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = Cairo, fontSize = 13.sp, color = Gz.Ink,
                fontWeight = FontWeight.Bold, textDirection = TextDirection.Rtl
            ),
            cursorBrush = SolidColor(Gz.Teal),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun WordsScreen(course: Course, store: Store, tts: TtsEngine, speak: (String) -> Unit) {
    var tab by remember { mutableStateOf("saved") }
    var topic by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var newEn by remember { mutableStateOf("") }
    var newAr by remember { mutableStateOf("") }

    val saved = store.savedWords()
    val byEn = remember(course) { course.vocab().associateBy { it.en.trim().lowercase() } }
    val meaning = store.state.speakMeaning
    val groups = remember(course) { catalogGroups(course) }

    LaunchedEffect(Unit) { tts.onQueueEnd = { playing = false } }
    DisposableEffect(Unit) { onDispose { tts.stop() } }

    val shown: List<Pair<String, String>> =
        if (tab == "saved") saved.map { it.en to it.ar }
        else groups.getOrNull(topic)?.second?.map { it.en to it.ar } ?: emptyList()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF12796A), Gz.TealDark))),
                contentAlignment = Alignment.Center
            ) { VIcon(Icons.Filled.Star, Color.White, 20.dp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt("كلماتي", size = 18.sp, weight = FontWeight.Bold)
                Txt("الكلمات اللي حفظتها", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
            }
            Chip("${saved.size} كلمة", bg = Gz.TealLight, fg = Gz.TealDark, border = Color(0xFFCFE5DF))
        }

        Spacer(Modifier.height(14.dp))
        GCard(pad = 14.dp) {
            Row(Modifier.fillMaxWidth()) {
                PBtn(
                    if (playing) "شغّال…" else "اسمع الكل (${shown.size})",
                    mod = Modifier.weight(1f), size = 13.sp, padV = 12.dp
                ) {
                    if (shown.isNotEmpty()) {
                        tts.playAll(shown, meaning)
                        playing = true
                    }
                }
                Spacer(Modifier.width(9.dp))
                PBtn(
                    "وقف", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line,
                    mod = Modifier.width(84.dp), size = 13.sp, padV = 12.dp
                ) {
                    tts.stop()
                    playing = false
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf(false to "الكلمة بس", true to "الكلمة والمعنى").forEach { (v, label) ->
                    val on = meaning == v
                    Box(
                        Modifier.weight(1f).padding(end = 6.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (on) Gz.Teal else Gz.Sand)
                            .clickable { store.setSpeakMeaning(v) }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Txt(label, size = 12.sp, weight = FontWeight.Bold, color = if (on) Color.White else Gz.Ink)
                    }
                }
            }
            if (meaning && !tts.arabicVoice) {
                Spacer(Modifier.height(8.dp))
                Txt(
                    "صوت العربي مش متاح على الموبايل ده، فهتسمع الكلمة الإنجليزية بس.",
                    size = 11.sp, color = Gz.Muted, lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Gz.Sand2).padding(4.dp)) {
            listOf("saved" to "المحفوظة", "cat" to "كتالوج جاهز").forEach { (key, label) ->
                val on = tab == key
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (on) Gz.Card else Color.Transparent)
                        .clickable { tab = key }.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Txt(label, size = 12.sp, weight = FontWeight.Bold, color = if (on) Gz.Ink else Gz.Muted)
                }
            }
        }

        if (tab == "saved") {
            Spacer(Modifier.height(12.dp))
            GCard(pad = 14.dp) {
                Txt("أضف كلمة بنفسك", size = 13.sp, weight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                GField(newEn, "الكلمة بالإنجليزي", { newEn = it }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(7.dp))
                GField(newAr, "المعنى بالعربي", { newAr = it }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(9.dp))
                PBtn("أضف لكلماتي", mod = Modifier.fillMaxWidth(), size = 13.sp, padV = 11.dp) {
                    if (newEn.isNotBlank()) {
                        store.toggleSaved(newEn, newAr, "")
                        newEn = ""
                        newAr = ""
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (saved.isEmpty()) {
                GCard(pad = 18.dp) {
                    Txt(
                        "لسه مفيش كلمات. دوس النجمة جنب أي كلمة في الدرس، أو اختار من الكتالوج الجاهز.",
                        size = 13.sp, color = Gz.Muted, lineHeight = 24.sp
                    )
                }
            } else {
                saved.forEach { w ->
                    Box(Modifier.padding(bottom = 8.dp)) {
                        WordRow(
                            byEn[w.en.trim().lowercase()] ?: Word(w.en, w.ar, w.pos),
                            true,
                            { speak(w.en) },
                            { store.toggleSaved(w.en, w.ar, w.pos) },
                            showEx = true
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                groups.forEachIndexed { i, g ->
                    val on = i == topic
                    Box(
                        Modifier.padding(end = 7.dp).clip(RoundedCornerShape(50))
                            .background(if (on) Gz.Teal else Gz.Card)
                            .border(1.dp, if (on) Gz.Teal else Gz.Line, RoundedCornerShape(50))
                            .clickable { topic = i }.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Txt(g.first, size = 11.sp, weight = FontWeight.Bold, color = if (on) Color.White else Gz.Ink)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val words = groups.getOrNull(topic)?.second ?: emptyList()
            words.forEach { w ->
                Box(Modifier.padding(bottom = 8.dp)) {
                    WordRow(
                        w,
                        store.isSaved(w.en),
                        { speak(w.en) },
                        { store.toggleSaved(w.en, w.ar, w.pos) }
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
