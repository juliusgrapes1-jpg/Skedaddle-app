package com.example.skedaddle

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private fun schedWeekDates(offset: Int): List<Calendar> {
    val start = Calendar.getInstance()
    val dow = start.get(Calendar.DAY_OF_WEEK)
    val back = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
    start.add(Calendar.DAY_OF_MONTH, back + offset * 7)
    return (0..6).map {
        (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, it) }
    }
}

private fun schedDateText(cal: Calendar, pattern: String): String =
    java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(cal.time)

private fun schedDurText(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "${m}m"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

private fun schedDayMinutes(day: String): Int =
    ClassStore.forDay(day).sumOf { (it.endMin - it.startMin).coerceAtLeast(0) }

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
    val todayIndex = remember { weekOrder.indexOf(todayShort()) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(todayIndex) }
    var weekly by remember { mutableStateOf(false) }
    var pm by remember { mutableStateOf(nowMinutes() >= 720) }

    val dates = remember(weekOffset) { schedWeekDates(weekOffset) }
    val titleText = if (weekly) {
        schedDateText(dates[0], "MMM d") + " to " + schedDateText(dates[6], "MMM d")
    } else {
        schedDateText(dates[selected], "MMMM yyyy")
    }
    val showToday = weekOffset != 0 || selected != todayIndex

    val selShort = weekOrder[selected]
    val dayList = ClassStore.forDay(selShort)
    val dateLabel = schedDateText(dates[selected], "EEEE, MMM d")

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

            // Month / week title with arrows
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    titleText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (showToday) {
                    Text(
                        "Today",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier
                            .background(SkedBlue, RoundedCornerShape(10.dp))
                            .clickable {
                                weekOffset = 0
                                selected = todayIndex
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                SchedArrowButton("‹") { weekOffset-- }
                Spacer(Modifier.width(8.dp))
                SchedArrowButton("›") { weekOffset++ }
            }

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
                                dates[index].get(Calendar.DAY_OF_MONTH).toString(),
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

            Spacer(Modifier.height(14.dp))

            if (weekly) {
                SchedSummaryTiles()
                Spacer(Modifier.height(14.dp))
                SchedClockCard(dateLabel, dayList, pm) { pm = it }
                Spacer(Modifier.height(14.dp))
                SchedWeekBars(selected) { selected = it }
                Spacer(Modifier.height(18.dp))

                if (ClassStore.classes.isEmpty()) {
                    EmptyText("No classes yet. Tap Add Class to create one.")
                }
                weekOrder.forEach { short ->
                    val list = ClassStore.forDay(short)
                    if (list.isNotEmpty()) {
                        DayHeader(short, list.size)
                        list.forEach { item ->
                            ScheduleCard(item) { onClassClick(item.id) }
                            Spacer(Modifier.height(10.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            } else {
                SchedClockCard(dateLabel, dayList, pm) { pm = it }
                Spacer(Modifier.height(18.dp))

                DayHeader(selShort, dayList.size)
                if (dayList.isEmpty()) {
                    EmptyText("No classes on this day.")
                } else {
                    dayList.forEach { item ->
                        ScheduleCard(item) { onClassClick(item.id) }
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
private fun SchedArrowButton(text: String, onClick: () -> Unit) {
    val c = SkedTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(c.card, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 20.sp, color = SkedBlue)
    }
}

@Composable
private fun SchedClockCard(
    dateLabel: String,
    list: List<ClassItem>,
    pm: Boolean,
    onPm: (Boolean) -> Unit
) {
    val c = SkedTheme.colors
    val base = if (pm) 720 else 0
    val total = list.sumOf { (it.endMin - it.startMin).coerceAtLeast(0) }
    val trackColor = c.track
    val tickColor = c.textSecondary.copy(alpha = 0.5f)
    val arcColors = list.map { classTone(it).dot }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp))
            .background(c.card, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dateLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .background(c.track, RoundedCornerShape(10.dp))
                    .padding(2.dp)
            ) {
                ToggleChip("AM", !pm) { onPm(false) }
                ToggleChip("PM", pm) { onPm(true) }
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(170.dp)) {
                    val stroke = 14.dp.toPx()
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val ring = arcSize.width / 2f

                    drawCircle(
                        color = trackColor,
                        radius = ring,
                        style = Stroke(width = stroke)
                    )

                    val tickStart = ring - stroke / 2f - 4.dp.toPx()
                    for (i in 0 until 12) {
                        val a = Math.toRadians(i * 30.0 - 90.0)
                        val len = if (i % 3 == 0) 8.dp.toPx() else 5.dp.toPx()
                        drawLine(
                            color = tickColor,
                            start = Offset(
                                center.x + (tickStart * cos(a)).toFloat(),
                                center.y + (tickStart * sin(a)).toFloat()
                            ),
                            end = Offset(
                                center.x + ((tickStart - len) * cos(a)).toFloat(),
                                center.y + ((tickStart - len) * sin(a)).toFloat()
                            ),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }

                    list.forEachIndexed { i, item ->
                        val s = maxOf(item.startMin, base)
                        val e = minOf(item.endMin, base + 720)
                        if (e > s) {
                            drawArc(
                                color = arcColors[i],
                                startAngle = -90f + (s - base) / 2f,
                                sweepAngle = (e - s) / 2f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                Text("12", fontSize = 11.sp, color = c.textSecondary, modifier = Modifier.align(Alignment.TopCenter))
                Text("3", fontSize = 11.sp, color = c.textSecondary, modifier = Modifier.align(Alignment.CenterEnd))
                Text("6", fontSize = 11.sp, color = c.textSecondary, modifier = Modifier.align(Alignment.BottomCenter))
                Text("9", fontSize = 11.sp, color = c.textSecondary, modifier = Modifier.align(Alignment.CenterStart))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (list.isEmpty()) {
                        Text("No classes", fontSize = 13.sp, color = c.textSecondary)
                    } else {
                        Text(schedDurText(total), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (list.size == 1) "1 class" else "${list.size} classes",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }

        list.forEachIndexed { i, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (i == 0) 0.dp else 6.dp)
                    .background(c.track.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(9.dp).background(classTone(item).dot, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(
                    item.subject,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    formatClassTime(item.startMin) + " to " + formatClassTime(item.endMin),
                    fontSize = 11.sp,
                    color = c.textSecondary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    schedDurText((item.endMin - item.startMin).coerceAtLeast(0)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = classTone(item).dot
                )
            }
        }
    }
}

@Composable
private fun SchedSummaryTiles() {
    val total = ClassStore.classes.sumOf { (it.endMin - it.startMin).coerceAtLeast(0) }
    val next = ClassStore.upcoming().firstOrNull()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SchedStatTile("Classes", ClassStore.classes.size.toString(), Modifier.weight(1f))
        SchedStatTile("Total time", schedDurText(total), Modifier.weight(1f))
        Column(
            modifier = Modifier
                .weight(1.3f)
                .shadow(2.dp, RoundedCornerShape(14.dp))
                .background(SkedBlue, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text("Next class", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
            Text(
                next?.subject ?: "None",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (next != null) dayLabel(next.day) + " " + formatClassTime(next.startMin) else "",
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SchedStatTile(label: String, value: String, modifier: Modifier) {
    val c = SkedTheme.colors
    Column(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .background(c.card, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, fontSize = 10.sp, color = c.textSecondary)
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun SchedWeekBars(selected: Int, onSelect: (Int) -> Unit) {
    val c = SkedTheme.colors
    val totals = weekOrder.map { schedDayMinutes(it) }
    val counts = weekOrder.map { ClassStore.forDay(it).size }
    val maxTotal = (totals.maxOrNull() ?: 0).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(20.dp))
            .background(c.card, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Class hours this week",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(schedDurText(totals.sum()), fontSize = 12.sp, color = c.textSecondary)
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            weekOrder.forEachIndexed { i, day ->
                val isSel = i == selected
                val barHeight: Dp =
                    if (totals[i] == 0) 4.dp
                    else (40f * totals[i] / maxTotal).dp.coerceAtLeast(8.dp)
                val barColor = when {
                    isSel -> SkedBlue
                    totals[i] > 0 -> SkedBlue.copy(alpha = 0.4f)
                    else -> c.track
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.height(64.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (totals[i] > 0) {
                                Text(
                                    "%.1fh".format(totals[i] / 60.0),
                                    fontSize = 10.sp,
                                    color = c.textSecondary
                                )
                                Spacer(Modifier.height(3.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(barHeight)
                                    .background(barColor, RoundedCornerShape(6.dp))
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        day,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Medium else FontWeight.Normal,
                        color = if (isSel) SkedBlue else c.textSecondary
                    )
                    Text(
                        if (counts[i] == 0) "0" else "${counts[i]} cls",
                        fontSize = 10.sp,
                        color = c.textSecondary.copy(alpha = 0.7f)
                    )
                }
            }
        }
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
private fun ScheduleCard(item: ClassItem, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val tone = classTone(item)
    val boxColor = tone.soft
    val textColor = tone.text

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
            Text("↓", fontSize = 13.sp, color = textColor.copy(alpha = 0.7f))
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