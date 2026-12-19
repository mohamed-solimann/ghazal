package com.ghazal.app

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A short sentence to read aloud, taken from what the learner is already studying. */
fun pronDrills(store: Store): List<String> {
    val out = ArrayList<String>()
    store.state.cards.values.sortedByDescending { it.seen }.forEach { c ->
        if (c.ex.isNotBlank() && c.ex.length in 8..70) out.add(c.ex)
    }
    store.state.cards.values.sortedBy { it.unit }.forEach { c ->
        if (c.en.isNotBlank() && !c.en.contains(" ")) out.add(c.en)
    }
    if (out.isEmpty()) out.add("Good morning, how are you?")
    return out.distinct()
}

@Composable
fun PronScreen(store: Store, tts: TtsEngine, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val drills = remember { pronDrills(store) }
    var idx by remember { mutableStateOf(0) }
    val target = drills[idx % drills.size]

    var listening by remember { mutableStateOf(false) }
    var thinking by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<PronResult?>(null) }
    var problem by remember { mutableStateOf("") }
    var denied by remember { mutableStateOf(false) }
    var pendingRecord by remember { mutableStateOf(false) }

    val mic = remember { Mic(ctx) }
    val recorder = remember { Recorder(ctx) }
    var recording by remember { mutableStateOf(false) }
    var take by remember { mutableStateOf<java.io.File?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun playTake(then: (() -> Unit)? = null) {
        val f = take ?: return
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
        try {
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            mp.setOnCompletionListener {
                try {
                    it.release()
                } catch (e: Exception) {
                }
                then?.invoke()
            }
            mp.prepare()
            mp.start()
            player = mp
        } catch (e: Exception) {
        }
    }

    fun stopAll() {
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
    }

    DisposableEffect(Unit) {
        onDispose {
            mic.stop()
            recorder.cancel()
            stopAll()
        }
    }
    mic.onText = { text ->
        listening = false
        thinking = false
        heard = text
        val r = Pron.score(target, text)
        result = r
        if (r.score >= 80) store.addXp(5)
    }
    mic.onFail = { code ->
        listening = false
        thinking = false
        problem = when (code) {
            Mic.ERR_PERMISSION -> "التطبيق محتاج إذن المايك عشان يسمعك."
            Mic.ERR_NETWORK -> offlineHelp()
            Mic.ERR_NO_ENGINE -> "الموبايل ده مفيهوش محرك تعرّف على الكلام. جرّب تنزّله من الإعدادات."
            Mic.ERR_NO_MATCH, Mic.ERR_TIMEOUT -> "مسمعتش حاجة واضحة. دوس على المايك واتكلم تاني."
            else -> "حصلت مشكلة في المايك. جرّب تاني."
        }
    }

    fun startRecording() {
        mic.stop()
        listening = false
        thinking = false
        stopAll()
        val ok = recorder.start()
        recording = ok
        if (!ok) problem = "مش قادر أستخدم المايك. اتأكد من الإذن وجرّب تاني."
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) {
            problem = ""
            if (pendingRecord) {
                pendingRecord = false
                startRecording()
            } else {
                thinking = true
                listening = true
                mic.start()
            }
        } else {
            pendingRecord = false
        }
    }

    fun begin() {
        problem = ""
        result = null
        heard = null
        val ok = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!ok) {
            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        thinking = true
        listening = true
        mic.start()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Gz.TealLight)
                    .clickable { mic.stop(); onBack() },
                contentAlignment = Alignment.Center
            ) { VIcon(Icons.AutoMirrored.Filled.ArrowBack, Gz.TealDark, 18.dp) }
            Spacer(Modifier.width(10.dp))
            Column {
                Txt("تدريب النطق", size = 18.sp, weight = FontWeight.Bold)
                Txt("قول الجملة، ونقولك أنهي صوت غلط", size = 11.sp, color = Gz.Muted)
            }
        }
        Spacer(Modifier.height(16.dp))

        GCard(pad = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EnTxt(target, size = 19.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Speaker(40.dp) { tts.speak(target) }
            }
            Spacer(Modifier.height(8.dp))
            Txt("اسمعها الأول، وبعدين دوس على المايك وقولها", size = 10.sp, color = Gz.Muted)
        }

        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(96.dp).clip(CircleShape)
                    .background(
                        if (listening) Brush.linearGradient(listOf(Color(0xFFB4372E), Color(0xFF7E241E)))
                        else Brush.linearGradient(listOf(Color(0xFF12796A), Gz.TealDark))
                    )
                    .clickable { if (listening) { mic.stop(); listening = false; thinking = false } else begin() },
                contentAlignment = Alignment.Center
            ) {
                if (thinking) {
                    CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 3.dp, color = Color.White)
                } else {
                    MicGlyph(if (listening) Color.White else Color.White, 34.dp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Txt(
            when {
                listening -> "سامعك... اتكلم عادي"
                else -> "دوس على المايك"
            },
            size = 12.sp, weight = FontWeight.Bold, color = Gz.Muted,
            align = TextAlign.Center, mod = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        GCard(pad = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Gz.TealLight),
                    contentAlignment = Alignment.Center
                ) { Txt("▶", size = 13.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Txt("اسمع نفسك وقارن", size = 14.sp, weight = FontWeight.Bold)
                    Txt("سجّل الجملة بصوتك، واسمعه وبعده النطق الصح", size = 10.sp, color = Gz.Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (recording) {
                Txt("بنسجّل... اتكلم وبعدين دوس وقف", size = 11.sp, color = Gz.Red, weight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                PBtn("وقف التسجيل", Modifier.fillMaxWidth(), bg = Gz.Red) {
                    take = recorder.stop()
                    recording = false
                }
            } else {
                PBtn(
                    if (take == null) "سجّل صوتك" else "سجّل تاني",
                    Modifier.fillMaxWidth(),
                    bg = Gz.TealLight, fg = Gz.TealDark
                ) {
                    val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        pendingRecord = true
                        permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        startRecording()
                    }
                }
            }
            val t = take
            if (t != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PBtn("اسمع صوتك", Modifier.weight(1f), bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, size = 12.sp) {
                        playTake()
                    }
                    PBtn("اسمع الصح", Modifier.weight(1f), bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, size = 12.sp) {
                        tts.speak(target)
                    }
                }
                Spacer(Modifier.height(8.dp))
                PBtn("قارن: صوتك ثم الصح", Modifier.fillMaxWidth(), size = 13.sp) {
                    playTake { tts.speak(target) }
                }
            }
        }

        if (denied) {
            Spacer(Modifier.height(12.dp))
            Txt(
                "عشان التدريب يشتغل، افتح إعدادات التطبيق واسمح بالمايك.",
                size = 11.sp, color = Gz.Red, align = TextAlign.Center, mod = Modifier.fillMaxWidth()
            )
        }
        if (problem.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            GCard(pad = 14.dp, bg = Gz.GoldLight, borderColor = Color(0xFFF0E0BF)) {
                Txt(problem, size = 11.sp, color = Color(0xFF8A6420), lineHeight = 19.sp)
            }
        }

        val r = result
        if (r != null) {
            Spacer(Modifier.height(16.dp))
            GCard(pad = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (r.score >= 80) Gz.GreenLight else if (r.score >= 50) Gz.GoldLight else Gz.RedLight),
                        contentAlignment = Alignment.Center
                    ) { Txt("${r.score}", size = 17.sp, weight = FontWeight.Bold, color = if (r.score >= 80) Gz.Green else if (r.score >= 50) Color(0xFF8A6420) else Gz.Red) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(
                            when {
                                r.score >= 95 -> "نطقك مظبوط"
                                r.score >= 80 -> "قريب جدًا"
                                r.score >= 50 -> "محاولة كويسة"
                                else -> "خلينا نجرّب تاني"
                            },
                            size = 15.sp, weight = FontWeight.Bold
                        )
                        Txt("سمعت: ${r.heard}", size = 10.sp, color = Gz.Muted, maxLines = 2)
                    }
                }
                Spacer(Modifier.height(12.dp))
                r.words.forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(18.dp).clip(CircleShape)
                                .background(if (w.ok) Gz.GreenLight else Gz.RedLight),
                            contentAlignment = Alignment.Center
                        ) { VIcon(if (w.ok) Icons.Filled.Check else Icons.Filled.Close, if (w.ok) Gz.Green else Gz.Red, 11.dp) }
                        Spacer(Modifier.width(8.dp))
                        EnTxt(w.word, size = 13.sp, weight = FontWeight.Bold,
                            color = if (w.ok) Gz.Ink else Gz.Red)
                        val f = w.fix
                        if (f != null && !f.extra) {
                            Spacer(Modifier.width(6.dp))
                            Txt("/${f.want}/", size = 11.sp, weight = FontWeight.Bold, color = Gz.TealDark)
                        }
                    }
                }
                val fixLine = Pron.sentence(r)
                if (fixLine.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Gz.TealLight).padding(12.dp)
                    ) { Txt(fixLine, size = 12.sp, color = Gz.TealDark, lineHeight = 20.sp) }
                    Spacer(Modifier.height(10.dp))
                    val w = r.fix
                    val f = w?.fix
                    if (f != null && !f.extra) {
                        PBtn("اسمع الكلمة تاني", bg = Gz.Card, fg = Gz.TealDark, borderColor = Gz.Line, size = 12.sp) {
                            tts.speak(w.word)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PBtn("جرّب تاني", Modifier.weight(1f), size = 13.sp) {
                        result = null
                        heard = null
                        problem = ""
                        begin()
                    }
                    PBtn("جملة تانية", Modifier.weight(1f), bg = Gz.Card, fg = Gz.Ink, borderColor = Gz.Line, size = 13.sp) {
                        idx += 1
                        result = null
                        heard = null
                        problem = ""
                        mic.stop()
                        listening = false
                        thinking = false
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Txt(
            if (mic.onDeviceAvailable())
                "التصحيح بيشتغل على الموبايل من غير إنترنت."
            else
                "لو الموبايل مش منزّل باقة الإنجليزي، المايك ممكن يحتاج إنترنت. تعرف تنزّلها من إعدادات الموبايل.",
            size = 10.sp, color = Gz.Muted, lineHeight = 17.sp
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** plain mic shape so it looks the same on every phone */
@Composable
private fun MicGlyph(tint: Color, size: androidx.compose.ui.unit.Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = androidx.compose.ui.graphics.Path()
        val bw = w * 0.34f
        p.addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = (w - bw) / 2f, top = h * 0.06f,
                right = (w + bw) / 2f, bottom = h * 0.62f,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 2f, bw / 2f)
            )
        )
        drawPath(p, tint)
        drawArc(
            tint, 0f, 180f, false,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.30f),
            size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.5f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.08f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
        drawLine(
            tint,
            androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.8f),
            androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.94f),
            strokeWidth = w * 0.08f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

fun offlineHelp(): String =
    "الموبايل مش لاقي باقة الإنجليزي للكلام من غير إنترنت. افتح: الإعدادات ← النظام ← اللغات والإدخال ← الإدخال الصوتي ← Google ← التعرّف على الكلام بدون إنترنت ← نزّل English (US). المسار ممكن يختلف شوية من موبايل لموبايل."
