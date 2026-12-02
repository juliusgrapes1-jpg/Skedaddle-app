package com.example.skedaddle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.skedaddle.ui.theme.SkedaddleTheme
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

// After reopening the app, fill in the name and email of the saved login
private fun restoreUser() {
    try {
        val user = Supa.client.auth.currentUserOrNull() ?: return
        val meta = user.userMetadata
        val name = listOf("name", "full_name", "display_name", "username").firstNotNullOfOrNull {
            meta?.get(it)?.jsonPrimitive?.contentOrNull
        }
        val email = user.email ?: ""
        Session.userEmail = email
        if (Session.userName.isBlank()) {
            Session.userName = name ?: email.substringBefore("@")
        }
    } catch (_: Exception) {
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SkedaddleTheme {
                PersistSettings()
                NotificationTracker()
                ReminderSetup()
                CloudSync()
                AvatarSync()
                AppSettingsProvider {
                    val navController = rememberNavController()

                    // null = still checking for a saved login
                    var start by remember { mutableStateOf<String?>(null) }

                    LaunchedEffect(Unit) {
                        try {
                            withTimeoutOrNull(5000) { Supa.client.auth.awaitInitialization() }
                        } catch (_: Exception) {
                        }
                        val loggedIn = try {
                            Supa.client.auth.currentSessionOrNull() != null
                        } catch (_: Exception) {
                            false
                        }
                        if (loggedIn) restoreUser()
                        start = if (loggedIn) "dashboard" else "welcome"
                    }

                    val first = start
                    if (first == null) {
                        Box(modifier = Modifier.fillMaxSize().skedBackdrop())
                    } else {
                        NavHost(navController = navController, startDestination = first) {

                            composable("welcome") {
                                WelcomeScreen(
                                    onGetStarted = { navController.navigate("login") },
                                    onLogIn = { navController.navigate("login") }
                                )
                            }

                            composable("login") {
                                LoginScreen(
                                    onLogIn = { name ->
                                        Session.userName = name
                                        navController.navigate("dashboard") {
                                            popUpTo(0)
                                        }
                                    },
                                    onCreateAccount = { navController.navigate("signup") }
                                )
                            }

                            composable("signup") {
                                SignupScreen(
                                    onSignUp = { name ->
                                        Session.userName = name
                                        navController.navigate("dashboard") {
                                            popUpTo(0)
                                        }
                                    },
                                    onLogIn = { navController.popBackStack() }
                                )
                            }

                            composable("dashboard") {
                                DashboardScreen(
                                    onNotifications = { navController.navigate("notifications") },
                                    onAddClass = { navController.navigate("addclass") },
                                    onReminders = { navController.navigate("reminders") },
                                    onSchedule = { navController.navigate("schedule") },
                                    onProfile = { navController.navigate("profile") },
                                    onSettings = { navController.navigate("settings") },
                                    onClassClick = { id -> navController.navigate("classdetails/$id") }
                                )
                            }

                            composable("notifications") {
                                NotificationsScreen(
                                    onBack = { navController.popBackStack() },
                                    onClassClick = { id -> navController.navigate("classdetails/$id") }
                                )
                            }

                            composable("addclass") {
                                AddClassScreen(
                                    onBack = { navController.popBackStack() },
                                    onSave = { navController.popBackStack() }
                                )
                            }

                            composable("reminders") {
                                RemindersScreen(
                                    onBack = { navController.popBackStack() },
                                    onHome = { navController.popBackStack("dashboard", false) },
                                    onSchedule = { navController.navigate("schedule") },
                                    onAddClass = { navController.navigate("addclass") },
                                    onProfile = { navController.navigate("profile") },
                                    onClassClick = { id -> navController.navigate("classdetails/$id") }
                                )
                            }

                            composable("schedule") {
                                ScheduleScreen(
                                    onBack = { navController.popBackStack() },
                                    onHome = { navController.popBackStack("dashboard", false) },
                                    onAddClass = { navController.navigate("addclass") },
                                    onReminders = { navController.navigate("reminders") },
                                    onProfile = { navController.navigate("profile") },
                                    onClassClick = { id -> navController.navigate("classdetails/$id") }
                                )
                            }

                            composable(
                                "classdetails/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.IntType })
                            ) { entry ->
                                val id = entry.arguments?.getInt("id") ?: -1
                                ClassDetailsScreen(
                                    classId = id,
                                    onBack = { navController.popBackStack() },
                                    onEdit = { navController.navigate("editclass/$id") },
                                    onDeleted = { navController.popBackStack() }
                                )
                            }

                            composable(
                                "editclass/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.IntType })
                            ) { entry ->
                                val id = entry.arguments?.getInt("id") ?: -1
                                EditClassScreen(
                                    classId = id,
                                    onBack = { navController.popBackStack() },
                                    onSave = { navController.popBackStack() }
                                )
                            }

                            composable("profile") {
                                val scope = rememberCoroutineScope()
                                ProfileScreen(
                                    onSettings = { navController.navigate("settings") },
                                    onHome = { navController.popBackStack("dashboard", false) },
                                    onSchedule = { navController.navigate("schedule") },
                                    onAddClass = { navController.navigate("addclass") },
                                    onReminders = { navController.navigate("reminders") },
                                    onLogout = {
                                        scope.launch {
                                            try { Supa.client.auth.signOut() } catch (_: Exception) { }
                                        }
                                        Session.userName = ""
                                        Session.userEmail = ""
                                        navController.navigate("login") {
                                            popUpTo(0)
                                        }
                                    }
                                )
                            }

                            composable("settings") {
                                SettingsScreen(
                                    onBack = { navController.popBackStack() },
                                    onHome = { navController.popBackStack("dashboard", false) },
                                    onSchedule = { navController.navigate("schedule") },
                                    onAddClass = { navController.navigate("addclass") },
                                    onReminders = { navController.navigate("reminders") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SkedaddleTheme {
        Greeting("Android")
    }
}