package com.example.skedaddle

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext

// The sound stops after this many milliseconds (the file is 25 seconds long)
private const val SOUND_MS = 6000L

// Reminder sound On/Off, remembered after the app closes
object SoundSettings {
    var enabled by mutableStateOf(true)
        private set

    private var loaded = false

    private fun prefs(context: Context) =
        context.getSharedPreferences("sked_sound", Context.MODE_PRIVATE)

    fun load(context: Context) {
        if (!loaded) {
            enabled = prefs(context).getBoolean("enabled", true)
            loaded = true
        }
    }

    fun set(context: Context, value: Boolean) {
        enabled = value
        loaded = true
        prefs(context).edit().putBoolean("enabled", value).apply()
    }
}

private fun playReminderSound(context: Context) {
    try {
        val player = MediaPlayer.create(context, R.raw.reminder_sound) ?: return
        player.setOnCompletionListener { it.release() }
        player.start()
        Handler(Looper.getMainLooper()).postDelayed({
            try { if (player.isPlaying) player.stop() } catch (e: Exception) { }
            try { player.release() } catch (e: Exception) { }
        }, SOUND_MS)
    } catch (e: Exception) {
    }
}

// Plays the sound whenever a new "Starting soon" notification appears
@Composable
fun ReminderSound() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        SoundSettings.load(context)
        val warmUp = NotificationStore.items.size
        var known: Set<Any> = emptySet()
        snapshotFlow {
            NotificationStore.items.filter { it.kind == NoteKind.SOON }.map { it.id }
        }.collect { ids ->
            if (SoundSettings.enabled && ids.any { it !in known }) {
                playReminderSound(context)
            }
            known = ids.toSet()
        }
    }
}