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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect

/** One placement question, remembering which unit it came from so the result means something. */
data class PlaceQ(val q: Question, val unit: Int)

/**
 * A five minute placement test: a couple of questions from each unit, easiest first.
 * Where the learner starts to miss is where the course should start.
 */
fun placementQuestions(course: Course, perUnit: Int = 2): List<PlaceQ> {
    val out = ArrayList<PlaceQ>()
    course.a1.units.sortedBy { it.num }.forEach { u ->
        val pool = u.lessons.flatMap { it.quiz }.filter { it.opts.size >= 2 }
        pool.take(perUnit).forEach { out.add(PlaceQ(it, u.num)) }
    }
    return out
}

@Composable
fun PlacementScreen(
    course: Course,
    store: Store,
    onDone: (Int) -> Unit
) {
    val questions = remember { placementQuestions(course) }
    var idx by remember { mutableStateOf(0) }
    var right by remember { mutableStateOf(0) }
    var lastRightUnit by remember { mutableStateOf(0) }
    var chosen by remember { mutableStateOf(-1) }
    var finished by remember { mutableStateOf(false) }
    var seconds by remember { mutableStateOf(300) }

    LaunchedEffect(finished) {
        while (!finished && seconds > 0) {
            delay(1000)
            seconds -= 1
        }
        if (seconds <= 0 && !finished) finished = true
    }

    if (finished) {
        val start = (lastRightUnit + 1).coerceAtMost(course.a1.units.size).coerceAtLeast(1)
        val total = questions.size.coerceAtLeast(1)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF12796A), Gz.TealDark))),
                contentAlignment = Alignment.Center
            ) { Txt("$right", size = 30.sp, weight = FontWeight.Bold, color = Color.White) }
            Spacer(Modifier.height(18.dp))
            Txt("خلّصت الاختبار", size = 20.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Txt("جاوبت $right من $total صح", size = 13.sp, color = Gz.Muted)
            Spacer(Modifier.height(22.dp))
            GCard(pad = 18.dp) {
                Txt("مستواك المناسب", size = 12.sp, weight = FontWeight.Bold, color = Gz.Muted)
                Spacer(Modifier.height(6.dp))
                Txt(
                    if (right == 0) "نبدأ من أول وحدة، وده مش عيب — الأساس هو اللي بيبني الباقي."
                    else "نبدأ من الوحدة $start",
                    size = 16.sp, weight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Txt(
                    "تقدر تبدأ من الأول لو حابب تراجع الأساسيات، ومفيش حاجة هتضيع.",
                    size = 11.sp, color = Gz.Muted, lineHeight = 19.sp
                )
            }
            Spacer(Modifier.height(18.dp))
            PBtn("ابدأ من الوحدة $start", Modifier.fillMaxWidth()) { onDone(start) }
            Spacer(Modifier.height(10.dp))
            PBtn("أبدأ من الأول", Modifier.fillMaxWidth(), bg = Gz.Card, fg = Gz.Ink2, borderColor = Gz.Line) {
                onDone(1)
            }
            Spacer(Modifier.height(30.dp))
        }
        return
    }

    val q = questions[idx]
    val total = questions.size
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("اختبار تحديد المستوى", size = 17.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(Gz.Sand2).padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Txt(
                    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
                    size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Txt("${idx + 1} من $total · خمس دقايق، من غير ما تحس إنك في امتحان", size = 11.sp, color = Gz.Muted)
        Spacer(Modifier.height(12.dp))
        Bar((idx.toFloat() / total), height = 6.dp)
        Spacer(Modifier.height(20.dp))
        GCard(pad = 18.dp) {
            EnTxt(q.q.q, size = 16.sp, weight = FontWeight.Bold, lineHeight = 26.sp)
            Spacer(Modifier.height(14.dp))
            q.q.opts.forEachIndexed { i, opt ->
                val isChosen = chosen == i
                val good = i == q.q.a
                val bg = when {
                    chosen < 0 -> Gz.Card
                    good -> Gz.GreenLight
                    isChosen -> Gz.RedLight
                    else -> Gz.Card
                }
                val border = when {
                    chosen < 0 -> Gz.Line
                    good -> Gz.Green
                    isChosen -> Gz.Red
                    else -> Gz.Line
                }
                Box(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp))
                        .background(bg).border(1.5.dp, border, RoundedCornerShape(14.dp))
                        .clickable {
                            if (chosen < 0) {
                                chosen = i
                                if (good) {
                                    right += 1
                                    lastRightUnit = maxOf(lastRightUnit, q.unit)
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    EnTxt(opt, size = 14.sp, weight = FontWeight.Bold, color = if (chosen < 0) Gz.Ink else Gz.Ink2)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (chosen >= 0) {
            PBtn(
                if (idx == total - 1) "شوف النتيجة" else "التالي",
                Modifier.fillMaxWidth()
            ) {
                if (idx == total - 1) {
                    finished = true
                } else {
                    idx += 1
                    chosen = -1
                }
            }
        } else {
            Txt(
                "اختار إجابة واحدة",
                size = 11.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

/**
 * One short screen before the test: what it is, how long it takes, and that it can be skipped.
 * Shown only to someone who has not taken the test yet.
 */
@Composable
fun PlaceIntroScreen(onStart: () -> Unit, onSkip: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(46.dp))
        Box(
            Modifier.size(86.dp).clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Gz.Teal, Gz.TealDark))),
            contentAlignment = Alignment.Center
        ) { VIcon(Icons.Filled.Star, Color.White, 40.dp) }

        Spacer(Modifier.height(20.dp))
        Txt("قبل ما نبدأ", size = 26.sp, weight = FontWeight.Bold, align = TextAlign.Center)

        Spacer(Modifier.height(10.dp))
        Txt(
            "في اختبار قصير الأول بيقيس مستواك.",
            size = 15.sp, weight = FontWeight.Bold, align = TextAlign.Center, lineHeight = 24.sp
        )
        Spacer(Modifier.height(6.dp))
        Txt(
            "خمس دقايق، وبتبدأ الكورس من المكان اللي يناسبك.",
            size = 13.sp, color = Gz.Muted, align = TextAlign.Center, lineHeight = 21.sp
        )

        Spacer(Modifier.height(28.dp))
        PBtn("ابدأ الاختبار", mod = Modifier.fillMaxWidth(), padV = 16.dp) { onStart() }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .clickable { onSkip() }.padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) { Txt("مش عايز، ابدأ من الأول", size = 13.sp, weight = FontWeight.Bold, color = Gz.Muted) }

        Spacer(Modifier.height(10.dp))
        Txt(
            "لو عدّيته، هتبدأ من أول درس وتقدر تعمله بعدين.",
            size = 11.sp, color = Gz.Muted, align = TextAlign.Center, lineHeight = 18.sp
        )
        Spacer(Modifier.height(30.dp))
    }
}
