package com.ghazal.app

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The optional account card: sign in to keep progress across phones, or carry on without one. */
@Composable
fun AccountCard(sync: Syncer) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        sync.completeSignIn(res.data)
    }
    val user = sync.user
    GCard(pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Gz.TealLight),
                contentAlignment = Alignment.Center
            ) {
                Txt(if (user == null) "G" else "✓", size = 14.sp, weight = FontWeight.Bold, color = Gz.TealDark)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt("الحساب والمزامنة", size = 14.sp, weight = FontWeight.Bold)
                Txt(
                    if (user == null) "تقدّمك محفوظ على الموبايل."
                    else "تقدّمك محفوظ على الموبايل وعلى حسابك.",
                    size = 10.sp, color = Gz.Muted
                )
            }
            if (sync.busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Gz.Teal
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (user == null) {
            Txt(
                "سجّل بحساب جوجل ولو غيّرت الموبايل أو مسحت التطبيق، تقدّمك يرجع زي ما هو. من غير حساب كل حاجة شغالة عادي، بس التقدّم يفضل على الموبايل ده بس.",
                size = 11.sp, color = Gz.Ink2, lineHeight = 19.sp
            )
            Spacer(Modifier.height(12.dp))
            PBtn("سجّل بحساب جوجل", Modifier.fillMaxWidth()) { launcher.launch(sync.signInIntent()) }
        } else {
            Txt(user.email ?: "", size = 11.sp, weight = FontWeight.Bold, color = Gz.Ink2)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(statusColor(sync.phase)))
                Spacer(Modifier.width(6.dp))
                Txt(statusText(sync), size = 10.sp, color = Gz.Muted)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PBtn(
                    "مزامنة الآن",
                    Modifier.weight(1f),
                    bg = Gz.TealLight,
                    fg = Gz.TealDark
                ) { sync.pushNow() }
                PBtn(
                    "تسجيل الخروج",
                    Modifier.weight(1f),
                    bg = Gz.Card,
                    fg = Gz.Ink2,
                    borderColor = Gz.Line
                ) { sync.signOut() }
            }
        }
        if (sync.note.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Gz.RedLight)
                    .border(1.dp, Gz.Red.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Txt(sync.note, size = 11.sp, color = Gz.Red, lineHeight = 20.sp)
            }
            Spacer(Modifier.height(14.dp))
        } else {
            Spacer(Modifier.height(12.dp))
        }
        Txt(
            "بنسجّل تقدّمك بس: الدروس اللي خلّصتها، الكلمات، النقط، والشهادات. مفيش رسايل ولا صور ولا أي حاجة تانية.",
            size = 10.sp, color = Gz.Muted, lineHeight = 19.sp
        )
    }
}

private fun statusColor(p: Syncer.Phase): Color = when (p) {
    Syncer.Phase.SYNCED -> Gz.Green
    Syncer.Phase.SYNCING -> Gz.Gold
    Syncer.Phase.OFFLINE -> Gz.Gold
    Syncer.Phase.ERROR -> Gz.Red
    else -> Gz.Muted
}

private fun statusText(sync: Syncer): String = when (sync.phase) {
    Syncer.Phase.SYNCED -> {
        val t = sync.lastSync
        if (t <= 0L) "متزامن"
        else "آخر مزامنة " + SimpleDateFormat("h:mm a", Locale.US).format(Date(t))
    }
    Syncer.Phase.SYNCING -> "بيزامن..."
    Syncer.Phase.OFFLINE -> "مفيش نت دلوقتي، هنزامن أول ما يرجع"
    Syncer.Phase.ERROR -> "المزامنة وقفت، جرّب «مزامنة الآن»"
    else -> ""
}
