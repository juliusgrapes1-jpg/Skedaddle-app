package com.example.skedaddle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.skedaddle.ui.theme.SkedaddleTheme
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // TEMPORARY crash catcher: saves the error so we can show it on screen next time
        val crashPrefs = getSharedPreferences("crash_log", MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            crashPrefs.edit().putString("last", android.util.Log.getStackTraceString(e)).commit()
            android.os.Process.killProcess(android.os.Process.myPid())
            exitProcess(10)
        }
        val lastCrash = crashPrefs.getString("last", null)
        if (lastCrash != null) {
            val shortText = lastCrash.lines()
                .filter { it.contains("Exception") || it.contains("Error") || it.contains("com.example.skedaddle") }
                .take(25)
                .joinToString("\n")
            setContent {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Text("The app crashed. Take a screenshot of this text and send it.", fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(shortText, fontSize = 11.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        crashPrefs.edit().clear().apply()
                        recreate()
                    }) { Text("Clear and open the app") }
                }
            }
            return
        }

        setContent {
            SkedaddleTheme {
                PersistSettings()
                NotificationTracker()
                ReminderSetup()
                CloudSync()
                AvatarSync()
                AppSettingsProvider {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "welcome") {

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
                                        popUpTo("welcome") { inclusive = true }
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
                                        popUpTo("welcome") { inclusive = true }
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
                                    navController.navigate("welcome") {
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