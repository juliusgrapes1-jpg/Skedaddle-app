package com.example.skedaddle

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar

// One reminder, saved on the phone so it works even when the app is closed
@Serializable
data class AlarmEntry(
    val id: Int,
    val subject: String,
    val room: String,
    val day: String,
    val startMin: Int,
    val reminderMin: Int
)

object ReminderScheduler {
    private const val CH_SOUND = "class_reminders_sound"
    private const val CH_SILENT = "class_reminders_silent"
    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context) =
        context.getSharedPreferences("sked_alarms", Context.MODE_PRIVATE)

    private fun loadEntries(context: Context): List<AlarmEntry> {
        val text = prefs(context).getString("entries", null) ?: return emptyList()
        return try {
            json.decodeFromString<List<AlarmEntry>>(text)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveEntries(context: Context, entries: List<AlarmEntry>) {
        prefs(context).edit().putString("entries", json.encodeToString(entries)).apply()
    }

    // ---------- notification channels (one with your sound, one silent) ----------

    fun ensureChannels(context: Context) {
        val mgr = context.getSystemService(NotificationManager::class.java)
        val soundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.reminder_sound}")
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val loud = NotificationChannel(CH_SOUND, "Class reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Tells you before a class starts"
            setSound(soundUri, attrs)
            enableVibration(true)
        }
        val quiet = NotificationChannel(CH_SILENT, "Class reminders (no sound)", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Tells you before a class starts, without sound"
            setSound(null, null)
            enableVibration(true)
        }
        mgr.createNotificationChannels(listOf(loud, quiet))
    }

    // ---------- schedule ----------

    private fun shortOf(c: Calendar): String = when (c.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Mon"
        Calendar.TUESDAY -> "Tue"
        Calendar.WEDNESDAY -> "Wed"
        Calendar.THURSDAY -> "Thu"
        Calendar.FRIDAY -> "Fri"
        Calendar.SATURDAY -> "Sat"
        else -> "Sun"
    }

    // The next moment (after "after") when this reminder should go off
    private fun nextTrigger(e: AlarmEntry, after: Long): Long? {
        for (offset in 0..8) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, offset)
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            if (shortOf(c) != e.day) continue
            val t = c.timeInMillis + (e.startMin - e.reminderMin) * 60_000L
            if (t > after) return t
        }
        return null
    }

    private fun pendingIntent(context: Context, e: AlarmEntry): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra("id", e.id)
            .putExtra("subject", e.subject)
            .putExtra("room", e.room)
            .putExtra("day", e.day)
            .putExtra("startMin", e.startMin)
            .putExtra("reminderMin", e.reminderMin)
        return PendingIntent.getBroadcast(
            context, e.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // Set as an alarm-clock alarm: it rings on time even when the screen is off
    fun scheduleOne(context: Context, e: AlarmEntry, after: Long) {
        val time = nextTrigger(e, after) ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, e)
        val show = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(time, show), pi)
    }

    private fun cancelOne(context: Context, id: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context, id, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    // Make the phone's alarms match the class list
    fun sync(context: Context, classes: List<ClassItem>) {
        loadEntries(context).forEach { cancelOne(context, it.id) }
        val entries = classes.filter { it.reminderOn }.map {
            AlarmEntry(it.id, it.subject, it.room, it.day, it.startMin, it.reminderMin)
        }
        saveEntries(context, entries)
        val now = System.currentTimeMillis()
        entries.forEach { scheduleOne(context, it, now) }
    }

    // After the phone restarts
    fun restore(context: Context) {
        val now = System.currentTimeMillis()
        loadEntries(context).forEach { scheduleOne(context, it, now) }
    }

    // Turn the screen on for a few seconds so you can see the reminder
    @Suppress("DEPRECATION")
    private fun wakeScreen(context: Context) {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val lock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "skedaddle:reminder"
            )
            lock.acquire(5000L)
        } catch (e: Exception) {
            // ignore, the notification still shows
        }
    }

    // ---------- show the notification ----------

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, e: AlarmEntry) {
        ensureChannels(context)
        SoundSettings.load(context)
        val channel = if (SoundSettings.enabled) CH_SOUND else CH_SILENT

        val open = PendingIntent.getActivity(
            context, e.id,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val whenText = if (e.reminderMin <= 0) "Starting now" else "Starts in ${e.reminderMin} min"
        val place = if (e.room.isBlank()) "" else " · ${e.room}"
        val text = "$whenText · ${formatClassTime(e.startMin)}$place"

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(e.subject)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(120_000L)
            .setContentIntent(open)
            .build()

        val mgr = NotificationManagerCompat.from(context)
        if (mgr.areNotificationsEnabled()) {
            mgr.notify(e.id, notification)
            wakeScreen(context)
        }
    }
}

// Runs when an alarm goes off (even if the app is closed)
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val e = AlarmEntry(
            id = intent.getIntExtra("id", 0),
            subject = intent.getStringExtra("subject") ?: "Class",
            room = intent.getStringExtra("room") ?: "",
            day = intent.getStringExtra("day") ?: "Mon",
            startMin = intent.getIntExtra("startMin", 0),
            reminderMin = intent.getIntExtra("reminderMin", 10)
        )
        ReminderScheduler.showNotification(context, e)
        // Set the same reminder again for next week
        ReminderScheduler.scheduleOne(context, e, System.currentTimeMillis() + 60_000L)
    }
}

// Runs after the phone restarts, so the alarms come back
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.restore(context)
    }
}

// Put this once in MainActivity
@Composable
fun ReminderSetup() {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Ask for the notification permission once, after the first login
    LaunchedEffect(Unit) {
        ReminderScheduler.ensureChannels(context)
        ClassStore.get(-1)
        var asked = false
        snapshotFlow { ClassStore.loadGeneration }.collect { gen ->
            if (gen > 0 && !asked && Build.VERSION.SDK_INT >= 33) {
                asked = true
                val granted = ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Keep the phone's alarms the same as the class list
    LaunchedEffect(Unit) {
        ClassStore.get(-1)
        snapshotFlow { Pair(ClassStore.loadGeneration, ClassStore.classes.toList()) }
            .collect { (gen, list) ->
                if (gen > 0) ReminderScheduler.sync(context, list)
            }
    }
}