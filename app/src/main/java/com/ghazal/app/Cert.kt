package com.ghazal.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Date

private val AR_MONTHS = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

fun certDate(at: Long): String {
    val c = Calendar.getInstance()
    if (at > 0) c.time = Date(at)
    return "${c.get(Calendar.DAY_OF_MONTH)} ${AR_MONTHS[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
}

private const val CREAM = 0xFFFBF7EC.toInt()
private const val TEAL = 0xFF0E6B5C.toInt()
private const val TEAL_DARK = 0xFF0A4B41.toInt()
private const val INK = 0xFF14201D.toInt()
private const val MUTED = 0xFF6A7C77.toInt()
private const val GOLD = 0xFFC0913B.toInt()
private const val GOLD_DARK = 0xFF8A6420.toInt()

private fun tp(size: Float, color: Int, tf: Typeface, align: Paint.Align = Paint.Align.CENTER): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = tf
        textAlign = align
        isSubpixelText = true
    }

private fun wrap(p: Paint, s: String, maxW: Float): List<String> {
    val out = mutableListOf<String>()
    var cur = ""
    s.split(' ').forEach { w ->
        val test = if (cur.isEmpty()) w else "$cur $w"
        if (p.measureText(test) <= maxW) cur = test
        else {
            if (cur.isNotEmpty()) out.add(cur)
            cur = w
        }
    }
    if (cur.isNotEmpty()) out.add(cur)
    return out
}

/** draws the certificate itself, so the shared image is exactly the one on screen */
fun renderCertificate(ctx: Context, badge: Badge, name: String, dateLabel: String): Bitmap {
    val w = 1080
    val h = 1500
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val reg = ResourcesCompat.getFont(ctx, R.font.cairo_regular) ?: Typeface.DEFAULT
    val bold = ResourcesCompat.getFont(ctx, R.font.cairo_bold) ?: Typeface.DEFAULT_BOLD
    val cx = w / 2f

    c.drawColor(CREAM)

    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    stroke.color = TEAL
    stroke.strokeWidth = 14f
    c.drawRoundRect(RectF(44f, 44f, w - 44f, h - 44f), 48f, 48f, stroke)
    stroke.color = GOLD
    stroke.strokeWidth = 3f
    c.drawRoundRect(RectF(78f, 78f, w - 78f, h - 78f), 32f, 32f, stroke)

    // emblem
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL }
    c.drawRoundRect(RectF(cx - 64f, 150f, cx + 64f, 278f), 36f, 36f, fill)
    c.drawText("غ", cx, 258f, tp(76f, 0xFFFFFFFF.toInt(), bold))

    c.drawText("غزال", cx, 370f, tp(46f, TEAL, bold))
    c.drawText("C E R T I F I C A T E", cx, 432f, tp(27f, GOLD, reg))

    c.drawText("شهادة إنجاز", cx, 530f, tp(88f, TEAL_DARK, bold))

    stroke.color = GOLD
    stroke.strokeWidth = 4f
    c.drawLine(cx - 190f, 580f, cx - 26f, 580f, stroke)
    c.drawLine(cx + 26f, 580f, cx + 190f, 580f, stroke)
    val diamond = Path()
    diamond.moveTo(cx, 566f)
    diamond.lineTo(cx + 14f, 580f)
    diamond.lineTo(cx, 594f)
    diamond.lineTo(cx - 14f, 580f)
    diamond.close()
    c.drawPath(diamond, fill.apply { color = GOLD })

    c.drawText("تُمنح هذه الشهادة إلى", cx, 670f, tp(34f, MUTED, reg))

    val nm = name.trim().ifBlank { "متعلّم غزال" }
    var nameSize = 96f
    val namePaint = tp(nameSize, INK, bold)
    while (namePaint.measureText(nm) > w - 400f && nameSize > 54f) {
        nameSize -= 4f
        namePaint.textSize = nameSize
    }
    c.drawText(nm, cx, 786f, namePaint)

    stroke.color = GOLD
    stroke.strokeWidth = 4f
    c.drawLine(cx - 200f, 856f, cx + 200f, 856f, stroke)

    c.drawText("لإنجازه", cx, 922f, tp(30f, MUTED, reg))
    c.drawText(westernDigits(badge.title), cx, 1000f, tp(60f, GOLD_DARK, bold))

    val descPaint = tp(34f, MUTED, reg)
    val descLines = wrap(descPaint, westernDigits(badge.desc), w - 340f)
    var dy = 1062f
    descLines.take(3).forEach { line ->
        c.drawText(line, cx, dy, descPaint)
        dy += 48f
    }

    // seal
    val sealCx = 210f
    val sealCy = 1272f
    val seal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
    c.drawCircle(sealCx, sealCy, 96f, seal)
    stroke.color = CREAM
    stroke.strokeWidth = 6f
    c.drawCircle(sealCx, sealCy, 78f, stroke)
    c.drawText("غ", sealCx, sealCy + 26f, tp(72f, 0xFFFFFFFF.toInt(), bold))

    // date
    c.drawText("التاريخ", w - 190f, 1236f, tp(26f, MUTED, reg, Paint.Align.RIGHT))
    c.drawText(dateLabel, w - 190f, 1286f, tp(36f, INK, bold, Paint.Align.RIGHT))

    c.drawText("غزال · تعلّم الإنجليزي من الصفر", cx, 1400f, tp(26f, MUTED, reg))

    return bmp
}

fun saveCertImage(ctx: Context, bmp: Bitmap, id: String): String {
    val fileName = "ghazal-shahada-$id.png"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ghazal")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri == null) "مش قادر أحفظ الصورة"
            else {
                ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                "اتحفظت في الصور"
            }
        } else {
            val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "certificates").apply { mkdirs() }
            FileOutputStream(File(dir, fileName)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            "اتحفظت في مجلد التطبيق"
        }
    } catch (e: Exception) {
        "مش قادر أحفظ الصورة"
    }
}

fun shareCertImage(ctx: Context, bmp: Bitmap, id: String) {
    try {
        val dir = File(ctx.cacheDir, "certs").apply { mkdirs() }
        val f = File(dir, "ghazal-shahada-$id.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, "شارك الشهادة"))
    } catch (e: Exception) {
        // nothing to do: the chooser failing is not worth breaking the screen
    }
}

@Composable
fun CertificateScreen(badge: Badge, name: String, dateLabel: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val bmp = remember(badge.id, name, dateLabel) { renderCertificate(ctx, badge, name, dateLabel) }
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2200)
            toast = null
        }
    }
    Box(Modifier.fillMaxSize().background(Gz.Sand)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackButton { onBack() }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt("الشهادة", size = 17.sp, weight = FontWeight.Bold)
                    Txt(westernDigits(badge.title), size = 11.sp, weight = FontWeight.Bold, color = Gz.Muted)
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "شهادة ${badge.title}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    PBtn(
                        "احفظ الصورة", bg = Gz.Card, fg = Gz.TealDark, borderColor = Gz.Line,
                        mod = Modifier.weight(1f)
                    ) { toast = saveCertImage(ctx, bmp, badge.id) }
                    Spacer(Modifier.width(10.dp))
                    PBtn("شارك", mod = Modifier.weight(1f)) { shareCertImage(ctx, bmp, badge.id) }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        toast?.let { msg ->
            Box(Modifier.fillMaxSize().padding(bottom = 34.dp), contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Gz.Ink)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) { Txt(msg, size = 12.sp, weight = FontWeight.Bold, color = Color.White) }
            }
        }
    }
}
