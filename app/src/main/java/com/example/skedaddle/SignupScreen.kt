package com.example.skedaddle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun SignupScreen(
    onSignUp: (String) -> Unit,
    onLogIn: () -> Unit
) {
    val c = SkedTheme.colors
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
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
        Spacer(Modifier.height(36.dp))

        SkedaddleLogo(logoSize = 68.dp)
        Spacer(Modifier.height(10.dp))
        AuthWordmark(25.sp)
        Spacer(Modifier.height(4.dp))
        Text("Create your account and get started.", fontSize = 12.5.sp, color = c.textSecondary)

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.card, cardShape)
                .border(1.dp, c.border, cardShape)
                .padding(18.dp)
        ) {
            AuthField("Full Name", fullName, { fullName = it; error = "" }, "Enter your full name", Icons.Filled.Person)
            AuthField("Student ID", studentId, { studentId = it; error = "" }, "Enter your student ID", Icons.Filled.Person)
            AuthField("Password", password, { password = it; error = "" }, "Create a password", Icons.Filled.Lock, isPassword = true)
            AuthField("Confirm Password", confirmPassword, { confirmPassword = it; error = "" }, "Confirm your password", Icons.Filled.Lock, isPassword = true)

            if (error.isNotEmpty()) {
                Text(error, fontSize = 12.5.sp, color = SkedTints.dangerText)
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(6.dp))
            AuthButton(if (loading) "Please wait..." else "Sign Up") {
                if (!loading) {
                    val name = fullName.trim()
                    val id = studentId.trim()
                    val pw = password
                    when {
                        name.isBlank() -> error = "Enter your full name."
                        id.length < 3 || !id.all { it.isLetterOrDigit() || it == '-' } ->
                            error = "Student ID can only have letters, numbers and dashes."
                        pw.length < 6 -> error = "Password must be at least 6 characters."
                        pw != confirmPassword -> error = "Passwords don't match."
                        else -> {
                            error = ""
                            loading = true
                            val mail = studentEmail(id)
                            scope.launch {
                                try {
                                    Supa.client.auth.signUpWith(Email) {
                                        this.email = mail
                                        this.password = pw
                                        data = buildJsonObject {
                                            put("full_name", name)
                                            put("student_id", id)
                                        }
                                    }
                                    if (Supa.client.auth.currentSessionOrNull() == null) {
                                        error = "Account made, but Supabase still wants email confirmation. Turn off Confirm email in Supabase, then Log In."
                                    } else {
                                        Session.studentId = id
                                        onSignUp(name)
                                    }
                                } catch (e: Exception) {
                                    error = friendlyAuthError(e)
                                }
                                loading = false
                            }
                        }
                    }
                }
            }

            AuthOrDivider()

            AuthOutlineButton(onClick = onLogIn) {
                Text("Already have an account? ", fontSize = 13.sp, color = c.textPrimary)
                Text("Log In", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.accentText)
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}