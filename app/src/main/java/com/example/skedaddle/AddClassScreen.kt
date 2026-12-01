package com.example.skedaddle

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AddClassScreen(onBack: () -> Unit, onSave: () -> Unit) {
    val c = SkedTheme.colors
    val context = LocalContext.current

    var subject by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Lecture") }
    var instructor by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    var startMin by remember { mutableStateOf<Int?>(null) }
    var endMin by remember { mutableStateOf<Int?>(null) }
    var day by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var reminderMin by remember { mutableIntStateOf(10) }
    var showReminderSheet by remember { mutableStateOf(false) }

    fun pickTime(initial: Int?, onPicked: (Int) -> Unit) {
        val start = initial ?: 480
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            start / 60,
            start % 60,
            false
        ).show()
    }

    if (showReminderSheet) {
        ReminderTimeSheet(
            selected = reminderMin,
            onDone = {
                reminderMin = it
                showReminderSheet = false
            },
            onDismiss = { showReminderSheet = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .skedBackdrop()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text("Add Class", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        }

        Spacer(Modifier.height(20.dp))
        Text("New class", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.accentText)
        Text("Let's add your class", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            "Tell us about your class and we'll remind you before it starts.",
            fontSize = 13.sp,
            color = c.textSecondary
        )

        Spacer(Modifier.height(16.dp))
        SectionCard {
            FormField("Subject name", subject, { subject = it }, "e.g. Mobile Application Development")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField("Subject code", code, { code = it }, "e.g. IT 102", Modifier.weight(1f))
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Type")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Lecture", type == "Lecture", { type = "Lecture" }, Modifier.weight(1f), 56.dp)
                        Chip("Lab", type == "Lab", { type = "Lab" }, Modifier.weight(1f), 56.dp)
                    }
                }
            }
            FormField("Instructor", instructor, { instructor = it }, "e.g. Prof. Rosemarie")
            FormField("Room", room, { room = it }, "e.g. Acad 105")
        }

        Spacer(Modifier.height(12.dp))
        SectionCard(title = "Schedule", subtitle = "When is your class held?") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeField("Start time", startMin, Modifier.weight(1f)) {
                    pickTime(startMin) { startMin = it }
                }
                TimeField("End time", endMin, Modifier.weight(1f)) {
                    pickTime(endMin) { endMin = it }
                }
            }
            FieldLabel("Day")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                    Chip(d, day == d, { day = d }, Modifier.weight(1f), 40.dp)
                }
            }
            ReminderField(reminderMin) { showReminderSheet = true }
        }

        if (error.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(error, fontSize = 13.sp, color = SkedTints.dangerText)
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("Cancel", color = c.textSecondary, fontSize = 14.sp)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val s = startMin
                    val e = endMin
                    val d = day
                    error = when {
                        subject.isBlank() -> "Enter the subject name."
                        s == null || e == null -> "Choose the start and end time."
                        e <= s -> "End time must be after the start time."
                        d == null -> "Choose the day."
                        else -> ""
                    }
                    if (error.isEmpty() && s != null && e != null && d != null) {
                        ClassStore.add(
                            ClassItem(
                                id = 0,
                                subject = subject.trim(),
                                code = code.trim(),
                                type = type,
                                instructor = instructor.trim(),
                                room = room.trim(),
                                startMin = s,
                                endMin = e,
                                day = d,
                                reminderOn = true,
                                reminderMin = reminderMin
                            )
                        )
                        onSave()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
            ) {
                Text("Add Class", fontSize = 16.sp, color = Color.White)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.card, shape)
            .border(1.dp, c.border, shape)
            .padding(
                start = 14.dp,
                end = 14.dp,
                bottom = 14.dp,
                top = if (title == null) 2.dp else 14.dp
            )
    ) {
        if (title != null) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        }
        if (subtitle != null) {
            Text(subtitle, fontSize = 13.sp, color = c.textSecondary)
        }
        content()
    }
}

@Composable
private fun FieldLabel(label: String) {
    Text(
        label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = SkedTheme.colors.textPrimary,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val c = SkedTheme.colors
    Column(modifier = modifier) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, fontSize = 13.sp, color = c.textSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SkedBlue,
                unfocusedBorderColor = c.border,
                focusedContainerColor = c.field,
                unfocusedContainerColor = c.field,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary
            )
        )
    }
}

@Composable
private fun TimeField(
    label: String,
    minutes: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Column(modifier = modifier) {
        FieldLabel(label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(c.field, shape)
                .border(1.dp, c.border, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (minutes == null) "Select time" else formatClassTime(minutes),
                fontSize = 13.sp,
                color = if (minutes == null) c.textSecondary else c.textPrimary
            )
            ClockIcon(c.textSecondary, Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ReminderField(minutes: Int, onClick: () -> Unit) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Column {
        FieldLabel("Remind me")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(c.field, shape)
                .border(1.dp, c.border, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(reminderLabel(minutes), fontSize = 13.sp, color = c.textPrimary)
            Text("›", fontSize = 20.sp, color = c.textSecondary)
        }
    }
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    chipHeight: Dp = 40.dp
) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(chipHeight)
            .background(if (selected) SkedBlue else c.field, shape)
            .border(1.dp, if (selected) SkedBlue else c.border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 13.sp,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) Color.White else c.textPrimary
        )
    }
}