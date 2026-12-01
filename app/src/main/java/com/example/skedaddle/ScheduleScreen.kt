package com.example.skedaddle

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private fun thisWeekDates(): List<Int> {
    val cal = Calendar.getInstance()
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val back = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
    cal.add(Calendar.DAY_OF_MONTH, back)
    return (0..6).map {
        val d = cal.get(Calendar.DAY_OF_MONTH)
        cal.add(Calendar.DAY_OF_MONTH, 1)
        d
    }
}

@Composable
fun ScheduleScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onAddClass: () -> Unit,
    onReminders: () -> Unit,
    onProfile: () -> Unit,
    onClassClick: (Int) -> Unit
) {
    val c = SkedTheme.colors
    val dates = remember { thisWeekDates() }
    val monthName = remember {
        java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault()).format(java.util.Date())
    }
    var selected by remember { mutableIntStateOf(weekOrder.indexOf(todayShort())) }
    var weekly by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top row
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Schedule",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .background(c.track, RoundedCornerShape(12.dp))
                        .padding(3.dp)
                ) {
                    ToggleChip("Daily", !weekly) { weekly = false }
                    ToggleChip("Weekly", weekly) { weekly = true }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(monthName, fontSize = 16.sp, fontWeight = FontWeight.Medium)

            Spacer(Modifier.height(14.dp))

            // Week strip
            Row(modifier = Modifier.fillMaxWidth()) {
                weekOrder.forEachIndexed { index, short ->
                    val isSelected = index == selected
                    val hasClass = ClassStore.forDay(short).isNotEmpty()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selected = index },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(short, fontSize = 12.sp, color = c.textSecondary)
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 48.dp)
                                .background(
                                    if (isSelected) SkedBlue else c.card.copy(alpha = 0.7f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                dates[index].toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White else c.textPrimary
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(
                                    if (hasClass) SkedBlue else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            if (weekly) {
                if (ClassStore.classes.isEmpty()) {
                    EmptyText("No classes yet. Tap Add Class to create one.")
                }
                weekOrder.forEach { short ->
                    val list = ClassStore.forDay(short)
                    if (list.isNotEmpty()) {
                        DayHeader(short, list.size)
                        list.forEachIndexed { i, item ->
                            ScheduleCard(item, i) { onClassClick(item.id) }
                            Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            } else {
                val short = weekOrder[selected]
                val list = ClassStore.forDay(short)
                DayHeader(short, list.size)
                if (list.isEmpty()) {
                    EmptyText("No classes on this day.")
                } else {
                    list.forEachIndexed { i, item ->
                        ScheduleCard(item, i) { onClassClick(item.id) }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        SkedBottomBar(
            selected = "schedule",
            onHome = onHome,
            onSchedule = {},
            onAddClass = onAddClass,
            onReminders = onReminders,
            onProfile = onProfile
        )
    }
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text,
        color = SkedTheme.colors.textSecondary,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
    )
}

@Composable
private fun ToggleChip(text: String, active: Boolean, onClick: () -> Unit) {
    val c = SkedTheme.colors
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
        color = if (active) c.textPrimary else c.textSecondary,
        modifier = Modifier
            .background(
                if (active) c.card else Color.Transparent,
                RoundedCornerShape(9.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun DayHeader(short: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(fullDayName(short), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Text(
            if (count == 1) "1 class" else "$count classes",
            fontSize = 12.sp,
            color = SkedTheme.colors.textSecondary
        )
    }
}

@Composable
private fun ScheduleCard(item: ClassItem, index: Int, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val boxColor = if (index % 2 == 0) c.accentSoft else SkedTints.purpleSoft
    val textColor = if (index % 2 == 0) c.accentText else SkedTints.purpleText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .background(c.card, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .background(boxColor, RoundedCornerShape(12.dp))
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(formatClassTime(item.startMin), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textColor)
            Text(formatClassTime(item.endMin), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textColor)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.subject, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
            Spacer(Modifier.height(3.dp))
            Text(item.placeLine(), fontSize = 12.sp, color = c.textSecondary)
        }
        Text("›", fontSize = 22.sp, color = c.textSecondary)
    }
}