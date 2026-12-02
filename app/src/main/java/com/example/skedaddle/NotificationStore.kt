package com.example.skedaddle

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class NoteKind { SOON, ADDED }

data class AppNotification(
    val id: Int,
    val kind: NoteKind,
    val classId: Int,
    val minLeft: Int,
    val timeMs: Long,
    val read: Boolean = false
)

object NotificationStore {
    val items = mutableStateListOf<AppNotification>()
    private var nextId = 1
    private val shownSoon = mutableSetOf<String>()
    private var prefs: android.content.SharedPreferences? = null
    private var loaded = false

    private fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    // Loads the saved notifications, so they are still there after the app is closed and opened again
    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.applicationContext.getSharedPreferences("skedaddle_notifications", Context.MODE_PRIVATE)
        prefs = p
        try {
            val arr = JSONArray(p.getString("items", "[]") ?: "[]")
            val saved = mutableListOf<AppNotification>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                saved.add(
                    AppNotification(
                        id = o.getInt("id"),
                        kind = NoteKind.valueOf(o.getString("kind")),
                        classId = o.getInt("classId"),
                        minLeft = o.getInt("minLeft"),
                        timeMs = o.getLong("timeMs"),
                        read = o.getBoolean("read")
                    )
                )
            }
            items.addAll(saved)
            nextId = maxOf(nextId, (saved.maxOfOrNull { it.id } ?: 0) + 1)
            val todayKey = todayDateKey()
            p.getStringSet("soon", emptySet())?.forEach { if (it.contains("-$todayKey-")) shownSoon.add(it) }
        } catch (e: Exception) {
            // ignore, start with an empty list
        }
    }

    private fun save() {
        val p = prefs ?: return
        try {
            val arr = JSONArray()
            items.take(100).forEach { n ->
                arr.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("kind", n.kind.name)
                        .put("classId", n.classId)
                        .put("minLeft", n.minLeft)
                        .put("timeMs", n.timeMs)
                        .put("read", n.read)
                )
            }
            p.edit().putString("items", arr.toString()).putStringSet("soon", HashSet(shownSoon)).apply()
        } catch (e: Exception) {
            // ignore
        }
    }

    // Used when someone logs out
    fun clear() {
        items.clear()
        shownSoon.clear()
        save()
    }

    fun push(kind: NoteKind, classId: Int, minLeft: Int = 0) {
        items.add(
            0,
            AppNotification(nextId++, kind, classId, minLeft, System.currentTimeMillis())
        )
        save()
    }

    // Only notifications whose class still exists (and still has its reminder on, for "starting soon")
    fun visible(): List<AppNotification> = items.filter { n ->
        val c = ClassStore.get(n.classId)
        c != null && (n.kind != NoteKind.SOON || c.reminderOn)
    }

    fun hasUnread(): Boolean = visible().any { !it.read }

    fun markAllRead() {
        for (i in items.indices) {
            if (!items[i].read) items[i] = items[i].copy(read = true)
        }
        save()
    }

    fun removeFor(classId: Int, onlySoon: Boolean = false) {
        items.removeAll { it.classId == classId && (!onlySoon || it.kind == NoteKind.SOON) }
        save()
    }

    fun messageFor(n: AppNotification): String {
        val c = ClassStore.get(n.classId) ?: return ""
        return when (n.kind) {
            NoteKind.ADDED -> "${c.subject} was added"
            NoteKind.SOON ->
                if (n.minLeft <= 0) "${c.subject} is starting now"
                else "${c.subject} starts in ${n.minLeft} min"
        }
    }

    fun checkStartingSoon() {
        val today = todayShort()
        val now = nowMinutes()
        val cal = Calendar.getInstance()
        val dateKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        ClassStore.forDay(today).forEach { c ->
            if (!c.reminderOn) return@forEach
            val left = c.startMin - now
            if (left in 0..c.reminderMin) {
                val key = "${c.id}-$dateKey-${c.startMin}"
                if (shownSoon.add(key)) push(NoteKind.SOON, c.id, left)
            }
        }
    }
}

@Composable
fun NotificationTracker() {
    val context = LocalContext.current

    // Load the classes when someone logs in, clear them when they log out
    LaunchedEffect(Unit) {
        ClassStore.init(context)
        NotificationStore.init(context)
        try {
            var loadedFor: String? = null
            Supa.client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val uid = status.session.user?.id
                        if (uid != null && uid != loadedFor) {
                            loadedFor = uid
                            ClassStore.load()
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        if (loadedFor != null) {
                            loadedFor = null
                            ClassStore.clearLocal()
                            NotificationStore.clear()
                        }
                    }
                    else -> {}
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore, never close the app because of this
        }
    }

    LaunchedEffect(Unit) {
        try {
            // Start ClassStore normally first (it can't be created inside snapshotFlow)
            ClassStore.get(-1)

            var previous: Map<Int, ClassItem>? = null
            var lastGen = -1
            snapshotFlow { Pair(ClassStore.loadGeneration, ClassStore.byDay().toList()) }
                .collect { (gen, list) ->
                    val now = list.associateBy { it.id }
                    if (gen != lastGen) {
                        // The whole list was loaded or cleared: no "was added" notifications
                        lastGen = gen
                        previous = now
                        return@collect
                    }
                    val prev = previous
                    if (prev != null) {
                        now.values.forEach { item ->
                            val old = prev[item.id]
                            if (old == null) {
                                NotificationStore.push(NoteKind.ADDED, item.id)
                            } else if (old.reminderOn && !item.reminderOn) {
                                NotificationStore.removeFor(item.id, onlySoon = true)
                            }
                        }
                        prev.keys.forEach { id ->
                            if (!now.containsKey(id)) NotificationStore.removeFor(id)
                        }
                    }
                    previous = now
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore, never close the app because of notifications
        }
    }
    LaunchedEffect(Unit) {
        try {
            while (true) {
                NotificationStore.checkStartingSoon()
                delay(20_000)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore
        }
    }
}