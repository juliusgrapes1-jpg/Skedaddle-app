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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RemindersScreen(
    onBack: () -> Unit,
    onHome: () -> Unit = {},
    onSchedule: () -> Unit = {},
    onAddClass: () -> Unit = {},
    onProfile: () -> Unit = {},
    onClassClick: (Int) -> Unit = {}
) {
    val c = SkedTheme.colors
    var filter by remember { mutableStateOf("All") }

    val everyClass = ClassStore.byDay()
    val todayCount = everyClass.count { daysFromToday(it.day) == 0 }
    val counts = mapOf(
        "All" to everyClass.size,
        "Today" to todayCount,
        "Upcoming" to everyClass.size - todayCount
    )

    val shown = everyClass.filter {
        filter == "All" ||
                (filter == "Today" && daysFromToday(it.day) == 0) ||
                (filter == "Upcoming" && daysFromToday(it.day) != 0)
    }
    val groups = shown.groupBy { it.day }

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text("Reminders", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            }

            Spacer(Modifier.height(10.dp))
            // Tabs with an underline and a count badge
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("All", "Today", "Upcoming").forEach { name ->
                    ReminderTab(
                        label = name,
                        count = counts[name] ?: 0,
                        selected = filter == name,
                        modifier = Modifier.weight(1f)
                    ) { filter = name }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.border))

            if (shown.isEmpty()) {
                Spacer(Modifier.height(40.dp))
                Text(
                    "No classes here yet. Tap Add Class to create one.",
                    fontSize = 14.sp,
                    color = c.textSecondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            groups.forEach { (day, inGroup) ->
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dayLabel(day), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                    Text(
                        "${inGroup.size} class" + if (inGroup.size == 1) "" else "es",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                }
                inGroup.forEach { item ->
                    Spacer(Modifier.height(10.dp))
                    ReminderRow(
                        item = item,
                        onToggle = { checked -> ClassStore.setReminderOn(item.id, checked) },
                        onClick = { onClassClick(item.id) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        SkedBottomBar(
            selected = "reminders",
            onHome = onHome,
            onSchedule = onSchedule,
            onAddClass = onAddClass,
            onReminders = {},
            onProfile = onProfile
        )
    }
}

@Composable
private fun ReminderTab(
    label: String,
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SkedTheme.colors
    Column(
        modifier = modifier.clickable(onClick = onClick),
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
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) SkedBlue else c.textSecondary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                count.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) Color.White else c.card,
                modifier = Modifier
                    .background(
                        if (selected) SkedBlue else c.textSecondary,
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) SkedBlue else Color.Transparent)
        )
    }
}

@Composable
private fun ReminderRow(item: ClassItem, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.reminderOn) 1f else 0.5f)
            .background(c.card, shape)
            .border(1.dp, c.border, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(c.accentSoft, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Notifications,
                contentDescription = null,
                tint = c.accentText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.subject, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text(
                "${formatClassTime(item.startMin)} – ${formatClassTime(item.endMin)}",
                fontSize = 13.sp,
                color = c.textSecondary
            )
            if (item.reminderOn) {
                Text("Notify ${reminderLabel(item.reminderMin)}", fontSize = 12.sp, color = c.accentText)
            } else {
                Text("Reminder off", fontSize = 12.sp, color = c.textSecondary)
            }
        }
        Switch(
            checked = item.reminderOn,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedTrackColor = SkedBlue,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = c.border,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}