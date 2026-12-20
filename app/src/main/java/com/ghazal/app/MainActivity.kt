package com.ghazal.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.shadow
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
    data class LessonR(val id: String, val step: Int = 0) : Route()
    data class QuizR(val id: String) : Route()
    object Review : Route()
    object Profile : Route()
    object Words : Route()
    object Pron : Route()
    object Placement : Route()
    object PlaceIntro : Route()
    object TrackPick : Route()
    object Track : Route()
    object TalkPick : Route()
    data class TalkR(val id: String) : Route()
    data class CertR(val id: String) : Route()
}

class MainActivity : ComponentActivity() {

    private lateinit var tts: TtsEngine
    private lateinit var sync: Syncer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val course = CourseRepo.load(this)
        val store = Store(this)
        sync = Syncer(this, store)
        sync.start()
        tts = TtsEngine(this)
        store.ensureCards(course.vocab())
        Pron.load(this)

        val startScreen = intent?.getStringExtra("screen") ?: ""
        applyTheme(intent?.getStringExtra("theme") ?: "play")
        // automated test hooks: they only ever run when the intent carries them
        intent?.getIntExtra("studySeconds", 0)?.let { if (it > 0) store.addStudySeconds(it) }
        intent?.getIntExtra("remindInSec", 0)?.let { if (it > 0) Reminder.scheduleIn(this, it) }
        if (android.os.Build.VERSION.SDK_INT >= 33 && Reminder.isOn(this) && !Reminder.canNotify(this)) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9)
        }
        val startTrack = intent?.getStringExtra("track")
        val startTalk = intent?.getStringExtra("scene")
        val startLesson = intent?.getStringExtra("lesson")
        val startStep = intent?.getIntExtra("step", 0) ?: 0
        val startCert = intent?.getStringExtra("cert")

        setContent {
            GhazalTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot(course, store, tts, startScreen, startLesson, startStep, sync = sync, startCert = startCert, startTrack = startTrack, startTalk = startTalk)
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
fun AppRoot(
    course: Course,
    store: Store,
    tts: TtsEngine,
    startScreen: String = "home",
    startLesson: String? = null,
    startStep: Int = 0,
    sync: Syncer,
    startCert: String? = null,
    startTrack: String? = null,
    startTalk: String? = null
) {
    var route by remember {
        mutableStateOf<Route>(
            when {
                startScreen == "home" -> Route.Home
                startScreen == "levels" -> Route.Levels
                startScreen == "unit" -> Route.UnitR(course.a1.units.first().id)
                startScreen == "lesson" -> Route.LessonR(startLesson ?: course.allLessons().first().id, startStep)
                startScreen == "quiz" -> Route.QuizR(course.allLessons().first().id)
                startScreen == "review" -> Route.Review
                startScreen == "profile" -> Route.Profile
                startScreen == "pron" -> Route.Pron
                startScreen == "placement" -> Route.Placement
                startScreen == "placeintro" -> Route.PlaceIntro
                startScreen == "track" -> Route.Track
                startScreen == "trackpick" -> Route.TrackPick
                startScreen == "talk" -> Route.TalkPick
                startScreen == "talkr" -> Route.TalkR(startTalk ?: "interview")
                startScreen == "words" -> Route.Words
                startScreen == "cert" -> Route.CertR(startCert ?: "first")
                !store.state.placementDone -> Route.PlaceIntro
                else -> Route.Home
            }
        )
    }
    var toast by remember { mutableStateOf<String?>(null) }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    val studying = route is Route.LessonR || route is Route.QuizR || route is Route.Review ||
        route is Route.Pron || route is Route.TalkR
    LaunchedEffect(studying) {
        while (studying) {
            kotlinx.coroutines.delay(15_000)
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                store.addStudySeconds(15)
            }
        }
    }
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    val tracks = remember { loadTracks(appCtx) }
    val scenes = remember { loadTalk(appCtx) }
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
            is Route.CertR -> Route.Profile
            is Route.TrackPick -> if (store.state.track.isBlank()) Route.Home else Route.Track
            is Route.Track -> Route.Home
            is Route.TalkPick -> Route.Home
            is Route.TalkR -> Route.TalkPick
            else -> Route.Home
        }
    }

    val showNav = route !is Route.LessonR && route !is Route.QuizR && route !is Route.CertR &&
        route !is Route.Pron && route !is Route.Placement && route !is Route.TrackPick &&
        route !is Route.TalkPick && route !is Route.TalkR && route !is Route.PlaceIntro
    Box(Modifier.fillMaxSize().background(Gz.Sand)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).padding(bottom = if (showNav) 78.dp else 0.dp)) {
                when (val r = route) {
                    is Route.Home -> HomeScreen(
                        course = course,
                        store = store,
                        onOpenLesson = { route = Route.LessonR(it) },
                        onOpenUnit = { route = Route.UnitR(it) },
                        onLevels = { route = Route.Levels },
                        onReview = { route = Route.Review },
                        onPron = { route = Route.Pron },
                        onTrack = { route = Route.Track },
                        onTalk = { route = Route.TalkPick }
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
                            LessonScreen(lesson, lessonUnit, store,
                                startStep = r.step,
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
                    is Route.Profile -> ProfileScreen(course, store, sync,
                        onLevels = { route = Route.Levels },
                        onOpenCert = { route = Route.CertR(it) },
                        onOpenWords = { route = Route.Words },
                        onReset = { route = Route.Home })
                    is Route.Words -> WordsScreen(course, store, tts, speak)
                    is Route.TalkPick -> TalkPickScreen(
                        scenes = scenes,
                        onPick = { route = Route.TalkR(it.id) },
                        onBack = { route = Route.Home }
                    )
                    is Route.TalkR -> {
                        val sc = scenes.firstOrNull { it.id == r.id } ?: scenes.firstOrNull()
                        if (sc == null) route = Route.Home else TalkScreen(
                            scene = sc,
                            store = store,
                            speak = speak,
                            onBack = { route = Route.TalkPick }
                        )
                    }
                    is Route.Pron -> PronScreen(store, tts) { route = Route.Home }
                    is Route.PlaceIntro -> PlaceIntroScreen(
                        onStart = { route = Route.Placement },
                        onSkip = {
                            store.setPlacement(1)
                            route = if (store.state.track.isBlank()) Route.TrackPick else Route.Home
                        }
                    )
                    is Route.Placement -> PlacementScreen(course, store) { unit ->
                        store.setPlacement(unit)
                        route = if (store.state.track.isBlank()) Route.TrackPick else Route.Home
                    }
                    is Route.TrackPick -> TrackPickScreen(
                        tracks = tracks,
                        current = store.state.track,
                        onPick = { t ->
                            store.setTrack(t.id, trackCards(t))
                            toast = "مجالك بقى ${t.ar}"
                            route = Route.Home
                        },
                        onSkip = { route = Route.Home }
                    )
                    is Route.Track -> {
                        val tr = trackById(tracks, startTrack ?: store.state.track)
                        if (tr == null) TrackPickScreen(
                            tracks = tracks,
                            current = "",
                            onPick = { t ->
                                store.setTrack(t.id, trackCards(t))
                                route = Route.Track
                            },
                            onSkip = { route = Route.Home }
                        ) else TrackScreen(
                            track = tr,
                            store = store,
                            speak = speak,
                            onBack = { route = Route.Home },
                            onChange = { route = Route.TrackPick }
                        )
                    }
                    is Route.CertR -> {
                        val badge = BADGES.firstOrNull { it.id == r.id } ?: BADGES.first()
                        CertificateScreen(
                            badge = badge,
                            name = store.state.name,
                            dateLabel = certDate(store.badgeDate(badge.id)),
                            onBack = { route = Route.Profile }
                        )
                    }
                }
            }
        }
        if (showNav) {
            Box(Modifier.fillMaxSize().padding(bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
                BottomNav(route) { route = it }
            }
        }
        toast?.let { msg ->
            Box(Modifier.fillMaxSize().padding(bottom = 104.dp), contentAlignment = Alignment.BottomCenter) {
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
        Triple("الرئيسية", Icons.Filled.Home, Route.Home),
        Triple("المستويات", Icons.Filled.List, Route.Levels),
        Triple("المراجعة", Icons.Filled.Refresh, Route.Review),
        Triple("كلماتي", Icons.Filled.Star, Route.Words),
        Triple("حسابي", Icons.Filled.Person, Route.Profile)
    )
    Row(
        Modifier.padding(horizontal = 22.dp).fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(Color.White)
            .border(1.dp, Gz.Line, RoundedCornerShape(30.dp))
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (label, icon, target) ->
            val active = when (target) {
                is Route.Home -> route is Route.Home
                is Route.Levels -> route is Route.Levels || route is Route.UnitR
                is Route.Review -> route is Route.Review
                is Route.Words -> route is Route.Words
                is Route.Profile -> route is Route.Profile
                else -> false
            }
            Row(
                Modifier.weight(if (active) 1.55f else 0.85f).clip(RoundedCornerShape(24.dp))
                    .background(if (active) Gz.TealLight else Color.Transparent)
                    .clickable { onSelect(target) }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon, contentDescription = label,
                    tint = if (active) Gz.TealDark else Gz.Muted,
                    modifier = Modifier.size(21.dp)
                )
                if (active) {
                    Spacer(Modifier.width(5.dp))
                    Txt(label, size = 10.sp, weight = FontWeight.Bold, color = Gz.TealDark, maxLines = 1)
                }
            }
        }
    }
}
