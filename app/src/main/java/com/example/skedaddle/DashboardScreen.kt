package com.example.skedaddle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Solid card colors for classes. Each class takes the next color, then it starts over.
class ClassTone(val dot: Color, val soft: Color, val border: Color, val text: Color)

private val classTones = listOf(
    ClassTone(Color(0xFF2563EB), Color(0xFFCFDDFB), Color(0xFF8FB0F3), Color(0xFF1E3FA8)), // Blue
    ClassTone(Color(0xFF7C5CE0), Color(0xFFDCD2FA), Color(0xFFAD97EE), Color(0xFF43299E)), // Purple
    ClassTone(Color(0xFF4F5BD5), Color(0xFFD3D8FA), Color(0xFF98A3EE), Color(0xFF2B3494)), // Indigo
    ClassTone(Color(0xFFD6478A), Color(0xFFF8D5E6), Color(0xFFEBA0C4), Color(0xFF8E2458)), // Pink
    ClassTone(Color(0xFF0EA5D9), Color(0xFFCDEBF7), Color(0xFF86C7E6), Color(0xFF0F5A80)), // Sky
    ClassTone(Color(0xFFE5654A), Color(0xFFFAD9D0), Color(0xFFEFA593), Color(0xFF8A2F1B))  // Coral
)

fun classTone(item: ClassItem): ClassTone {
    val index = ClassStore.classes.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
    return classTones[index % classTones.size]
}

private fun durationLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> if (h == 1) "1 hr" else "$h hrs"
        else -> "$h hr $m min"
    }
}

@Composable
fun DashboardScreen(
    onNotifications: () -> Unit = {},
    onSettings: () -> Unit = {},
    onSchedule: () -> Unit = {},
    onAddClass: () -> Unit = {},
    onReminders: () -> Unit = {},
    onProfile: () -> Unit = {},
    onClassClick: (Int) -> Unit = {}
) {
    val c = SkedTheme.colors
    val name = Session.userName.ifBlank { "Student" }

    // The hero card shows today, or the next day that still has a class
    val today = todayShort()
    val shownDay = weekOrder
        .sortedBy { daysFromToday(it) }
        .firstOrNull { d ->
            ClassStore.forDay(d).any { d != today || it.endMin > nowMinutes() }
        }
    val dayClasses = if (shownDay == null) emptyList() else ClassStore.forDay(shownDay)
    val upNext = dayClasses.firstOrNull { shownDay != today || it.endMin > nowMinutes() }

    val allUpcoming = ClassStore.upcoming()
    val groups = allUpcoming.take(4).groupBy { it.day }
    val reminders = allUpcoming.filter { it.reminderOn }.take(2)

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(size = 44.dp, textSize = 15.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Welcome back", fontSize = 12.sp, color = c.textSecondary)
                    Text(name, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.textPrimary, maxLines = 1)
                }
                CircleButton(onClick = onNotifications) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = c.textPrimary, modifier = Modifier.size(20.dp))
                    if (NotificationStore.hasUnread()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 10.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .border(2.dp, c.card, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                CircleButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = c.textPrimary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Hero card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2F6BF0), Color(0xFF7458F0))))
                    .clickable(enabled = upNext != null) { upNext?.let { onClassClick(it.id) } }
                    .padding(16.dp)
            ) {
                if (upNext == null) {
                    Text("No classes yet", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap Add Class to create your first class.", fontSize = 13.sp, color = Color(0xFFEAF0FF))
                } else {
                    Row {
                        Text(
                            "Up next",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1D4FC4),
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            dayLabel(shownDay ?: today),
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        upNext.subject,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClockIcon(Color.White, Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "${formatClassTime(upNext.startMin)} – ${formatClassTime(upNext.endMin)}",
                            fontSize = 13.sp,
                            color = Color(0xFFEAF0FF)
                        )
                        if (upNext.room.isNotBlank()) {
                            Spacer(Modifier.width(14.dp))
                            Text("📍 ${upNext.room}", fontSize = 13.sp, color = Color(0xFFEAF0FF))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat(
                            "Classes",
                            "${dayClasses.size} " + if (shownDay == today) "today" else "on ${fullDayName(shownDay ?: today)}",
                            Modifier.weight(1f)
                        )
                        HeroStat(
                            "Reminder",
                            if (upNext.reminderOn) reminderLabel(upNext.reminderMin) else "Off",
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            // Upcoming classes
            Spacer(Modifier.height(22.dp))
            SectionHeader("Upcoming classes", onViewAll = onSchedule)

            if (groups.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("No upcoming classes. Tap Add Class to start.", fontSize = 13.sp, color = c.textSecondary)
            } else {
                groups.entries.forEachIndexed { groupIndex, entry ->
                    val day = entry.key
                    val items = entry.value
                    val total = allUpcoming.count { it.day == day }

                    Spacer(Modifier.height(if (groupIndex == 0) 12.dp else 14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.card, RoundedCornerShape(10.dp))
                            .border(1.dp, c.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dayLabel(day), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
                        Text(
                            if (total == 1) "1 class" else "$total classes",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    items.forEachIndexed { i, item ->
                        TimelineRow(
                            item = item,
                            isFirst = i == 0,
                            isLast = i == items.lastIndex,
                            onClick = { onClassClick(item.id) }
                        )
                    }
                }
            }

            // Reminders
            Spacer(Modifier.height(22.dp))
            SectionHeader("Reminders", onViewAll = onReminders)
            Spacer(Modifier.height(10.dp))
            if (reminders.isEmpty()) {
                Text("No reminders turned on.", fontSize = 13.sp, color = c.textSecondary)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    reminders.forEach { item ->
                        ReminderTile(item, Modifier.weight(1f)) { onClassClick(item.id) }
                    }
                    if (reminders.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(20.dp))
        }

        SkedBottomBar(
            selected = "home",
            onSchedule = onSchedule,
            onAddClass = onAddClass,
            onReminders = onReminders,
            onProfile = onProfile
        )
    }
}

@Composable
fun ClockIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val w = s * 0.09f
        drawCircle(color = tint, radius = s / 2 - w, style = Stroke(width = w))
        drawLine(tint, center, Offset(center.x, center.y - s * 0.25f), strokeWidth = w, cap = StrokeCap.Round)
        drawLine(tint, center, Offset(center.x + s * 0.18f, center.y + s * 0.10f), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
private fun CircleButton(onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val c = SkedTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(c.card)
            .border(1.dp, c.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 11.sp, color = Color(0xFFDCE7FF))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}

@Composable
private fun SectionHeader(title: String, onViewAll: () -> Unit = {}) {
    val c = SkedTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
        Text(
            "View all",
            fontSize = 13.sp,
            color = c.accentText,
            modifier = Modifier.clickable(onClick = onViewAll).padding(vertical = 6.dp)
        )
    }
}

@Composable
private fun TimelineRow(
    item: ClassItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val c = SkedTheme.colors
    val tone = classTone(item)
    val time = formatClassTime(item.startMin)
    val lineColor = tone.dot.copy(alpha = 0.35f)
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // Time
        Column(
            modifier = Modifier.width(40.dp).padding(top = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(time.substringBeforeLast(" "), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Text(time.substringAfterLast(" "), fontSize = 11.sp, color = c.textSecondary)
        }
        Spacer(Modifier.width(10.dp))

        // Line + dot
        Box(modifier = Modifier.width(12.dp).fillMaxHeight()) {
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(2.dp)
                        .height(20.dp)
                        .background(lineColor)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(lineColor)
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(tone.dot)
                    .border(2.dp, c.backgroundMid, CircleShape)
            )
        }
        Spacer(Modifier.width(10.dp))

        // Card
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 4.dp else 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tone.soft)
                    .border(1.5.dp, tone.border, RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    item.subject,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = tone.text
                )
                if (item.placeLine().isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.placeLine(), fontSize = 12.sp, color = Color(0xFF4A5078))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${item.type} · ${durationLabel(item.endMin - item.startMin)}",
                    fontSize = 11.sp,
                    color = tone.text,
                    modifier = Modifier
                        .background(Color.White, RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ReminderTile(item: ClassItem, modifier: Modifier, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .background(c.card, shape)
            .border(1.dp, c.border, shape)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(c.amberSoft, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = c.amberText, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            item.subject,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text("${item.day} · ${reminderLabel(item.reminderMin)}", fontSize = 12.sp, color = c.textSecondary)
    }
}

@Composable
fun SkedBottomBar(
    selected: String = "home",
    onHome: () -> Unit = {},
    onSchedule: () -> Unit = {},
    onAddClass: () -> Unit = {},
    onReminders: () -> Unit = {},
    onProfile: () -> Unit = {}
) {
    val c = SkedTheme.colors
    Column(modifier = Modifier.background(c.bottomBar)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            NavItem("Home", selected == "home", onHome, Modifier.weight(1f)) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = it, modifier = Modifier.size(22.dp))
            }
            NavItem("Schedule", selected == "schedule", onSchedule, Modifier.weight(1f)) {
                Icon(Icons.Filled.DateRange, contentDescription = null, tint = it, modifier = Modifier.size(22.dp))
            }
            Column(
                modifier = Modifier.weight(1f).clickable(onClick = onAddClass),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .offset(y = (-8).dp)
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(SkedBlue)
                        .border(4.dp, c.backgroundBottom, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Class", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Text("Add Class", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.accentText)
            }
            NavItem("Reminder", selected == "reminders", onReminders, Modifier.weight(1f)) {
                ClockIcon(it, Modifier.size(22.dp))
            }
            NavItem("Profile", selected == "profile", onProfile, Modifier.weight(1f)) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = it, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val c = SkedTheme.colors
    val tint = if (selected) c.accentText else c.textSecondary
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) c.accentSoft else Color.Transparent),
            contentAlignment = Alignment.Center
        ) { icon(tint) }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 11.sp,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}