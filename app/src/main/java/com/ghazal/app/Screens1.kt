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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Where the learner continues. The placement result moves the starting unit, so a learner who
 * scored into unit 5 must not be sent back to unit 1.
 */
fun nextLesson(course: Course, store: Store): Lesson {
    val all = course.allLessons()
    val from = store.state.startUnit
    val later = all.filter { (course.unitOf(it.id)?.num ?: 1) >= from }
    return later.firstOrNull { !store.lessonDone(it.id) }
        ?: all.firstOrNull { !store.lessonDone(it.id) }
        ?: all.last()
}

@Composable
fun HeroCard(course: Course, store: Store, onOpenLesson: (String) -> Unit, onReview: () -> Unit) {
    val next = nextLesson(course, store)
    val unit = course.unitOf(next.id)
    val goalPct = (store.todayXp().toFloat() / store.state.goal.toFloat()).coerceIn(0f, 1f)
    val due = store.dueCards().size

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Gz.HeroTop, Gz.Teal, Gz.TealDark)))
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("أهلاً بيك", size = 15.sp, color = Color(0xD9FFFFFF))
                Spacer(Modifier.height(2.dp))
                Txt(fmt(next.title), size = 20.sp, weight = FontWeight.Bold, color = Color.White, lineHeight = 30.sp)
                Spacer(Modifier.height(4.dp))
                Txt(
                    "${if (unit != null) "الوحدة ${unit.num}" else ""} · ${typeLabel(next.type)} · ${next.minutes} دقايق",
                    size = 12.sp, color = Color(0xC0FFFFFF)
                )
            }
            Spacer(Modifier.width(10.dp))
            Ring(goalPct, 76.dp, 6.dp, Color.White, Color(0x38FFFFFF), "${(goalPct * 100).toInt()}%")
        }
        Spacer(Modifier.height(16.dp))
        Row {
            PBtn("ابدأ الدرس", bg = Color.White, fg = Gz.TealDark, size = 14.sp, mod = Modifier.weight(1f)) {
                onOpenLesson(next.id)
            }
            Spacer(Modifier.width(9.dp))
            PBtn(if (due > 0) "مراجعة · $due" else "مراجعة", bg = Color(0x24FFFFFF), fg = Color.White,
                borderColor = Color(0x38FFFFFF), size = 14.sp, mod = Modifier.weight(1f)) { onReview() }
        }
    }
}

@Composable
fun StatTiles(store: Store, course: Course) {
    val done = course.allLessons().count { store.lessonDone(it.id) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        StatTile("${store.learnedCount()}/${course.vocab().size}", "كلمة بدأت فيها", Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        StatTile("$done/${course.allLessons().size}", "درس مكتمل", Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        StatTile("${store.todayXp()} XP", "هدف النهارده ${store.state.goal}", Modifier.weight(1f))
    }
}

@Composable
fun StatTile(value: String, label: String, mod: Modifier = Modifier) {
    Column(
        mod.clip(RoundedCornerShape(14.dp)).background(Gz.Card).border(1.dp, Gz.Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 11.dp)
    ) {
        EnTxt(value, size = 17.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Txt(label, size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted, lineHeight = 15.sp)
    }
}

@Composable
fun HomeScreen(
    course: Course,
    store: Store,
    onOpenLesson: (String) -> Unit,
    onOpenUnit: (String) -> Unit,
    onLevels: () -> Unit,
    onReview: () -> Unit,
    onPron: () -> Unit,
    onTrack: () -> Unit,
    onTalk: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        BrandRow(store.state.streak, store.state.xp)
        HeroCard(course, store, onOpenLesson, onReview)
        StatTiles(store, course)

        val minutesDone = store.goalMinutesDone()
        val goalPct = (minutesDone.toFloat() / store.goalMinutes.toFloat()).coerceIn(0f, 1f)
        SectionHead("هدف النهارده") {
            Box(Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Txt("$minutesDone / ${store.goalMinutes} دقايق", size = 11.sp, weight = FontWeight.Bold, color = Gz.TealDark)
            }
        }
        GCard(pad = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt(
                        if (store.goalMet()) "هدف النهارده اكتمل — السلسلة زادت"
                        else "فاضل ${store.goalMinutes - minutesDone} دقيقة على هدف النهارده",
                        size = 14.sp, weight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Txt(
                        "سلسلة ${store.state.streak} يوم · ${store.dueCards().size} كلمة مستنية مراجعة",
                        size = 11.sp, color = Gz.Muted
                    )
                }
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { VIcon(Icons.Filled.Star, Gz.TealDark, 19.dp) }
            }
            Spacer(Modifier.height(12.dp))
            Bar(goalPct, height = 8.dp)
            Spacer(Modifier.height(12.dp))
            Row {
                PBtn("مراجعة الكلمات", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, size = 13.sp, padV = 11.dp,
                    mod = Modifier.weight(1f)) { onReview() }
            }
        }

        Spacer(Modifier.height(12.dp))
        GCard(pad = 16.dp, mod = Modifier.clickable { onPron() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { VIcon(Icons.Filled.Mic, Gz.TealDark, 20.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("تدريب النطق", size = 14.sp, weight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Txt("قول الجملة، ونقولك أنهي صوت غلط وليه", size = 11.sp, color = Gz.Muted)
                }
                VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Teal, 18.dp)
            }
        }

        Spacer(Modifier.height(12.dp))
        GCard(pad = 16.dp, mod = Modifier.clickable { onTalk() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { VIcon(Icons.Filled.Mic, Gz.TealDark, 20.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("اتكلم", size = 14.sp, weight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Txt("مواقف حقيقية، والتطبيق بيرد عليك بالصوت", size = 11.sp, color = Gz.Muted)
                }
                VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Teal, 18.dp)
            }
        }

        Spacer(Modifier.height(12.dp))
        GCard(pad = 16.dp, mod = Modifier.clickable { onTrack() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { VIcon(Icons.Filled.Star, Gz.TealDark, 20.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("مجال شغلك", size = 14.sp, weight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Txt("كلمات وجُمل التخصص اللي اخترته", size = 11.sp, color = Gz.Muted)
                }
                VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Teal, 18.dp)
            }
        }

        SectionHead("وحدات A1") {
            Row(Modifier.clickable { onLevels() }, verticalAlignment = Alignment.CenterVertically) {
                Txt("كل المستويات", size = 12.sp, weight = FontWeight.Bold, color = Gz.Teal)
                Spacer(Modifier.width(3.dp))
                VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Teal, 16.dp)
            }
        }
        course.a1.units.take(3).forEach { u ->
            UnitRow(u, store) { onOpenUnit(u.id) }
            Spacer(Modifier.height(9.dp))
        }

        Spacer(Modifier.height(26.dp))
        Txt(
            "منهج CEFR — A1 كامل، وA2 · B1 · B2 · C1 جايين.\nالتقدّم محفوظ على جهازك.",
            size = 11.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth(), lineHeight = 19.sp
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun UnitRow(u: CourseUnit, store: Store, onClick: () -> Unit) {
    val p = store.unitProgress(u)
    val done = u.lessons.count { store.lessonDone(it.id) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Gz.Card)
            .border(1.dp, Gz.Line, RoundedCornerShape(18.dp)).clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                .background(if (p >= 1f) Gz.GoldLight else Gz.TealLight),
            contentAlignment = Alignment.Center
        ) {
            if (p >= 1f) VIcon(Icons.Filled.Check, Color(0xFF8A6420), 20.dp)
            else Txt("${u.num}", size = 15.sp, weight = FontWeight.Bold, color = Gz.TealDark)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Txt(fmt(u.title), size = 15.sp, weight = FontWeight.Bold, lineHeight = 23.sp)
            Spacer(Modifier.height(2.dp))
            Txt("${u.lessons.size} دروس · ${fmt(u.titleEn)}", size = 11.sp, color = Gz.Muted, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.width(52.dp), horizontalAlignment = Alignment.End) {
            Bar(p, height = 5.dp)
            Spacer(Modifier.height(5.dp))
            Txt("$done/${u.lessons.size}", size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
    }
}

@Composable
fun LevelsScreen(course: Course, store: Store, onOpenUnit: (String) -> Unit) {
    val pct = store.courseProgress(course)
    val done = course.allLessons().count { store.lessonDone(it.id) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        BrandRow(store.state.streak, store.state.xp)
        SectionHead("المستويات") {
            Box(Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Txt("$done/${course.allLessons().size} درس", size = 11.sp, weight = FontWeight.Bold, color = Gz.TealDark)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Gz.HeroTop, Gz.TealDark))).padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x29FFFFFF)),
                    contentAlignment = Alignment.Center
                ) { Txt("A1", size = 16.sp, weight = FontWeight.Bold, color = Color.White) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("A1 — المبتدئ", size = 16.sp, weight = FontWeight.Bold, color = Color.White)
                    Txt(
                        "${course.a1.units.size} وحدات · ${course.allLessons().size} درس · مفتوح",
                        size = 11.sp, color = Color(0xCCFFFFFF)
                    )
                }
                Txt("${(pct * 100).toInt()}%", size = 21.sp, weight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Bar(pct, color = Color.White, track = Color(0x33FFFFFF), height = 7.dp)
        }
        Spacer(Modifier.height(10.dp))
        course.a1.units.forEach { u ->
            UnitRow(u, store) { onOpenUnit(u.id) }
            Spacer(Modifier.height(9.dp))
        }
        SectionHead("بعد A1")
        course.levels.drop(1).forEach { lv ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Gz.Card)
                    .border(1.dp, Gz.Line, RoundedCornerShape(18.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Gz.Sand2),
                    contentAlignment = Alignment.Center
                ) { Txt(lv.code, size = 13.sp, weight = FontWeight.Bold, color = Gz.Muted) }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Txt(lv.title, size = 14.sp, weight = FontWeight.Bold)
                    Txt(lv.desc, size = 11.sp, color = Gz.Muted, lineHeight = 17.sp)
                }
                Spacer(Modifier.width(8.dp))
                Chip("قريبًا", bg = Gz.Sand2, fg = Gz.Muted, border = Gz.Sand2)
            }
            Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(16.dp))
        Txt(
            "هنبني المستوى اللي بعده على نفس الهيكل: دروس + اختبار بعد كل درس + مراجعة متباعدة.",
            size = 11.sp, color = Gz.Muted, align = TextAlign.Center, mod = Modifier.fillMaxWidth(), lineHeight = 19.sp
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun UnitScreen(unit: CourseUnit, store: Store, onBack: () -> Unit, onOpenLesson: (String) -> Unit) {
    val done = unit.lessons.count { store.lessonDone(it.id) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton { onBack() }
            Spacer(Modifier.weight(1f))
            Txt("الوحدة ${unit.num} · A1", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
            Spacer(Modifier.weight(1f))
            Chip("$done/${unit.lessons.size}", bg = Gz.TealLight, fg = Gz.TealDark, border = Color(0xFFCFE5DF))
        }
        Spacer(Modifier.height(14.dp))
        Txt(fmt(unit.title), size = 22.sp, weight = FontWeight.Bold, lineHeight = 33.sp)
        Txt(fmt(unit.titleEn), size = 13.sp, weight = FontWeight.Bold, color = Gz.Muted)
        Spacer(Modifier.height(12.dp))
        GCard(pad = 14.dp, radius = 14.dp, bg = Gz.TealLight, borderColor = Color(0xFFCFE5DF)) {
            Txt(fmt(unit.desc), size = 13.sp, color = Gz.TealDark, lineHeight = 22.sp)
        }
        Spacer(Modifier.height(14.dp))
        unit.lessons.forEach { l ->
            LessonRow(l, store) { onOpenLesson(l.id) }
            Spacer(Modifier.height(9.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun LessonRow(l: Lesson, store: Store, onClick: () -> Unit) {
    val rec = store.state.lessons[l.id]
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Gz.Card)
            .border(1.dp, Gz.Line, RoundedCornerShape(16.dp)).clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(Gz.Sand2),
            contentAlignment = Alignment.Center
        ) { Txt(typeMark(l.type), size = 15.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Txt(fmt(l.title), size = 14.sp, weight = FontWeight.Bold, lineHeight = 22.sp)
            Spacer(Modifier.height(1.dp))
            Txt(
                "${typeLabel(l.type)} · ${l.minutes} دقايق · ${l.quiz.size} أسئلة" +
                    (if (rec != null && rec.best > 0) " · أفضل ${rec.best}%" else ""),
                size = 10.sp, color = Gz.Muted
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(26.dp).clip(CircleShape)
                .background(if (rec?.done == true) Gz.GreenLight else Gz.Sand2),
            contentAlignment = Alignment.Center
        ) {
            if (rec?.done == true) VIcon(Icons.Filled.Check, Gz.Green, 15.dp)
            else VIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, Gz.Muted, 17.dp)
        }
    }
}

fun typeMark(t: String): String = when (t) {
    "grammar" -> "ق"
    "vocab" -> "ك"
    "reading" -> "ر"
    "listening" -> "س"
    else -> "•"
}

@Composable
fun LessonScreen(
    lesson: Lesson,
    unit: CourseUnit,
    store: Store,
    startStep: Int = 0,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit,
    speak: (String) -> Unit
) {
    var step by remember(lesson.id) {
        mutableStateOf(startStep.coerceIn(0, (lesson.blocks.size - 1).coerceAtLeast(0)))
    }
    val n = lesson.blocks.size
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton { onBack() }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f)) { Bar((step + 1).toFloat() / n.toFloat(), height = 6.dp) }
            Spacer(Modifier.width(10.dp))
            EnTxt("${step + 1} / $n", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            Txt("${fmt(unit.title)} · ${typeLabel(lesson.type)}", size = 11.sp, weight = FontWeight.Bold, color = Gz.Teal)
            Spacer(Modifier.height(4.dp))
            Txt(fmt(lesson.title), size = 22.sp, weight = FontWeight.Bold, lineHeight = 33.sp)
            Txt(fmt(lesson.titleEn), size = 13.sp, weight = FontWeight.Bold, color = Gz.Muted)
            if (step == 0 && lesson.goal.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                GCard(pad = 14.dp, radius = 14.dp, bg = Gz.TealLight, borderColor = Color(0xFFCFE5DF)) {
                    Txt(fmt(lesson.goal), size = 13.sp, color = Gz.TealDark, lineHeight = 22.sp)
                }
            }
            BlockView(lesson.blocks[step], speak, store)
            Spacer(Modifier.height(20.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            if (step > 0) {
                PBtn("رجوع", bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, padV = 14.dp,
                    mod = Modifier.width(90.dp)) { step -= 1 }
                Spacer(Modifier.width(9.dp))
            }
            PBtn(
                if (step == n - 1) "ابدأ الاختبار (${lesson.quiz.size} أسئلة)" else "التالي",
                size = 14.sp, padV = 14.dp, mod = Modifier.weight(1f)
            ) {
                if (step == n - 1) onStartQuiz() else step += 1
            }
        }
    }
}
