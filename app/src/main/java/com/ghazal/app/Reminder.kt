package com.ghazal.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONObject
import java.util.Calendar

/**
 * The daily reminder. It is a plain Android alarm on the phone itself: no server, no account,
 * no connection, and it still fires after a reboot because the boot receiver puts it back.
 */
object Reminder {
    private const val PREFS = "ghazal_reminder"
    private const val KEY_ON = "on"
    private const val KEY_HOUR = "hour"
    private const val KEY_MIN = "min"
    private const val CHANNEL = "ghazal_daily"
    const val ALARM_REQUEST = 4711

    fun isOn(ctx: Context): Boolean = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, false)
    fun hour(ctx: Context): Int = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_HOUR, 19)
    fun minute(ctx: Context): Int = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_MIN, 0)

    fun save(ctx: Context, on: Boolean, hour: Int, minute: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ON, on).putInt(KEY_HOUR, hour).putInt(KEY_MIN, minute).apply()
        if (on) scheduleNext(ctx) else cancel(ctx)
    }

    fun canNotify(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33)
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        else true

    private fun pending(ctx: Context): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            ctx, ALARM_REQUEST, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** the next time today or tomorrow that matches the chosen hour and minute */
    private fun nextAt(hour: Int, minute: Int): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, minute)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis() + 2000) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    fun scheduleNext(ctx: Context) {
        if (!isOn(ctx)) return
        set(ctx, nextAt(hour(ctx), minute(ctx)))
    }

    /** used by the automated test to fire a reminder a minute from now */
    fun scheduleIn(ctx: Context, seconds: Int) {
        set(ctx, System.currentTimeMillis() + seconds * 1000L)
    }

    private fun set(ctx: Context, at: Long) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx)
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: Exception) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(ctx))
    }

    private fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "التذكير اليومي", NotificationManager.IMPORTANCE_DEFAULT)
        ch.description = "تذكير واحد كل يوم بميعاد تختاره"
        nm.createNotificationChannel(ch)
    }

    /** where the notification should take the learner: review when cards are waiting, else the next lesson */
    private fun target(ctx: Context): String {
        return try {
            val raw = ctx.getSharedPreferences("ghazal", Context.MODE_PRIVATE).getString("state", null)
            if (raw == null) "lesson" else {
                val cards = JSONObject(raw).optJSONObject("cards")
                val now = System.currentTimeMillis()
                var due = 0
                if (cards != null) {
                    val keys = cards.keys()
                    while (keys.hasNext()) {
                        val c = cards.optJSONObject(keys.next()) ?: continue
                        if (c.optInt("seen", 0) > 0 && c.optLong("due", 0) <= now) due++
                    }
                }
                if (due > 0) "review" else "lesson"
            }
        } catch (e: Exception) {
            "lesson"
        }
    }

    fun notifyNow(ctx: Context) {
        channel(ctx)
        val screen = target(ctx)
        val open = Intent(ctx, MainActivity::class.java).apply {
            putExtra("screen", screen)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, 4712, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("غزال")
            .setContentText(
                if (screen == "review") "عندك كلمات مستنية المراجعة. عشر دقايق وخلاص."
                else "عشر دقايق إنجليزي النهارده؟ الدرس الجاي مستنيك."
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            if (canNotify(ctx)) NotificationManagerCompat.from(ctx).notify(4713, n)
        } catch (e: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent?) {
        Reminder.notifyNow(ctx)
        Reminder.scheduleNext(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) Reminder.scheduleNext(ctx)
    }
}

/** The settings card: on or off, and the time it fires. */
@Composable
fun ReminderCard(store: Store) {
    val ctx = LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    var on by remember { mutableStateOf(Reminder.isOn(ctx)) }
    var hour by remember { mutableStateOf(Reminder.hour(ctx)) }
    var minute by remember { mutableStateOf(Reminder.minute(ctx)) }

    fun apply(nOn: Boolean, h: Int, m: Int) {
        on = nOn
        hour = h
        minute = m
        Reminder.save(ctx, nOn, h, m)
    }

    fun shift(delta: Int) {
        var total = hour * 60 + minute + delta
        if (total < 0) total += 24 * 60
        if (total >= 24 * 60) total -= 24 * 60
        apply(on, total / 60, total % 60)
    }

    fun label(h: Int, m: Int): String {
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val suffix = if (h < 12) "ص" else "م"
        return "$h12:${m.toString().padStart(2, '0')} $suffix"
    }

    GCard(pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Txt("تذكير يومي", size = 14.sp, weight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Txt(
                    if (on) "هنفكّرك كل يوم الساعة ${label(hour, minute)}" else "مقفول — مش هيفكّرك بحاجة",
                    size = 11.sp, color = Gz.Muted
                )
            }
            Switch(
                checked = on,
                onCheckedChange = { checked ->
                    apply(checked, hour, minute)
                    if (checked && Build.VERSION.SDK_INT >= 33 && !Reminder.canNotify(ctx)) {
                        ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Gz.Teal)
            )
        }
        if (on) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Gz.TealLight)
                        .clickable { shift(-30) },
                    contentAlignment = Alignment.Center
                ) { Txt("−", size = 18.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Txt(label(hour, minute), size = 18.sp, weight = FontWeight.Bold, align = TextAlign.Center)
                }
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Gz.TealLight)
                        .clickable { shift(30) },
                    contentAlignment = Alignment.Center
                ) { Txt("+", size = 18.sp, weight = FontWeight.Bold, color = Gz.TealDark) }
            }
            Spacer(Modifier.height(8.dp))
            Txt(
                "التذكير بيشتغل من غير إنترنت، وبيتبعت من الموبايل نفسه.",
                size = 10.sp, color = Gz.Muted, align = TextAlign.Right, mod = Modifier.fillMaxWidth(),
                lineHeight = 16.sp
            )
        }
    }
}
