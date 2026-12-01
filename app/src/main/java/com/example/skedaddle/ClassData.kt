package com.example.skedaddle

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar

data class ClassItem(
    val id: Int,
    val subject: String,
    val code: String,
    val type: String,
    val instructor: String,
    val room: String,
    val startMin: Int,
    val endMin: Int,
    val day: String,
    val reminderOn: Boolean = true,
    val reminderMin: Int = 10
)

// A class as it is stored in the database (with its id)
@Serializable
internal data class ClassRow(
    val id: Long,
    val subject: String,
    val code: String,
    val type: String,
    val instructor: String,
    val room: String,
    @SerialName("start_min") val startMin: Int,
    @SerialName("end_min") val endMin: Int,
    val day: String,
    @SerialName("reminder_on") val reminderOn: Boolean,
    @SerialName("reminder_min") val reminderMin: Int
)

// A class we send to the database (the database makes the id)
@Serializable
internal data class ClassWrite(
    val subject: String,
    val code: String,
    val type: String,
    val instructor: String,
    val room: String,
    @SerialName("start_min") val startMin: Int,
    @SerialName("end_min") val endMin: Int,
    val day: String,
    @SerialName("reminder_on") val reminderOn: Boolean,
    @SerialName("reminder_min") val reminderMin: Int
)

private fun ClassItem.toWrite() = ClassWrite(
    subject, code, type, instructor, room, startMin, endMin, day, reminderOn, reminderMin
)

private fun ClassItem.toRow() = ClassRow(
    id.toLong(), subject, code, type, instructor, room, startMin, endMin, day, reminderOn, reminderMin
)

private fun ClassRow.toItem() = ClassItem(
    id.toInt(), subject, code, type, instructor, room, startMin, endMin, day, reminderOn, reminderMin
)

object ClassStore {

    val classes = mutableStateListOf<ClassItem>()

    // Goes up each time the whole list is replaced (login / logout / load)
    var loadGeneration by mutableStateOf(0)
        private set

    private const val TEMP_START = 1_000_000
    private var nextTempId = TEMP_START
    private var appContext: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val json = Json { ignoreUnknownKeys = true }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    // ---------- phone copy ----------

    private fun prefs() = appContext?.getSharedPreferences("sked_classes", Context.MODE_PRIVATE)

    private fun userId(): String? = Supa.client.auth.currentUserOrNull()?.id

    private fun saveCache() {
        val uid = userId() ?: return
        val rows = classes.map { it.toRow() }
        prefs()?.edit()?.putString("list_$uid", json.encodeToString(rows))?.apply()
    }

    private fun isDirty(): Boolean {
        val uid = userId() ?: return false
        return prefs()?.getBoolean("dirty_$uid", false) == true
    }

    private fun setDirty(value: Boolean) {
        val uid = userId() ?: return
        prefs()?.edit()?.putBoolean("dirty_$uid", value)?.apply()
    }

    // ---------- load / clear ----------

    fun load() {
        val uid = userId() ?: return

        // 1. Show the copy saved on the phone right away
        classes.clear()
        val cached = prefs()?.getString("list_$uid", null)
        if (cached != null) {
            try {
                classes.addAll(json.decodeFromString<List<ClassRow>>(cached).map { it.toItem() })
            } catch (e: Exception) {
                // bad copy, ignore it
            }
        }
        loadGeneration++

        // 2. Then ask Supabase for the real list
        scope.launch {
            try {
                if (isDirty()) pushAll()
                val rows = Supa.client.from("classes").select().decodeList<ClassRow>()
                classes.clear()
                classes.addAll(rows.map { it.toItem() })
                saveCache()
                loadGeneration++
            } catch (e: Exception) {
                // offline: keep the copy on the phone
            }
        }
    }

    fun clearLocal() {
        classes.clear()
        loadGeneration++
    }

    // Used after being offline: make Supabase match the phone copy
    private suspend fun pushAll() {
        Supa.client.from("classes").delete { filter { neq("id", 0) } }
        val writes = classes.map { it.toWrite() }
        if (writes.isNotEmpty()) Supa.client.from("classes").insert(writes)
        setDirty(false)
    }

    // ---------- add / update / delete ----------

    fun get(id: Int): ClassItem? = classes.firstOrNull { it.id == id }

    fun add(item: ClassItem) {
        val temp = nextTempId++
        classes.add(item.copy(id = temp))
        saveCache()
        scope.launch {
            try {
                if (isDirty()) return@launch
                val saved = Supa.client.from("classes")
                    .insert(item.toWrite()) { select() }
                    .decodeSingle<ClassRow>()
                val i = classes.indexOfFirst { it.id == temp }
                if (i >= 0) classes[i] = classes[i].copy(id = saved.id.toInt())
                saveCache()
            } catch (e: Exception) {
                setDirty(true)
            }
        }
    }

    fun update(item: ClassItem) {
        val index = classes.indexOfFirst { it.id == item.id }
        if (index >= 0) classes[index] = item
        saveCache()
        scope.launch {
            try {
                if (item.id >= TEMP_START || isDirty()) {
                    setDirty(true)
                    return@launch
                }
                Supa.client.from("classes").update(item.toWrite()) {
                    filter { eq("id", item.id) }
                }
            } catch (e: Exception) {
                setDirty(true)
            }
        }
    }

    fun delete(id: Int) {
        classes.removeAll { it.id == id }
        saveCache()
        scope.launch {
            try {
                if (id >= TEMP_START || isDirty()) {
                    setDirty(true)
                    return@launch
                }
                Supa.client.from("classes").delete {
                    filter { eq("id", id) }
                }
            } catch (e: Exception) {
                setDirty(true)
            }
        }
    }

    fun setReminderOn(id: Int, on: Boolean) {
        get(id)?.let { update(it.copy(reminderOn = on)) }
    }

    fun setReminderTime(id: Int, minutes: Int) {
        get(id)?.let { update(it.copy(reminderMin = minutes)) }
    }

    fun forDay(day: String): List<ClassItem> =
        classes.filter { it.day == day }.sortedBy { it.startMin }

    // Every class, nearest day first (used by the Reminders page)
    fun byDay(): List<ClassItem> =
        classes.sortedWith(compareBy<ClassItem>({ daysFromToday(it.day) }, { it.startMin }))

    // Classes still to come, nearest first (used by the Dashboard)
    fun upcoming(): List<ClassItem> =
        byDay().filter { !(daysFromToday(it.day) == 0 && it.endMin <= nowMinutes()) }

    fun reminderCount(): Int = classes.count { it.reminderOn }

    fun daysWithClass(): Int = classes.map { it.day }.distinct().size
}

val weekOrder = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun fullDayName(short: String): String = when (short) {
    "Mon" -> "Monday"
    "Tue" -> "Tuesday"
    "Wed" -> "Wednesday"
    "Thu" -> "Thursday"
    "Fri" -> "Friday"
    "Sat" -> "Saturday"
    "Sun" -> "Sunday"
    else -> short
}

fun todayShort(): String = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> "Mon"
    Calendar.TUESDAY -> "Tue"
    Calendar.WEDNESDAY -> "Wed"
    Calendar.THURSDAY -> "Thu"
    Calendar.FRIDAY -> "Fri"
    Calendar.SATURDAY -> "Sat"
    else -> "Sun"
}

fun nowMinutes(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

fun daysFromToday(day: String): Int {
    val t = weekOrder.indexOf(todayShort())
    val d = weekOrder.indexOf(day)
    return (d - t + 7) % 7
}

fun dayLabel(day: String): String = when (daysFromToday(day)) {
    0 -> "Today"
    1 -> "Tomorrow"
    else -> fullDayName(day)
}

fun formatClassTime(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    val ampm = if (h < 12) "AM" else "PM"
    return "%d:%02d %s".format(h12, m, ampm)
}

fun ClassItem.placeLine(): String =
    listOf(room, instructor).filter { it.isNotBlank() }.joinToString(" · ")