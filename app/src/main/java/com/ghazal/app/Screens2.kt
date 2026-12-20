package com.ghazal.app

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/* ================= QUIZ ================= */

@Composable
fun QuizScreen(
    lesson: Lesson,
    store: Store,
    onBackToLesson: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onHome: () -> Unit,
    onQuizDone: () -> Unit
) {
    var idx by remember(lesson.id) { mutableStateOf(0) }
    var picks by remember(lesson.id) { mutableStateOf(IntArray(lesson.quiz.size) { -1 }) }
    var finished by remember(lesson.id) { mutableStateOf(false) }
    val total = lesson.quiz.size

    if (finished) {
        val right = picks.indices.count { picks[it] == lesson.quiz[it].a }
        val score = if (total == 0) 0 else Math.round(right * 100f / total)
        val msg = when {
            score == 100 -> "ممتاز، علامة كاملة!"
            score >= 80 -> "شغل نضيف جدًا"
            score >= 60 -> "عدّيت — بس راجع اللي غلط"
            else -> "محتاج تراجع الدرس تاني"
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(26.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(contentAlignment = Alignment.Center) {
                    Ring(score / 100f, 150.dp, 11.dp, if (score >= 60) Gz.Teal else Gz.Red, Gz.Sand2)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Txt("$score%", size = 32.sp, weight = FontWeight.Bold)
                        Txt("$right من $total", size = 12.sp, weight = FontWeight.Bold, color = Gz.Muted)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Txt(msg, size = 20.sp, weight = FontWeight.Bold, align = TextAlign.Center, mod = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Txt(
                fmt(lesson.title) + " · " + (if (score >= 60) "الدرس اتحفظ في تقدّمك" else "النتيجة أقل من 60%، خدها من الأول"),
                size = 12.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Txt("+${right * 10 + 25} XP", size = 13.sp, weight = FontWeight.Bold, color = Gz.TealDark)
                }
            }
            Spacer(Modifier.height(16.dp))
            GCard(pad = 0.dp, radius = 18.dp) {
                lesson.quiz.forEachIndexed { i, q ->
                    val ok = picks[i] == q.a
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Txt("${i + 1}", size = 11.sp, weight = FontWeight.Bold,
                            color = if (ok) Gz.Green else Gz.Red)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(fmt(q.q), size = 13.sp, lineHeight = 21.sp)
                            if (!ok) {
                                Spacer(Modifier.height(2.dp))
                                Txt("الإجابة الصح: ${plain(q.opts[q.a])}", size = 11.sp, color = Gz.Muted)
                            }
                        }
                    }
                    if (i < total - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(Gz.Line))
                }
            }
            Spacer(Modifier.height(18.dp))
            PBtn("راجع الدرس", mod = Modifier.fillMaxWidth()) { onBackToLesson() }
            Spacer(Modifier.height(9.dp))
            PBtn("الرئيسية", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, mod = Modifier.fillMaxWidth()) { onHome() }
            Spacer(Modifier.height(24.dp))
        }
        return
    }

    val q = lesson.quiz[idx]
    val picked = picks[idx]

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton { onBackToLesson() }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) { Bar(idx.toFloat() / total.toFloat(), height = 6.dp) }
            Spacer(Modifier.width(10.dp))
            EnTxt("${idx + 1} / $total", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(12.dp))
            Txt("اختبار · ${fmt(lesson.title)}", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
            Spacer(Modifier.height(10.dp))
            GCard(pad = 18.dp, radius = 20.dp) {
                Txt(fmt(q.q), size = 17.sp, weight = FontWeight.Bold, lineHeight = 28.sp)
                Spacer(Modifier.height(14.dp))
                q.opts.forEachIndexed { i, opt ->
                    val answered = picked >= 0
                    val bg = when {
                        !answered -> Gz.Sand
                        i == q.a -> Gz.GreenLight
                        i == picked -> Gz.RedLight
                        else -> Gz.Sand
                    }
                    val bc = when {
                        !answered -> Color.Transparent
                        i == q.a -> Color(0xFF9FD3B4)
                        i == picked -> Color(0xFFEBB3AE)
                        else -> Color.Transparent
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(bg)
                            .border(1.5.dp, bc, RoundedCornerShape(14.dp))
                            .clickable(enabled = !answered) {
                                if (picks[idx] < 0) {
                                    val np = picks.copyOf()
                                    np[idx] = i
                                    picks = np
                                    if (i == q.a) store.addXp(10)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(24.dp).clip(RoundedCornerShape(7.dp))
                                .background(
                                    when {
                                        !answered -> Gz.Card
                                        i == q.a -> Gz.Green
                                        i == picked -> Gz.Red
                                        else -> Gz.Card
                                    }
                                )
                                .border(1.dp, if (answered) Color.Transparent else Gz.Line, RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt(
                                listOf("A", "B", "C", "D", "E", "F").getOrElse(i) { "•" },
                                size = 11.sp, weight = FontWeight.Bold,
                                color = when {
                                    !answered -> Gz.Muted
                                    i == q.a || i == picked -> Color.White
                                    else -> Gz.Muted
                                }
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        EnTxt(plain(opt), size = 15.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
                    }
                }
                if (picked >= 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (picked == q.a) Gz.GreenLight else Gz.RedLight).padding(13.dp)
                    ) {
                        Txt(
                            (if (picked == q.a) "صح — " else "مش صح — ") + fmt(q.why),
                            size = 12.sp, lineHeight = 21.sp,
                            color = if (picked == q.a) Color(0xFF175E3C) else Color(0xFF8E2C24)
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        if (picked >= 0) {
            PBtn(
                if (idx == total - 1) "شوف النتيجة" else "السؤال اللي بعده",
                padV = 14.dp, mod = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                if (idx < total - 1) {
                    idx += 1
                } else {
                    val right = picks.indices.count { picks[it] == lesson.quiz[it].a }
                    val score = if (total == 0) 0 else Math.round(right * 100f / total)
                    store.recordQuiz(lesson, score)
                    store.addXp(25)
                    finished = true
                    onQuizDone()
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
        }
    }
}

/* ================= REVIEW ================= */

private fun norm(s: String): String = s.lowercase().replace(Regex("[^a-z0-9' ]"), "").replace(Regex("\\s+"), " ").trim()

@Composable
fun ReviewScreen(course: Course, store: Store, speak: (String) -> Unit) {
    var queue by remember { mutableStateOf(store.dueCards().take(12) + store.newCards(8)) }
    var idx by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var lastOk by remember { mutableStateOf<Boolean?>(null) }
    var right by remember { mutableStateOf(0) }
    var seen by remember { mutableStateOf(0) }
    var gained by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(queue.isEmpty()) }

    fun advance() {
        idx += 1
        revealed = false
        lastOk = null
        input = ""
        if (idx >= queue.size) done = true
    }

    fun rate(kind: String) {
        val c = queue[idx]
        store.grade(c, kind)
        seen += 1
        gained += 5
        if (kind != "again") right += 1
        store.addXp(5)
        advance()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Gz.HeroTop, Gz.TealDark))),
                contentAlignment = Alignment.Center
            ) { Txt("ب", size = 17.sp, weight = FontWeight.Bold, color = Color.White) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt("المراجعة", size = 18.sp, weight = FontWeight.Bold)
                Txt("حفظ وتسميع", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
            }
            Chip("${store.state.xp} XP", bg = Gz.TealLight, fg = Gz.TealDark, border = Color(0xFFCFE5DF))
        }

        if (done) {
            Spacer(Modifier.height(24.dp))
            GCard(pad = 22.dp) {
                Txt("خلصت مراجعة النهاردة", size = 16.sp, weight = FontWeight.Bold, align = TextAlign.Center, mod = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Txt(
                    "$right صح من $seen · +$gained XP\nالكلمات اللي غلطت فيها رجعت للصندوق الأول وهتيجي تاني بكره.",
                    size = 12.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth(), lineHeight = 21.sp
                )
            }
            Spacer(Modifier.height(14.dp))
            PBtn("مراجعة كلمات جديدة", mod = Modifier.fillMaxWidth()) {
                queue = store.newCards(10)
                idx = 0; revealed = false; right = 0; seen = 0; gained = 0; done = queue.isEmpty(); input = ""; lastOk = null
            }
            Spacer(Modifier.height(24.dp))
            return@Column
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Bar(idx.toFloat() / queue.size.toFloat(), height = 6.dp) }
            Spacer(Modifier.width(10.dp))
            EnTxt("${idx + 1} / ${queue.size}", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Gz.Sand2).padding(4.dp)) {
            listOf("بطاقات" to false, "تسميع بالكتابة" to true).forEach { (label, isTyping) ->
                val on = typing == isTyping
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (on) Gz.Card else Color.Transparent)
                        .clickable {
                            typing = isTyping; revealed = false; lastOk = null; input = ""
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Txt(label, size = 12.sp, weight = FontWeight.Bold, color = if (on) Gz.Ink else Gz.Muted)
                }
            }
        }

        val card = queue[idx]
        Spacer(Modifier.height(14.dp))

        if (!typing) {
            Box(Modifier.fillMaxWidth().height(250.dp)) {
                Column(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                        .background(
                            if (revealed) Brush.linearGradient(listOf(Gz.HeroTop, Gz.TealDark))
                            else Brush.linearGradient(listOf(Gz.Card, Gz.Card))
                        )
                        .border(1.dp, if (revealed) Color.Transparent else Gz.Line, RoundedCornerShape(24.dp))
                        .clickable { revealed = !revealed }
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!revealed) {
                        EnTxt(plain(card.en), size = 30.sp, weight = FontWeight.Bold, align = TextAlign.Center)
                        if (card.pos.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Gz.Sand2).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Txt(card.pos, size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted)
                            }
                        }
                        if (card.ex.isNotEmpty()) {
                            Spacer(Modifier.height(14.dp))
                            EnTxt(
                                plain(card.ex), size = 13.sp, color = Gz.Ink2, align = TextAlign.Center,
                                lineHeight = 21.sp, mod = Modifier.fillMaxWidth()
                            )
                            if (card.exAr.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                Txt(
                                    fmt(card.exAr), size = 11.sp, color = Gz.Muted, align = TextAlign.Center,
                                    lineHeight = 19.sp, mod = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Txt("دوس على البطاقة تشوف المعنى", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
                    } else {
                        Txt(fmt(card.ar), size = 25.sp, weight = FontWeight.Bold, color = Color.White, align = TextAlign.Center, lineHeight = 38.sp)
                        Spacer(Modifier.height(8.dp))
                        Txt(fmt(card.en), size = 13.sp, color = Color(0xCCFFFFFF), align = TextAlign.Center)
                        if (card.ex.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
                            Spacer(Modifier.height(10.dp))
                            EnTxt(
                                plain(card.ex), size = 12.sp, color = Color(0xE6FFFFFF), align = TextAlign.Center,
                                lineHeight = 20.sp, mod = Modifier.fillMaxWidth()
                            )
                            if (card.exAr.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Txt(
                                    fmt(card.exAr), size = 10.sp, color = Color(0xB3FFFFFF), align = TextAlign.Center,
                                    lineHeight = 17.sp, mod = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                Box(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                    Speaker(30.dp) { speak(card.en) }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (revealed) {
                Row(Modifier.fillMaxWidth()) {
                    RateButton("صعبة", "كل يوم", Gz.RedLight, Gz.Red, Modifier.weight(1f)) { rate("again") }
                    Spacer(Modifier.width(9.dp))
                    RateButton("كويسة", "كل ${BOXES[(card.box + 1).coerceAtMost(5)]} يوم", Gz.GoldLight, Color(0xFF8A6420), Modifier.weight(1f)) { rate("good") }
                    Spacer(Modifier.width(9.dp))
                    RateButton("سهلة", "كل ${BOXES[(card.box + 2).coerceAtMost(5)]} يوم", Gz.GreenLight, Gz.Green, Modifier.weight(1f)) { rate("easy") }
                }
            } else {
                PBtn("اقلب البطاقة", mod = Modifier.fillMaxWidth()) { revealed = true }
            }
        } else {
            GCard(pad = 20.dp, radius = 20.dp) {
                Txt("اكتب الكلمة بالإنجليزي", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted,
                    align = TextAlign.Center, mod = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Txt(fmt(card.ar), size = 25.sp, weight = FontWeight.Bold, align = TextAlign.Center, mod = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (lastOk == null) Gz.Card else if (lastOk == true) Gz.GreenLight else Gz.RedLight)
                        .border(1.5.dp, if (lastOk == null) Gz.Line else if (lastOk == true) Color(0xFF9FD3B4) else Color(0xFFEBB3AE),
                            RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { if (lastOk == null) input = it },
                        enabled = lastOk == null,
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Cairo, fontSize = 17.sp, color = Gz.Ink, textAlign = TextAlign.Center),
                        cursorBrush = SolidColor(Gz.Teal),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (lastOk == null) {
                                val ok = norm(input) == norm(card.en)
                                lastOk = ok
                                store.grade(card, if (ok) "good" else "again")
                                seen += 1; gained += 5
                                if (ok) right += 1
                                store.addXp(5)
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (input.isEmpty() && lastOk == null) {
                        Txt("type in English", size = 15.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth())
                    }
                }
                if (lastOk != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (lastOk == true) Gz.GreenLight else Gz.RedLight).padding(12.dp)
                    ) {
                        Txt(
                            if (lastOk == true) "صح — ${card.en}" else "الإجابة: ${card.en} = ${card.ar}",
                            size = 12.sp, lineHeight = 20.sp,
                            color = if (lastOk == true) Color(0xFF175E3C) else Color(0xFF8E2C24)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (lastOk == null) {
                    PBtn("تحقّق", mod = Modifier.fillMaxWidth()) {
                        val ok = norm(input) == norm(card.en)
                        lastOk = ok
                        store.grade(card, if (ok) "good" else "again")
                        seen += 1; gained += 5
                        if (ok) right += 1
                        store.addXp(5)
                    }
                    Spacer(Modifier.height(8.dp))
                    PBtn("وريني الإجابة", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, mod = Modifier.fillMaxWidth()) {
                        lastOk = false
                        store.grade(card, "again")
                        seen += 1; gained += 5
                        store.addXp(5)
                    }
                } else {
                    PBtn("اللي بعدها", mod = Modifier.fillMaxWidth()) { advance() }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Txt(
            "الصندوق ${card.box + 1} من 6 · شوفتها ${card.seen} مرة",
            size = 12.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RateButton(label: String, sub: String, bg: Color, fg: Color, mod: Modifier, onClick: () -> Unit) {
    Column(
        mod.clip(RoundedCornerShape(14.dp)).background(bg).border(1.5.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() }.padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Txt(label, size = 13.sp, weight = FontWeight.Bold, color = fg)
        Spacer(Modifier.height(2.dp))
        Txt(sub, size = 10.sp, weight = FontWeight.Bold, color = fg.copy(alpha = 0.75f))
    }
}

/* ================= PROFILE ================= */

@Composable
fun ProfileScreen(
    course: Course,
    store: Store,
    sync: Syncer,
    onLevels: () -> Unit,
    onOpenCert: (String) -> Unit,
    onOpenWords: () -> Unit,
    onReset: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(store.state.name) }
    val pct = store.courseProgress(course)
    val done = course.allLessons().count { store.lessonDone(it.id) }
    val initial = store.state.name.trim().take(1).ifBlank { "م" }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Gz.HeroTop, Gz.TealDark))),
                contentAlignment = Alignment.Center
            ) { Txt(initial, size = 17.sp, weight = FontWeight.Bold, color = Color.White) }
            Spacer(Modifier.width(10.dp))
            Column {
                Txt("حسابي", size = 18.sp, weight = FontWeight.Bold)
                Txt("تقدّمك", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Gz.HeroTop, Gz.TealDark))).padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x29FFFFFF)),
                    contentAlignment = Alignment.Center
                ) { Txt(initial, size = 20.sp, weight = FontWeight.Bold, color = Color.White) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Txt(store.state.name.ifBlank { "محمد" }, size = 18.sp, weight = FontWeight.Bold, color = Color.White)
                    Txt("مستوى A1 · ${if (pct >= 1f) "خلّصت A1" else "شغّال"}", size = 11.sp, color = Color(0xCCFFFFFF))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row {
                MiniStat("${store.state.xp}", "نقطة XP", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                MiniStat("${store.state.streak}", "يوم متصل", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                MiniStat("${(pct * 100).toInt()}%", "من A1", Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row {
            StatTile("${store.learnedCount()}", "كلمة بدأت فيها", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatTile("${store.masteredCount()}", "كلمة متمكّن منها", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatTile("$done", "درس مكتمل", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        AccountCard(sync)
        SectionHead("آخر ٧ أيام") {
            Chip("أطول سلسلة ${store.state.best}", bg = Gz.Sand2, fg = Gz.Muted, border = Gz.Sand2)
        }
        GCard(pad = 12.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val names = listOf("أحد", "اثن", "ثلا", "أرب", "خمي", "جمع", "سبت")
                (6 downTo 0).forEach { back ->
                    val key = Clock.daysAgo(back)
                    val xp = store.state.days[key] ?: 0
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, -back)
                    val dayName = names[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Box(
                            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (xp > 0) Gz.Teal else Gz.Sand2),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt(
                                if (xp > 0) "${(xp / 10).coerceAtMost(99)}" else "·",
                                size = 10.sp, weight = FontWeight.Bold,
                                color = if (xp > 0) Color.White else Color(0xFF9AA69F)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Txt(dayName, size = 9.sp, weight = FontWeight.Bold, color = Gz.Muted)
                    }
                }
            }
        }
        SectionHead("الشهادات") {
            Chip("${store.state.badges.size} / ${BADGES.size}", bg = Gz.GoldLight, fg = Color(0xFF8A6420), border = Color(0xFFF0E0BF))
        }
        BADGES.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
                row.forEachIndexed { i, b ->
                    val on = store.state.badges.contains(b.id)
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Gz.Card)
                            .border(1.dp, Gz.Line, RoundedCornerShape(14.dp))
                            .clickable { if (on) onOpenCert(b.id) }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (on) Gz.GoldLight else Gz.Sand2),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt(b.mark, size = 11.sp, weight = FontWeight.Bold,
                                color = if (on) Color(0xFF8A6420) else Gz.Muted)
                        }
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Txt(b.title, size = 12.sp, weight = FontWeight.Bold, color = if (on) Gz.Ink else Gz.Muted)
                            Txt(b.desc, size = 9.sp, color = Gz.Muted, lineHeight = 14.sp)
                            if (on) {
                                Spacer(Modifier.height(3.dp))
                                Txt("شوف الشهادة", size = 9.sp, weight = FontWeight.Bold, color = Gz.Teal)
                            }
                        }
                    }
                    if (i == 0) Spacer(Modifier.width(9.dp))
                }
            }
        }
        SectionHead("إعدادات")
        ReminderCard(store)
        Spacer(Modifier.height(10.dp))
        GCard(pad = 14.dp) {
            Txt("الاسم على الشهادات", size = 13.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Gz.Sand)
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                if (nameDraft.isEmpty()) Txt("اكتب اسمك", size = 13.sp, color = Gz.Muted)
                BasicTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it; store.setName(it) },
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
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Gz.Card)
                .border(1.dp, Gz.Line, RoundedCornerShape(14.dp)).clickable { onOpenWords() }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt("كلماتي", size = 13.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
            Txt("${store.savedWords().size} كلمة محفوظة", size = 10.sp, color = Gz.Muted)
        }
        Spacer(Modifier.height(9.dp))
        GCard(pad = 14.dp) {
            Txt("هدف النهارده", size = 13.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row {
                listOf(30, 50, 100).forEach { g ->
                    val on = store.state.goal == g
                    Box(
                        Modifier.weight(1f).padding(end = 6.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (on) Gz.Teal else Gz.Sand)
                            .clickable { store.state.goal = g; store.save() }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Txt("$g", size = 12.sp, weight = FontWeight.Bold, color = if (on) Color.White else Gz.Ink)
                    }
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Gz.Card)
                .border(1.dp, Gz.Line, RoundedCornerShape(14.dp)).clickable { onLevels() }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt("المستويات", size = 13.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
            Txt("A1 كامل · A2 لـ C1 قريبًا", size = 10.sp, color = Gz.Muted)
        }
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(if (confirmReset) Gz.RedLight else Gz.Card)
                .border(1.dp, Gz.Line, RoundedCornerShape(14.dp))
                .clickable {
                    if (confirmReset) {
                        store.reset(); confirmReset = false; onReset()
                    } else confirmReset = true
                }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(
                if (confirmReset) "متأكد؟ دوس تاني" else "تصفير التقدّم",
                size = 13.sp, weight = FontWeight.Bold, color = Gz.Red, mod = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(22.dp))
        Txt(
            "غزال · الإصدار 1.0\nالمنهج مبني على CEFR (الإطار الأوروبي المرجعي للغات).",
            size = 10.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth(), lineHeight = 18.sp
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MiniStat(value: String, label: String, mod: Modifier) {
    Column(
        mod.clip(RoundedCornerShape(14.dp)).background(Color(0x1CFFFFFF)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Txt(value, size = 16.sp, weight = FontWeight.Bold, color = Color.White)
        Txt(label, size = 9.sp, color = Color(0xCCFFFFFF))
    }
}
