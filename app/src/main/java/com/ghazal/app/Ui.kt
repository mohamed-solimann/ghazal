package com.ghazal.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** keep digits western even when the phone itself is set to an arabic locale */
private val LatinDigits = LocaleList("en-US")

@Composable
fun Txt(
    text: String,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Gz.Ink,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: TextUnit = (size.value * 1.55f).sp,
    mod: Modifier = Modifier
) {
    Text(
        text = westernDigits(text),
        modifier = mod,
        color = color,
        fontSize = size,
        fontWeight = weight,
        fontFamily = Cairo,
        textAlign = align,
        maxLines = maxLines,
        lineHeight = lineHeight,
        style = TextStyle(fontFamily = Cairo, fontSize = size, localeList = LatinDigits)
    )
}

@Composable
fun EnTxt(
    text: String,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Gz.Ink,
    align: TextAlign = TextAlign.Left,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: TextUnit = (size.value * 1.55f).sp,
    mod: Modifier = Modifier
) {
    Text(
        text = westernDigits(text),
        modifier = mod,
        color = color,
        fontSize = size,
        fontWeight = weight,
        fontFamily = Cairo,
        textAlign = align,
        maxLines = maxLines,
        lineHeight = lineHeight,
        style = TextStyle(
            fontFamily = Cairo, fontSize = size, textDirection = TextDirection.Ltr,
            localeList = LatinDigits
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixedText(
    raw: String,
    size: TextUnit = 14.sp,
    color: Color = Gz.Ink,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: TextUnit = (size.value * 1.6f).sp,
    mod: Modifier = Modifier
) {
    val parts = androidx.compose.runtime.remember(raw) { segments(raw) }
    FlowRow(mod.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        parts.forEach { seg ->
            if (seg.latin) {
                EnTxt(seg.text, size = size, weight = weight, color = color, lineHeight = lineHeight)
            } else {
                Txt(seg.text, size = size, weight = weight, color = color, lineHeight = lineHeight)
            }
        }
    }
}

@Composable
fun VIcon(image: ImageVector, tint: Color = Gz.Ink, size: Dp = 22.dp) {
    Icon(imageVector = image, contentDescription = null, tint = tint, modifier = Modifier.size(size))
}

@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Gz.Card)
            .border(1.dp, Gz.Line, RoundedCornerShape(12.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { VIcon(Icons.AutoMirrored.Filled.ArrowBack, Gz.Ink, 20.dp) }
}

@Composable
fun Bar(value: Float, color: Color = Gz.Teal, track: Color = Gz.Sand2, height: Dp = 6.dp) {
    val shape = RoundedCornerShape(height)
    Box(Modifier.fillMaxWidth().height(height).clip(shape).background(track)) {
        val f = value.coerceIn(0f, 1f)
        if (f > 0f) Box(Modifier.fillMaxWidth(f).height(height).clip(shape).background(color))
    }
}

@Composable
fun Ring(progress: Float, size: Dp = 76.dp, stroke: Dp = 6.dp, color: Color = Color.White, track: Color = Color(0x38FFFFFF), label: String? = null) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val r = (this.size.minDimension - sw) / 2f
            val topLeft = Offset((this.size.width - 2 * r) / 2f, (this.size.height - 2 * r) / 2f)
            val arcSize = Size(2 * r, 2 * r)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
            drawArc(
                color, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize,
                style = Stroke(sw, cap = StrokeCap.Round)
            )
        }
        if (label != null) Txt(label, size = 15.sp, weight = FontWeight.Bold, color = color)
    }
}

@Composable
fun GCard(
    mod: Modifier = Modifier,
    pad: Dp = 16.dp,
    bg: Color = Gz.Card,
    borderColor: Color = Gz.Line,
    radius: Dp = Gz.Radius,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        mod.fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(radius))
            .padding(pad),
        content = content
    )
}

@Composable
fun PBtn(
    text: String,
    mod: Modifier = Modifier,
    bg: Color = Gz.Teal,
    fg: Color = Color.White,
    borderColor: Color? = null,
    size: TextUnit = 14.sp,
    padV: Dp = 14.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(Gz.BtnRadius)
    var m = mod.clip(shape).background(bg).clickable { onClick() }
    if (borderColor != null) m = m.border(1.5.dp, borderColor, shape)
    Box(m.padding(horizontal = 16.dp, vertical = padV), contentAlignment = Alignment.Center) {
        Txt(text, size = size, weight = FontWeight.Bold, color = fg, align = TextAlign.Center)
    }
}

@Composable
fun Speaker(size: Dp = 36.dp, onSpeak: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Gz.TealLight).clickable { onSpeak() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(size * 0.5f)) {
            val w = this.size.width
            val h = this.size.height
            val p = Path()
            p.moveTo(w * 0.12f, h * 0.34f)
            p.lineTo(w * 0.3f, h * 0.34f)
            p.lineTo(w * 0.52f, h * 0.16f)
            p.lineTo(w * 0.52f, h * 0.84f)
            p.lineTo(w * 0.3f, h * 0.66f)
            p.lineTo(w * 0.12f, h * 0.66f)
            p.close()
            drawPath(p, Gz.TealDark)
            drawArc(Gz.TealDark, -50f, 100f, false, Offset(w * 0.52f, h * 0.3f), Size(w * 0.22f, h * 0.4f), style = Stroke(w * 0.07f, cap = StrokeCap.Round))
            drawArc(Gz.TealDark, -50f, 100f, false, Offset(w * 0.52f, h * 0.18f), Size(w * 0.4f, h * 0.64f), style = Stroke(w * 0.07f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun Chip(text: String, bg: Color = Gz.Card, fg: Color = Gz.Ink, border: Color = Gz.Line) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(bg).border(1.dp, border, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) { Txt(text, size = 12.sp, weight = FontWeight.Bold, color = fg) }
}

@Composable
fun BrandRow(streak: Int, xp: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF12796A), Gz.TealDark))),
            contentAlignment = Alignment.Center
        ) { Txt("غ", size = 20.sp, weight = FontWeight.Bold, color = Color.White) }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Txt("غزال", size = 19.sp, weight = FontWeight.Bold)
            Txt("Ghazal · English", size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
        }
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(Gz.GoldLight)
                .border(1.dp, Color(0xFFF0E0BF), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp)
        ) { EnTxt("$streak", size = 12.sp, weight = FontWeight.Bold, color = Color(0xFF9A5B12)) }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(Gz.TealLight)
                .border(1.dp, Color(0xFFCFE5DF), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp)
        ) { EnTxt("$xp XP", size = 12.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
    }
}

@Composable
fun SectionHead(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(title, size = 16.sp, weight = FontWeight.Bold, mod = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun SaveStar(on: Boolean, size: Dp = 28.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (on) Gz.GoldLight else Gz.Sand).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        VIcon(Icons.Filled.Star, if (on) Gz.Gold else Color(0xFFB7C1BD), size * 0.58f)
    }
}

private val COL_EN = 86.dp
private val COL_POS = 32.dp

/**
 * one vocabulary row: a fixed grid so every row in the lesson lines up.
 * columns right to left: speaker | english | pos chip | arabic meaning | save star
 */
@Composable
fun WordRow(w: Word, saved: Boolean, onSpeak: () -> Unit, onSave: () -> Unit, showEx: Boolean = false) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Gz.Card)
            .border(1.dp, Gz.Line, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Speaker(28.dp, onSpeak)
            Spacer(Modifier.width(8.dp))
            EnTxt(
                plain(w.en), size = 15.sp, weight = FontWeight.Bold, align = TextAlign.Right,
                maxLines = 2, mod = Modifier.width(COL_EN)
            )
            Box(Modifier.width(COL_POS), contentAlignment = Alignment.Center) {
                if (w.pos.isNotEmpty()) {
                    Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Gz.Sand2).padding(horizontal = 5.dp, vertical = 1.dp)) {
                        Txt(w.pos, size = 10.sp, weight = FontWeight.Bold, color = Gz.Muted)
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Txt(fmt(w.ar), size = 13.sp, color = Gz.Muted, maxLines = 2, mod = Modifier.weight(1f))
            Spacer(Modifier.width(3.dp))
            SaveStar(saved, 26.dp, onSave)
        }
        if (showEx && w.ex.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            EnTxt(
                plain(w.ex), size = 11.sp, color = Gz.Muted, maxLines = 2,
                lineHeight = 17.sp, mod = Modifier.fillMaxWidth().padding(start = 6.dp)
            )
            if (w.exAr.isNotEmpty()) {
                Spacer(Modifier.height(1.dp))
                Txt(
                    fmt(w.exAr), size = 10.sp, color = Gz.Muted, maxLines = 2,
                    lineHeight = 16.sp, mod = Modifier.fillMaxWidth().padding(start = 6.dp)
                )
            }
        }
    }
}

@Composable
fun BlockView(b: Block, speak: (String) -> Unit, store: Store) {
    when (b) {
        is Block.Para -> {
            Spacer(Modifier.height(14.dp))
            GCard(pad = 15.dp, radius = 16.dp, bg = if (b.lead) Gz.TealLight else Gz.Card,
                borderColor = if (b.lead) Color(0xFFCFE5DF) else Gz.Line) {
                Txt(fmt(b.text), size = 14.sp, color = if (b.lead) Gz.TealDark else Gz.Ink2, lineHeight = 26.sp)
            }
        }
        is Block.Rule -> {
            Spacer(Modifier.height(14.dp))
            GCard(pad = 16.dp, radius = 16.dp) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Gz.GoldLight)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) { Txt("القاعدة", size = 11.sp, weight = FontWeight.Bold, color = Gz.Gold) }
                Spacer(Modifier.height(8.dp))
                Txt(fmt(b.text), size = 14.sp, color = Gz.Ink2, lineHeight = 26.sp)
            }
        }
        is Block.Note -> {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Gz.GoldLight)
                    .padding(13.dp)
            ) {
                Box(Modifier.width(3.dp).height(40.dp).clip(RoundedCornerShape(3.dp)).background(Gz.Gold))
                Spacer(Modifier.width(10.dp))
                Txt(fmt(b.text), size = 13.sp, color = Color(0xFF6E5320), lineHeight = 23.sp, mod = Modifier.weight(1f))
            }
        }
        is Block.Table -> {
            Spacer(Modifier.height(14.dp))
            GCard(pad = 0.dp, radius = 14.dp) {
                Row(Modifier.fillMaxWidth().background(Gz.Sand2).padding(horizontal = 11.dp, vertical = 8.dp)) {
                    b.head.forEach { h ->
                        Txt(fmt(h), size = 11.sp, weight = FontWeight.Bold, color = Gz.Ink2, mod = Modifier.weight(1f))
                    }
                }
                b.rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp)) {
                        row.forEach { c ->
                            Txt(fmt(c), size = 13.sp, mod = Modifier.weight(1f))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Gz.Line))
                }
            }
        }
        is Block.Ex -> {
            Spacer(Modifier.height(12.dp))
            b.items.forEach { w ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp))
                        .background(Gz.Card).border(1.dp, Gz.Line, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        EnTxt(plain(w.en), size = 15.sp, weight = FontWeight.Bold, lineHeight = 24.sp)
                        Spacer(Modifier.height(2.dp))
                        Txt(fmt(w.ar), size = 12.sp, color = Gz.Muted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Speaker(34.dp) { speak(w.en) }
                    Spacer(Modifier.width(6.dp))
                    SaveStar(store.isSaved(w.en), 30.dp) { store.toggleSaved(w.en, w.ar, w.pos) }
                }
            }
        }
        is Block.Words -> {
            Spacer(Modifier.height(12.dp))
            b.items.forEach { w ->
                Box(Modifier.padding(bottom = 8.dp)) {
                    WordRow(w, store.isSaved(w.en), { speak(w.en) }, { store.toggleSaved(w.en, w.ar, w.pos) })
                }
            }
        }
        is Block.Dialogue -> {
            Spacer(Modifier.height(12.dp))
            GCard(pad = 14.dp, radius = 16.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(RoundedCornerShape(50)).background(Gz.Sand2).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Txt("حوار", size = 11.sp, weight = FontWeight.Bold, color = Gz.Ink2)
                    }
                    Spacer(Modifier.weight(1f))
                    PBtn("اسمع الحوار", bg = Gz.Card, fg = Gz.TealDark, borderColor = Gz.Line, size = 12.sp, padV = 7.dp) {
                        speak(b.lines.joinToString(" . ") { it.en })
                    }
                }
                Spacer(Modifier.height(10.dp))
                b.lines.forEachIndexed { i, l ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape)
                                .background(if (i % 2 == 0) Gz.TealLight else Gz.GoldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt(l.who, size = 11.sp, weight = FontWeight.Bold,
                                color = if (i % 2 == 0) Gz.TealDark else Color(0xFF8A6420))
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            EnTxt(plain(l.en), size = 14.sp, weight = FontWeight.Bold, lineHeight = 23.sp)
                            if (l.ar.isNotEmpty()) Txt(fmt(l.ar), size = 11.sp, color = Gz.Muted, lineHeight = 19.sp)
                        }
                        Spacer(Modifier.width(6.dp))
                        Speaker(30.dp) { speak(l.en) }
                        Spacer(Modifier.width(4.dp))
                        SaveStar(store.isSaved(l.en), 26.dp) { store.toggleSaved(l.en, l.ar, "") }
                    }
                }
            }
        }
        is Block.Listen -> ListenCard(b, speak)
        is Block.Passage -> {
            Spacer(Modifier.height(12.dp))
            GCard(pad = 16.dp, radius = 16.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Txt(fmt(b.title), size = 12.sp, weight = FontWeight.Bold, color = Gz.Muted, mod = Modifier.weight(1f))
                    Speaker(34.dp) { speak(b.paras.joinToString(" ")) }
                }
                Spacer(Modifier.height(8.dp))
                b.paras.forEach { p ->
                    EnTxt(plain(p), size = 15.sp, lineHeight = 27.sp, mod = Modifier.padding(bottom = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun ListenCard(b: Block.Listen, speak: (String) -> Unit) {
    var revealed = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Spacer(Modifier.height(14.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF123B35), Gz.TealDark)))
            .padding(18.dp)
    ) {
        Txt("تدريب استماع", size = 11.sp, weight = FontWeight.Bold, color = Color(0xCCFFFFFF))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(Color.White).clickable { speak(b.en) },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val p = Path()
                    p.moveTo(size.width * 0.2f, size.height * 0.12f)
                    p.lineTo(size.width * 0.85f, size.height * 0.5f)
                    p.lineTo(size.width * 0.2f, size.height * 0.88f)
                    p.close()
                    drawPath(p, Gz.TealDark)
                }
            }
            Spacer(Modifier.width(12.dp))
            Txt(
                if (b.hint.isNotEmpty()) b.hint else "دوس وشغّل، اسمع الجملة مرتين قبل ما تشوف الكلام.",
                size = 12.sp, color = Color(0xD9FFFFFF), lineHeight = 21.sp, mod = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        PBtn(if (revealed.value) "اخفي النص" else "وريني النص والترجمة", bg = Color(0x1FFFFFFF), fg = Color.White,
            borderColor = Color(0x44FFFFFF), size = 12.sp, padV = 8.dp) { revealed.value = !revealed.value }
        if (revealed.value) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x2AFFFFFF)))
            Spacer(Modifier.height(10.dp))
            EnTxt(plain(b.en), size = 16.sp, weight = FontWeight.Bold, color = Color.White, lineHeight = 26.sp)
            Spacer(Modifier.height(3.dp))
            Txt(fmt(b.ar), size = 12.sp, color = Color(0xB3FFFFFF))
        }
    }
}
