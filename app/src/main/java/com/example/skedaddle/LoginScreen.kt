package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val authBlue = Color(0xFF4A63F0)
private val authPurple = Color(0xFF9B5CF6)
val authGradient = listOf(authBlue, authPurple)

// The Student ID becomes a hidden email so Supabase can make the account.
// Nobody sees this email. Change the domain here if Supabase rejects it.
fun studentEmail(studentId: String): String =
    studentId.trim().lowercase() + "@skedaddle.app"

fun friendlyAuthError(e: Exception): String {
    val m = (e.message ?: "").lowercase()
    val type = e.javaClass.simpleName.lowercase()
    return when {
        "invalid login" in m || "invalid_credentials" in m -> "Wrong Student ID or password."
        "already" in m && ("registered" in m || "exists" in m) -> "That Student ID already has an account. Log in instead."
        "weak_password" in m || ("password" in m && "characters" in m) -> "Password is too short. Use at least 6 characters."
        "unable to resolve" in m || "unknownhost" in type || "timeout" in type || "timeout" in m || "failed to connect" in m ->
            "No internet connection. Try again."
        "email" in m && "invalid" in m -> "Supabase rejected the Student ID format. Tell Claude: email invalid."
        else -> "Something went wrong: ${e.message?.take(90)}"
    }
}

// Soft color glow behind the screen (same look as the Welcome page)
fun Modifier.authGlow(): Modifier = this.drawBehind {
    val w = size.width
    val h = size.height
    fun glow(cx: Float, cy: Float, color: Color) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(color, Color.Transparent),
                center = Offset(cx * w, cy * h),
                radius = w * 0.95f
            )
        )
    }
    glow(0.12f, 0.06f, authBlue.copy(alpha = 0.30f))
    glow(0.92f, 0.10f, authPurple.copy(alpha = 0.28f))
    glow(0.88f, 0.62f, Color(0xFF78A0FF).copy(alpha = 0.18f))
    glow(0.04f, 0.78f, Color(0xFFBE8CFF).copy(alpha = 0.18f))
}

@Composable
fun AuthWordmark(size: TextUnit) {
    val c = SkedTheme.colors
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = SkedBlue)) { append("Sked") }
            withStyle(SpanStyle(color = c.textPrimary)) { append("addle") }
        },
        fontSize = size,
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    isPassword: Boolean = false
) {
    val c = SkedTheme.colors
    var showPassword by remember { mutableStateOf(false) }

    Text(
        label,
        modifier = Modifier.fillMaxWidth(),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        color = c.textPrimary
    )
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, fontSize = 13.sp, color = c.textSecondary) },
        singleLine = true,
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(19.dp))
        },
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            {
                Text(
                    text = if (showPassword) "Hide" else "Show",
                    fontSize = 12.sp,
                    color = c.textSecondary,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .clickable { showPassword = !showPassword }
                )
            }
        } else null,
        shape = RoundedCornerShape(13.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SkedBlue,
            unfocusedBorderColor = c.border,
            focusedContainerColor = c.field,
            unfocusedContainerColor = c.field,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary
        )
    )
    Spacer(Modifier.height(14.dp))
}

@Composable
fun AuthButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(Brush.linearGradient(authGradient))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}

@Composable
fun AuthOrDivider() {
    val c = SkedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(c.border))
        Text("or", fontSize = 12.sp, color = c.textSecondary)
        Box(Modifier.weight(1f).height(1.dp).background(c.border))
    }
}

@Composable
fun AuthOutlineButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val c = SkedTheme.colors
    val shape = RoundedCornerShape(25.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.border, shape)
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun LoginScreen(
    onLogIn: (String) -> Unit,
    onCreateAccount: () -> Unit
) {
    val c = SkedTheme.colors
    val scope = rememberCoroutineScope()
    var studentId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .skedBackdrop()
            .authGlow()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))

        SkedaddleLogo(logoSize = 86.dp)
        Spacer(Modifier.height(14.dp))
        AuthWordmark(28.sp)
        Spacer(Modifier.height(5.dp))
        Text("Manage your classes. Stay on track.", fontSize = 12.5.sp, color = c.textSecondary)

        Spacer(Modifier.height(22.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.card, cardShape)
                .border(1.dp, c.border, cardShape)
                .padding(18.dp)
        ) {
            AuthField("Student ID", studentId, { studentId = it; error = "" }, "Enter your student ID", Icons.Filled.Person)
            AuthField("Password", password, { password = it; error = "" }, "Enter your password", Icons.Filled.Lock, isPassword = true)

            if (error.isNotEmpty()) {
                Text(error, fontSize = 12.5.sp, color = SkedTints.dangerText)
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            AuthButton(if (loading) "Please wait..." else "Log In") {
                if (!loading) {
                    val id = studentId.trim()
                    val pw = password
                    if (id.isBlank() || pw.isBlank()) {
                        error = "Enter your Student ID and password."
                    } else {
                        error = ""
                        loading = true
                        val mail = studentEmail(id)
                        scope.launch {
                            try {
                                Supa.client.auth.signInWith(Email) {
                                    this.email = mail
                                    this.password = pw
                                }
                                val meta = Supa.client.auth.currentUserOrNull()?.userMetadata
                                val fullName = meta?.get("full_name")?.jsonPrimitive?.contentOrNull ?: ""
                                val savedId = meta?.get("student_id")?.jsonPrimitive?.contentOrNull ?: id
                                Session.studentId = savedId
                                onLogIn(fullName)
                            } catch (e: Exception) {
                                error = friendlyAuthError(e)
                            }
                            loading = false
                        }
                    }
                }
            }

            AuthOrDivider()

            AuthOutlineButton(onClick = onCreateAccount) {
                Text("Create an account", fontSize = 13.5.sp, color = c.textPrimary)
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}