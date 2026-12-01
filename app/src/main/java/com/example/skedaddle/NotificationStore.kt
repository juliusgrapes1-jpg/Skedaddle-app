package com.example.skedaddle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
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

    fun push(kind: NoteKind, classId: Int, minLeft: Int = 0) {
        items.add(
            0,
            AppNotification(nextId++, kind, classId, minLeft, System.currentTimeMillis())
        )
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
    }

    fun removeFor(classId: Int, onlySoon: Boolean = false) {
        items.removeAll { it.classId == classId && (!onlySoon || it.kind == NoteKind.SOON) }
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
                            NotificationStore.items.clear()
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