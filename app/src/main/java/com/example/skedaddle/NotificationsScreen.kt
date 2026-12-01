package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val noteTabs = listOf("all" to "All", "soon" to "Starting soon", "added" to "Added")

private fun matchesTab(n: AppNotification, tab: String): Boolean = when (tab) {
    "soon" -> n.kind == NoteKind.SOON
    "added" -> n.kind == NoteKind.ADDED
    else -> true
}

private fun timeAgo(ms: Long): String {
    val mins = ((System.currentTimeMillis() - ms) / 60000).toInt()
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "$mins min ago"
        mins < 1440 -> {
            val h = mins / 60
            if (h == 1) "1 hr ago" else "$h hrs ago"
        }
        mins < 2880 -> "Yesterday"
        else -> "${mins / 1440} days ago"
    }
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

    // When you leave this screen, everything counts as read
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
                    color = c.accentText,
                    modifier = Modifier
                        .clickable { NotificationStore.markAllRead() }
                        .padding(vertical = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // Tabs
        val tabShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.card, tabShape)
                .border(1.dp, c.border, tabShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            noteTabs.forEach { (key, label) ->
                val on = tab == key
                val unread = all.count { matchesTab(it, key) && !it.read }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) SkedBlue else Color.Transparent)
                        .clickable { tab = key }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label + if (unread > 0) "  $unread" else "",
                        fontSize = 13.sp,
                        maxLines = 1,
                        fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                        color = if (on) Color.White else c.textSecondary
                    )
                }
            }
        }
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
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                shown.forEach { NoteCard(it) { onClassClick(it.classId) } }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun NoteCard(note: AppNotification, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val cls = ClassStore.get(note.classId) ?: return

    val icon: ImageVector
    val tileBg: Color
    val tileFg: Color
    val title: String
    if (note.kind == NoteKind.SOON) {
        icon = Icons.Filled.Notifications; tileBg = c.amberSoft; tileFg = c.amberText
        title = "Class starting soon"
    } else {
        icon = Icons.Filled.Add; tileBg = SkedTints.greenSoft; tileFg = SkedTints.greenText
        title = "Class added"
    }

    val isToday = cls.day == todayShort()
    val tag = if (isToday) "Today" else "Upcoming · ${dayLabel(cls.day)}"
    val tagBg = if (isToday) SkedBlue else SkedTints.purpleSoft
    val tagFg = if (isToday) Color.White else SkedTints.purpleText
    val meta = "${formatClassTime(cls.startMin)} – ${formatClassTime(cls.endMin)}" +
            if (cls.room.isNotBlank()) " · ${cls.room}" else ""

    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .then(
                if (note.read) Modifier.background(c.card).border(1.dp, c.border, shape)
                else Modifier.background(c.accentSoft)
            )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
                if (!note.read) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SkedBlue))
                }
            }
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
                    tag,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = tagFg,
                    modifier = Modifier
                        .background(tagBg, RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(meta, fontSize = 12.sp, color = c.textSecondary, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Text(timeAgo(note.timeMs), fontSize = 11.sp, color = c.textSecondary)
        }
    }
}