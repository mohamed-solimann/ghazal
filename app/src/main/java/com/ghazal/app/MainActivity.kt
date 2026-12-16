package com.ghazal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

sealed class Route {
    object Home : Route()
    object Levels : Route()
    data class UnitR(val id: String) : Route()
    data class LessonR(val id: String) : Route()
    data class QuizR(val id: String) : Route()
    object Review : Route()
    object Profile : Route()
}

class MainActivity : ComponentActivity() {

    private lateinit var tts: TtsEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val course = CourseRepo.load(this)
        val store = Store(this)
        tts = TtsEngine(this)
        store.ensureCards(course.vocab())

        val startScreen = intent?.getStringExtra("screen") ?: "home"

        setContent {
            GhazalTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot(course, store, tts, startScreen)
                }
            }
        }
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AppRoot(course: Course, store: Store, tts: TtsEngine, startScreen: String = "home") {
    var route by remember {
        mutableStateOf<Route>(
            when (startScreen) {
                "levels" -> Route.Levels
                "unit" -> Route.UnitR(course.a1.units.first().id)
                "lesson" -> Route.LessonR(course.allLessons().first().id)
                "quiz" -> Route.QuizR(course.allLessons().first().id)
                "review" -> Route.Review
                "profile" -> Route.Profile
                else -> Route.Home
            }
        )
    }
    var toast by remember { mutableStateOf<String?>(null) }
    val speak: (String) -> Unit = { tts.speak(it) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2400)
            toast = null
        }
    }

    LaunchedEffect(store.state) {
        val b = store.checkBadges(course)
        if (b != null) toast = "شهادة جديدة: ${b.title}"
    }

    BackHandler(enabled = route != Route.Home) {
        route = when (val r = route) {
            is Route.LessonR -> course.unitOf(r.id)?.let { Route.UnitR(it.id) } ?: Route.Home
            is Route.QuizR -> Route.LessonR(r.id)
            is Route.UnitR -> Route.Levels
            else -> Route.Home
        }
    }

    Box(Modifier.fillMaxSize().background(Gz.Sand)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (val r = route) {
                    is Route.Home -> HomeScreen(
                        course = course,
                        store = store,
                        onOpenLesson = { route = Route.LessonR(it) },
                        onOpenUnit = { route = Route.UnitR(it) },
                        onLevels = { route = Route.Levels },
                        onReview = { route = Route.Review }
                    )
                    is Route.Levels -> LevelsScreen(course, store) { route = Route.UnitR(it) }
                    is Route.UnitR -> {
                        val unit = course.unit(r.id)
                        if (unit == null) {
                            route = Route.Home
                        } else {
                            UnitScreen(unit, store, onBack = { route = Route.Levels },
                                onOpenLesson = { route = Route.LessonR(it) })
                        }
                    }
                    is Route.LessonR -> {
                        val lesson = course.lesson(r.id)
                        val lessonUnit = course.unitOf(r.id)
                        if (lesson == null || lessonUnit == null) {
                            route = Route.Home
                        } else {
                            val lid = lesson.id
                            val uid = lessonUnit.id
                            LessonScreen(lesson, lessonUnit,
                                onBack = { route = Route.UnitR(uid) },
                                onStartQuiz = { route = Route.QuizR(lid) },
                                speak = speak)
                        }
                    }
                    is Route.QuizR -> {
                        val lesson = course.lesson(r.id)
                        if (lesson == null) {
                            route = Route.Home
                        } else {
                            val lid = lesson.id
                            QuizScreen(lesson, store,
                                onBackToLesson = { route = Route.LessonR(lid) },
                                onOpenLesson = { route = Route.LessonR(it) },
                                onHome = { route = Route.Home },
                                onQuizDone = { })
                        }
                    }
                    is Route.Review -> ReviewScreen(course, store, speak)
                    is Route.Profile -> ProfileScreen(course, store,
                        onLevels = { route = Route.Levels },
                        onReset = { route = Route.Home })
                }
            }
            if (route !is Route.LessonR && route !is Route.QuizR) {
                BottomNav(route) { route = it }
            }
        }
        toast?.let { msg ->
            Box(Modifier.fillMaxSize().padding(bottom = 90.dp), contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Gz.Ink)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) { Txt(msg, size = 12.sp, weight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}

@Composable
fun BottomNav(route: Route, onSelect: (Route) -> Unit) {
    val items = listOf(
        Triple("الرئيسية", "◉", Route.Home),
        Triple("المستويات", "▤", Route.Levels),
        Triple("المراجعة", "▭", Route.Review),
        Triple("حسابي", "☺", Route.Profile)
    )
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Gz.Line))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            items.forEach { (label, mark, target) ->
                val active = when (target) {
                    is Route.Home -> route is Route.Home
                    is Route.Levels -> route is Route.Levels || route is Route.UnitR
                    is Route.Review -> route is Route.Review
                    is Route.Profile -> route is Route.Profile
                    else -> false
                }
                Column(
                    Modifier.weight(1f).clickable { onSelect(target) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(mark, size = 17.sp, weight = FontWeight.Bold,
                        color = if (active) Gz.TealDark else Gz.Muted, align = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                    Txt(label, size = 10.sp, weight = FontWeight.Bold,
                        color = if (active) Gz.TealDark else Gz.Muted, align = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                    Box(
                        Modifier.size(4.dp).clip(CircleShape)
                            .background(if (active) Gz.Teal else Color.Transparent)
                    )
                }
            }
        }
    }
}
