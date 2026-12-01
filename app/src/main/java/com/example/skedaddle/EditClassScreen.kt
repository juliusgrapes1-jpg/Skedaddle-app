package com.example.skedaddle

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val editDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val editTypes = listOf("Lecture", "Lab")

@Composable
fun EditClassScreen(
    classId: Int,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    val c = SkedTheme.colors
    val context = LocalContext.current
    val original = remember { ClassStore.get(classId) }

    var subject by remember { mutableStateOf(original?.subject ?: "") }
    var code by remember { mutableStateOf(original?.code ?: "") }
    var type by remember { mutableStateOf(original?.type ?: "Lecture") }
    var instructor by remember { mutableStateOf(original?.instructor ?: "") }
    var room by remember { mutableStateOf(original?.room ?: "") }
    var startMin by remember { mutableIntStateOf(original?.startMin ?: (8 * 60)) }
    var endMin by remember { mutableIntStateOf(original?.endMin ?: (10 * 60)) }
    var day by remember { mutableStateOf(original?.day ?: "Mon") }
    var error by remember { mutableStateOf("") }
    var reminderMin by remember { mutableIntStateOf(original?.reminderMin ?: 10) }
    var showReminderSheet by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SkedBlue,
        unfocusedBorderColor = c.border,
        focusedContainerColor = c.field,
        unfocusedContainerColor = c.field,
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary
    )

    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, h, m -> onPicked(h * 60 + m) },
            current / 60,
            current % 60,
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

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {

        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Edit Class", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Text("Update your class details", fontSize = 12.sp, color = c.textSecondary)
                }
            }

            EditSectionTitle("Class info")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp))
                    .background(c.card, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                EditLabel("Subject name")
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    leadingIcon = { Text("📖") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                EditLabel("Course code")
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    leadingIcon = { Text("#") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                EditLabel("Class type")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    editTypes.forEach { t ->
                        EditChip(t, type == t) { type = t }
                    }
                }

                EditLabel("Instructor")
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    leadingIcon = { Text("👤") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                EditLabel("Room")
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    leadingIcon = { Text("📍") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
            }

            EditSectionTitle("Schedule")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(16.dp))
                    .background(c.card, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        EditLabel("Start time")
                        EditTimeBox(formatClassTime(startMin)) {
                            pickTime(startMin) { startMin = it }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        EditLabel("End time")
                        EditTimeBox(formatClassTime(endMin)) {
                            pickTime(endMin) { endMin = it }
                        }
                    }
                }

                EditLabel("Day")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    editDays.forEach { d ->
                        EditChip(
                            text = d,
                            selected = day == d,
                            modifier = Modifier.weight(1f),
                            hPad = 0.dp
                        ) { day = d }
                    }
                }

                EditLabel("Remind me")
                EditTimeBox(reminderLabel(reminderMin)) { showReminderSheet = true }

                Spacer(Modifier.height(8.dp))
            }

            if (error.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(error, color = SkedTints.dangerText, fontSize = 13.sp)
            }

            Spacer(Modifier.height(16.dp))
        }

        // Bottom bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp)
                .background(c.bottomBar)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, c.border)
            ) {
                Text("Cancel", color = c.textPrimary, fontWeight = FontWeight.Medium)
            }
            Button(
                onClick = {
                    error = when {
                        subject.isBlank() -> "Enter the subject name."
                        endMin <= startMin -> "End time must be after the start time."
                        else -> ""
                    }
                    if (error.isEmpty()) {
                        ClassStore.get(classId)?.let { current ->
                            ClassStore.update(
                                current.copy(
                                    subject = subject.trim(),
                                    code = code.trim(),
                                    type = type,
                                    instructor = instructor.trim(),
                                    room = room.trim(),
                                    startMin = startMin,
                                    endMin = endMin,
                                    day = day,
                                    reminderMin = reminderMin
                                )
                            )
                        }
                        onSave()
                    }
                },
                modifier = Modifier.weight(1.4f).height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
            ) {
                Text("Save Changes", fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}

@Composable
private fun EditSectionTitle(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun EditLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        color = SkedTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    )
}

@Composable
private fun EditChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    hPad: Dp = 12.dp,
    onClick: () -> Unit
) {
    val c = SkedTheme.colors
    Box(
        modifier = modifier
            .background(
                if (selected) SkedBlue else c.field,
                RoundedCornerShape(18.dp)
            )
            .border(
                BorderStroke(0.5.dp, if (selected) SkedBlue else c.border),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = hPad, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 13.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) Color.White else c.textPrimary
        )
    }
}

@Composable
private fun EditTimeBox(text: String, onClick: () -> Unit) {
    val c = SkedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(c.field, RoundedCornerShape(12.dp))
            .border(BorderStroke(1.dp, c.border), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockIcon(tint = c.accentText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 15.sp)
    }
}