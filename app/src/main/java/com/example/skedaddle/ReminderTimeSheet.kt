package com.example.skedaddle

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val reminderOptions = listOf(5, 10, 15, 30, 60)

fun reminderLabel(minutes: Int): String =
    if (minutes == 60) "1 hour before" else "$minutes min before"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeSheet(
    selected: Int,
    onDone: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SkedTheme.colors
    var choice by remember { mutableIntStateOf(selected) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Remind me", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Text("How long before class starts", fontSize = 12.sp, color = c.textSecondary)
            Spacer(Modifier.height(8.dp))

            reminderOptions.forEach { minutes ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { choice = minutes }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        reminderLabel(minutes),
                        fontSize = 15.sp,
                        color = c.textPrimary,
                        fontWeight = if (choice == minutes) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    RadioButton(
                        selected = choice == minutes,
                        onClick = { choice = minutes },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = SkedBlue,
                            unselectedColor = c.textSecondary
                        )
                    )
                }
                HorizontalDivider(color = c.divider)
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onDone(choice) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
            ) {
                Text("Done", fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}