package com.example.skedaddle

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val yearOptions = listOf("1st Year", "2nd Year", "3rd Year", "4th Year")

@Composable
private fun Modifier.profileCard(): Modifier = this
    .fillMaxWidth()
    .shadow(3.dp, RoundedCornerShape(16.dp))
    .background(SkedTheme.colors.card, RoundedCornerShape(16.dp))

@Composable
fun ProfileScreen(
    onSettings: () -> Unit,
    onHome: () -> Unit,
    onSchedule: () -> Unit,
    onAddClass: () -> Unit,
    onReminders: () -> Unit,
    onLogout: () -> Unit
) {
    val c = SkedTheme.colors
    val name = Session.userName
    val email = Session.userEmail
    var editing by remember { mutableStateOf<String?>(null) }
    var showLogout by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) Session.photoUri = uri }
    )

    Column(modifier = Modifier.fillMaxSize().skedBackdrop()) {

        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Title + settings gear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.Medium)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(2.dp, CircleShape)
                        .background(c.card, CircleShape)
                        .clickable { onSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = c.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Photo + name + student ID card
            Row(
                modifier = Modifier.profileCard().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    UserAvatar(
                        size = 60.dp,
                        textSize = 20.sp,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .background(SkedBlue, CircleShape)
                            .border(2.dp, c.card, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Change photo",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        name.ifBlank { "Your name" },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        if (Session.studentId.isNotBlank()) "Student ID: ${Session.studentId}" else "Not set yet",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Stats (from the real class list)
            Row(
                modifier = Modifier.profileCard().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatItem("${ClassStore.classes.size}", "Classes", c.accentText, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(c.divider))
                StatItem("${ClassStore.reminderCount()}", "Reminders on", SkedTints.purpleText, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(c.divider))
                StatItem("${ClassStore.daysWithClass()}", "Days with class", SkedTints.greenText, Modifier.weight(1f))
            }

            SectionLabel("PERSONAL")
            Column(modifier = Modifier.profileCard()) {
                ProfileRow(c.accentSoft, "Name", name, onClick = { editing = "name" }) {
                    Icon(Icons.Default.Person, null, tint = c.accentText, modifier = Modifier.size(18.dp))
                }
                HorizontalDivider(color = c.divider)
                ProfileRow(SkedTints.purpleSoft, "Bio", Session.bio, onClick = { editing = "bio" }) {
                    Text("✏️", fontSize = 14.sp)
                }
            }

            SectionLabel("SCHOOL")
            Column(modifier = Modifier.profileCard()) {
                ProfileRow(SkedTints.greenSoft, "Course", Session.course, onClick = { editing = "course" }) {
                    Text("🎓", fontSize = 14.sp)
                }
                HorizontalDivider(color = c.divider)
                ProfileRow(c.amberSoft, "Year level", Session.yearLevel, onClick = { editing = "year" }) {
                    Text("📚", fontSize = 14.sp)
                }
                HorizontalDivider(color = c.divider)
                ProfileRow(
                    c.accentSoft, "Student ID", Session.studentId,
                    onClick = { },
                    locked = true
                ) {
                    Text("#", fontSize = 15.sp, color = c.accentText)
                }
            }

            SectionLabel("ACCOUNT")
            Column(modifier = Modifier.profileCard()) {
                ProfileRow(SkedTints.purpleSoft, "Email", email, onClick = { editing = "email" }) {
                    Text("✉️", fontSize = 14.sp)
                }
                HorizontalDivider(color = c.divider)
                ProfileRow(c.amberSoft, "Change password", "Set", onClick = { editing = "password" }, valueIsHint = false) {
                    Text("🔒", fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedButton(
                onClick = { showLogout = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SkedTints.dangerBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SkedTints.dangerSoft,
                    contentColor = SkedTints.dangerText
                )
            ) {
                Text("Log out", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(16.dp))
        }

        SkedBottomBar(
            selected = "profile",
            onHome = onHome,
            onSchedule = onSchedule,
            onAddClass = onAddClass,
            onReminders = onReminders,
            onProfile = {}
        )
    }

    // Log out confirmation
    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            containerColor = c.card,
            title = {
                Text("Log out of Skedaddle?", color = c.textPrimary, fontWeight = FontWeight.Medium)
            },
            text = {
                Text(
                    "You'll need your Student ID and password to log in again.",
                    color = c.textSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogout = false
                    Session.clearProfile()
                    onLogout()
                }) {
                    Text("Log out", color = SkedTints.dangerText, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) {
                    Text("Cancel", color = c.textSecondary)
                }
            }
        )
    }

    // Edit sheets
    when (editing) {
        "name" -> EditFieldSheet(
            title = "Name",
            hint = "Your full name",
            initial = Session.userName,
            validate = { if (it.isBlank()) "Enter your name." else "" },
            onSave = { Session.userName = it.trim(); editing = null },
            onDismiss = { editing = null }
        )
        "bio" -> EditFieldSheet(
            title = "Bio",
            hint = "Tell us a little about you",
            initial = Session.bio,
            singleLine = false,
            onSave = { Session.bio = it.trim(); editing = null },
            onDismiss = { editing = null }
        )
        "course" -> EditFieldSheet(
            title = "Course",
            hint = "e.g. BS Information Technology",
            initial = Session.course,
            onSave = { Session.course = it.trim(); editing = null },
            onDismiss = { editing = null }
        )
        "email" -> EditFieldSheet(
            title = "Email",
            hint = "you@gmail.com",
            initial = Session.userEmail,
            keyboard = KeyboardType.Email,
            validate = { if (it.isNotBlank() && !it.contains("@")) "Enter a valid email." else "" },
            onSave = { Session.userEmail = it.trim(); editing = null },
            onDismiss = { editing = null }
        )
        "year" -> ChoiceSheet(
            title = "Year level",
            options = yearOptions,
            selected = Session.yearLevel,
            onPick = { Session.yearLevel = it; editing = null },
            onDismiss = { editing = null }
        )
        "password" -> PasswordSheet(onDismiss = { editing = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordSheet(onDismiss: () -> Unit) {
    val c = SkedTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Change password", fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Spacer(Modifier.height(12.dp))

            PasswordField("New password", newPw, show, { show = !show }) {
                newPw = it
                error = ""
            }
            Spacer(Modifier.height(10.dp))
            PasswordField("Confirm new password", confirmPw, show, { show = !show }) {
                confirmPw = it
                error = ""
            }

            Spacer(Modifier.height(8.dp))
            if (error.isNotEmpty()) {
                Text(error, fontSize = 13.sp, color = SkedTints.dangerText)
            } else {
                Text("At least 6 characters.", fontSize = 12.sp, color = c.textSecondary)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (!loading) {
                        when {
                            newPw.length < 6 -> error = "Password must be at least 6 characters."
                            newPw != confirmPw -> error = "Passwords don't match."
                            else -> {
                                loading = true
                                val pw = newPw
                                scope.launch {
                                    try {
                                        Supa.client.auth.updateUser { this.password = pw }
                                        Toast.makeText(context, "Password changed", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        error = friendlyAuthError(e)
                                    }
                                    loading = false
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
            ) {
                Text(
                    if (loading) "Please wait..." else "Save",
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PasswordField(
    placeholder: String,
    value: String,
    visible: Boolean,
    onToggle: () -> Unit,
    onChange: (String) -> Unit
) {
    val c = SkedTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, fontSize = 14.sp, color = c.textSecondary) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            Text(
                if (visible) "Hide" else "Show",
                fontSize = 12.sp,
                color = c.textSecondary,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .clickable { onToggle() }
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SkedBlue,
            unfocusedBorderColor = c.border,
            focusedContainerColor = c.field,
            unfocusedContainerColor = c.field,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditFieldSheet(
    title: String,
    hint: String,
    initial: String,
    singleLine: Boolean = true,
    keyboard: KeyboardType = KeyboardType.Text,
    validate: (String) -> String = { "" },
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SkedTheme.colors
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        contentColor = c.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; error = "" },
                placeholder = { Text(hint, fontSize = 14.sp, color = c.textSecondary) },
                singleLine = singleLine,
                minLines = if (singleLine) 1 else 3,
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SkedBlue,
                    unfocusedBorderColor = c.border,
                    focusedContainerColor = c.field,
                    unfocusedContainerColor = c.field,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (error.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(error, fontSize = 13.sp, color = SkedTints.dangerText)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    error = validate(text)
                    if (error.isEmpty()) onSave(text)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SkedBlue)
            ) {
                Text("Save", fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSheet(
    title: String,
    options: List<String>,
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = SkedTheme.colors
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
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
            Spacer(Modifier.height(8.dp))
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(option) }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        option,
                        fontSize = 15.sp,
                        color = c.textPrimary,
                        fontWeight = if (option == selected) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                    if (option == selected) {
                        Text("✓", fontSize = 16.sp, color = SkedBlue)
                    }
                }
                HorizontalDivider(color = c.divider)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = SkedTheme.colors.textSecondary,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun StatItem(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = color)
        Text(label, fontSize = 11.sp, color = SkedTheme.colors.textSecondary)
    }
}

@Composable
private fun ProfileRow(
    chipColor: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    valueIsHint: Boolean = true,
    locked: Boolean = false,
    icon: @Composable () -> Unit
) {
    val c = SkedTheme.colors
    val isSet = value.isNotBlank()
    val shown = when {
        isSet && valueIsHint -> value
        isSet -> ""
        locked -> ""
        valueIsHint -> "Set now"
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !locked) { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(chipColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = c.textPrimary, modifier = Modifier.width(110.dp))
        Text(
            shown,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSet) c.textPrimary else c.accentText,
            maxLines = 1,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
        Spacer(Modifier.width(6.dp))
        if (locked) {
            Text("🔒", fontSize = 14.sp)
        } else {
            Text("›", fontSize = 20.sp, color = c.textSecondary)
        }
    }
}