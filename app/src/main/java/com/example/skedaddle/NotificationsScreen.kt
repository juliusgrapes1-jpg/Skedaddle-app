package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val NotePurple = Color(0xFF7C5CE0)

private val noteTabs = listOf("all" to "All", "soon" to "Starting soon", "added" to "Added")

private fun matchesTab(n: AppNotification, tab: String): Boolean = when (tab) {
    "soon" -> n.kind == NoteKind.SOON
    "added" -> n.kind == NoteKind.ADDED
    else -> true
}

private fun dayKey(ms: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
}

// Heading for a group, for example "Today" and "Wed, Dec 2"
private fun dayHeading(ms: Long): Pair<String, String> {
    val key = dayKey(ms)
    val today = dayKey(System.currentTimeMillis())
    val yesterday = dayKey(System.currentTimeMillis() - 24L * 60 * 60 * 1000)
    val date = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(ms))
    return when (key) {
        today -> "Today" to date
        yesterday -> "Yesterday" to date
        else -> date to ""
    }
}

// The time the notification arrived, split in two lines (10:18 and AM)
private fun arrivalTime(ms: Long): Pair<String, String> {
    val d = Date(ms)
    return SimpleDateFormat("h:mm", Locale.getDefault()).format(d) to
            SimpleDateFormat("a", Locale.getDefault()).format(d)
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {},
    onClassClick: (Int) -> Unit = {}
) {
    val c = SkedTheme.colors
    var tab by remember { mutableStateOf("all") }
    val all = NotificationStore.visible()
    val shown = all.filter { matchesTab(it, tab) }
    val anyUnread = all.any { !it.read }

    // When you leave this screen, everything counts as read (it stays in the list, just not highlighted)
    DisposableEffect(Unit) {
        onDispose { NotificationStore.markAllRead() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .skedBackdrop()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        // Top bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.track)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = c.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Notifications",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (anyUnread) {
                Text(
                    "Mark all read",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkedBlue,
                    modifier = Modifier
                        .clickable { NotificationStore.markAllRead() }
                        .padding(vertical = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Tabs with an underline and unread badges
        Row(modifier = Modifier.fillMaxWidth()) {
            noteTabs.forEach { (key, label) ->
                val on = tab == key
                val unread = all.count { matchesTab(it, key) && !it.read }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { tab = key },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                            color = if (on) SkedBlue else c.textSecondary
                        )
                        if (unread > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                unread.toString(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier
                                    .background(
                                        if (on) SkedBlue else c.textSecondary,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (on) SkedBlue else Color.Transparent)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Spacer(Modifier.height(14.dp))

        if (shown.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(c.track),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (all.isEmpty()) "You're all caught up" else "Nothing here yet",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary
                    )
                    if (all.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Class reminders and new classes will show up here.",
                            fontSize = 13.sp,
                            color = c.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            }
        } else {
            val groups = shown.groupBy { dayKey(it.timeMs) }.values.toList()
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                groups.forEach { group ->
                    val heading = dayHeading(group.first().timeMs)
                    Row(
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            heading.first,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.textPrimary
                        )
                        if (heading.second.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(heading.second, fontSize = 12.sp, color = c.textSecondary)
                        }
                    }
                    group.forEachIndexed { index, note ->
                        NoteRow(
                            note = note,
                            isLast = index == group.lastIndex,
                            onClick = { onClassClick(note.classId) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun NoteRow(note: AppNotification, isLast: Boolean, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val cls = ClassStore.get(note.classId) ?: return
    val isSoon = note.kind == NoteKind.SOON
    val unread = !note.read

    // Colors: blue for "starting soon", purple for "class added"
    val accent = if (isSoon) SkedBlue else NotePurple
    val softBg = if (isSoon) c.accentSoft else SkedTints.purpleSoft
    val softFg = if (isSoon) c.accentText else SkedTints.purpleText

    val icon: ImageVector = if (isSoon) Icons.Filled.Notifications else Icons.Filled.Add
    val title = if (isSoon) "Class starting soon" else "Class added"

    val tileBg = if (unread) accent else softBg
    val tileFg = if (unread) Color.White else softFg

    val isToday = cls.day == todayShort()
    val chip = when {
        isSoon && note.minLeft <= 0 -> "Now"
        isSoon -> "In ${note.minLeft} min"
        isToday -> "Today"
        else -> "Upcoming · ${dayLabel(cls.day)}"
    }

    val meta = "${formatClassTime(cls.startMin)} – ${formatClassTime(cls.endMin)}" +
            if (cls.room.isNotBlank()) " · ${cls.room}" else ""

    val arrival = arrivalTime(note.timeMs)
    val shape = RoundedCornerShape(16.dp)

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Arrival time on the left
        Column(
            modifier = Modifier.width(44.dp).padding(top = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                arrival.first,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (unread) c.textPrimary else c.textSecondary
            )
            Text(arrival.second, fontSize = 10.sp, color = c.textSecondary)
        }

        // Dot and line
        Column(
            modifier = Modifier.width(22.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (unread) accent else c.border)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(c.track)
                )
            }
        }

        // Card
        Box(modifier = Modifier.weight(1f).padding(bottom = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.card)
                    .border(if (unread) 1.5.dp else 1.dp, if (unread) accent else c.border, shape)
                    .clickable(onClick = onClick)
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(tileBg, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tileFg, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        NotificationStore.messageFor(note),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            chip,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = softFg,
                            modifier = Modifier
                                .background(softBg, RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            meta,
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}