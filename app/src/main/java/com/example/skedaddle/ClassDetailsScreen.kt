package com.example.skedaddle

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ClassDetailsScreen(
    classId: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    val c = SkedTheme.colors
    val item = ClassStore.get(classId)
    var showDelete by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }

    // The class was just deleted: show an empty page until we go back
    if (item == null) {
        Box(modifier = Modifier.fillMaxSize().skedBackdrop())
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .skedBackdrop()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Class Details", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("Your scheduled class", fontSize = 12.sp, color = c.textSecondary)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Gradient card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2F6BF0), Color(0xFF7458F0))),
                    RoundedCornerShape(20.dp)
                )
                .padding(18.dp)
        ) {
            Column {
                Row {
                    DetailTag(item.type)
                    if (item.code.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        DetailTag(item.code)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    item.subject,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 26.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClockIcon(tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${formatClassTime(item.startMin)} – ${formatClassTime(item.endMin)}",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Schedule details", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                dayLabel(item.day),
                color = c.accentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .background(c.accentSoft, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Details card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(16.dp))
                .background(c.card, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            DetailRow(c.accentSoft, "Day", fullDayName(item.day)) {
                Icon(Icons.Default.DateRange, null, tint = c.accentText, modifier = Modifier.size(20.dp))
            }
            HorizontalDivider(color = c.divider)
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Start time", fontSize = 12.sp, color = c.textSecondary)
                    Text(formatClassTime(item.startMin), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("End time", fontSize = 12.sp, color = c.textSecondary)
                    Text(formatClassTime(item.endMin), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            HorizontalDivider(color = c.divider)
            DetailRow(SkedTints.greenSoft, "Room", item.room.ifBlank { "—" }) {
                Text("📍", fontSize = 16.sp)
            }
            HorizontalDivider(color = c.divider)
            DetailRow(SkedTints.purpleSoft, "Instructor", item.instructor.ifBlank { "—" }) {
                Icon(Icons.Default.Person, null, tint = SkedTints.purpleText, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        // Reminder card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(16.dp))
                .background(c.card, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChip(c.amberSoft) {
                Icon(Icons.Default.Notifications, null, tint = c.amberText, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Reminder", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    "${reminderLabel(item.reminderMin)} ›",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.accentText,
                    modifier = Modifier.clickable { showReminderSheet = true }
                )
            }
            Switch(
                checked = item.reminderOn,
                onCheckedChange = { ClassStore.setReminderOn(item.id, it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = SkedBlue,
                    checkedThumbColor = Color.White,
                    uncheckedTrackColor = c.border,
                    uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
        ) {
            Text("Edit Class", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = { showDelete = true },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SkedTints.dangerBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SkedTints.dangerSoft,
                contentColor = SkedTints.dangerText
            )
        ) {
            Text("Delete Class", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showReminderSheet) {
        ReminderTimeSheet(
            selected = item.reminderMin,
            onDone = {
                ClassStore.setReminderTime(item.id, it)
                showReminderSheet = false
            },
            onDismiss = { showReminderSheet = false }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = c.card,
            titleContentColor = c.textPrimary,
            textContentColor = c.textSecondary,
            title = { Text("Delete this class?") },
            text = { Text("This will also remove its reminder. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    ClassStore.delete(item.id)
                    onDeleted()
                }) {
                    Text("Delete", color = SkedTints.dangerText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text("Cancel", color = c.accentText)
                }
            }
        )
    }
}

@Composable
private fun DetailTag(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
private fun IconChip(bg: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(bg, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun DetailRow(
    chipColor: Color,
    label: String,
    value: String,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconChip(chipColor, icon)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 12.sp, color = SkedTheme.colors.textSecondary)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}