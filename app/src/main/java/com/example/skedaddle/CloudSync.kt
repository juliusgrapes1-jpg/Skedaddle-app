package com.example.skedaddle

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ProfileRead(
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    val bio: String? = null,
    val course: String? = null,
    @SerialName("year_level") val yearLevel: String? = null,
    @SerialName("contact_email") val contactEmail: String? = null
)

@Serializable
internal data class ProfileWrite(
    @SerialName("full_name") val fullName: String,
    @SerialName("student_id") val studentId: String,
    val bio: String,
    val course: String,
    @SerialName("year_level") val yearLevel: String,
    @SerialName("contact_email") val contactEmail: String
)

@Serializable
internal data class SettingsRead(
    @SerialName("text_size") val textSize: String? = null,
    @SerialName("dark_mode") val darkMode: Boolean? = null,
    @SerialName("sound_on") val soundOn: Boolean? = null
)

@Serializable
internal data class SettingsWrite(
    @SerialName("user_id") val userId: String,
    @SerialName("text_size") val textSize: String,
    @SerialName("dark_mode") val darkMode: Boolean,
    @SerialName("sound_on") val soundOn: Boolean
)

private object CloudState {
    var ready = false          // true only after the account's data was loaded
    var pulledFor: String? = null
}

private suspend fun safely(block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // offline or other problem: ignore, the phone copy stays
    }
}

private fun userId(): String? = Supa.client.auth.currentUserOrNull()?.id

private suspend fun pullAll(context: Context, uid: String) {
    // Profile
    val p = Supa.client.from("profiles")
        .select(Columns.list("full_name", "student_id", "bio", "course", "year_level", "contact_email")) {
            filter { eq("id", uid) }
        }
        .decodeSingleOrNull<ProfileRead>()
    if (p != null) {
        if (!p.fullName.isNullOrBlank()) Session.userName = p.fullName
        if (!p.studentId.isNullOrBlank()) Session.studentId = p.studentId
        if (!p.bio.isNullOrBlank()) Session.bio = p.bio
        if (!p.course.isNullOrBlank()) Session.course = p.course
        if (!p.yearLevel.isNullOrBlank()) Session.yearLevel = p.yearLevel
        if (!p.contactEmail.isNullOrBlank()) Session.userEmail = p.contactEmail
    }

    // Settings (only used if this account saved them before)
    val s = Supa.client.from("user_settings")
        .select(Columns.list("text_size", "dark_mode", "sound_on")) {
            filter { eq("user_id", uid) }
        }
        .decodeSingleOrNull<SettingsRead>()
    val size = TextSizeOption.values().firstOrNull { it.name == s?.textSize }
    if (s != null && size != null) {
        AppSettings.textSize = size
        s.darkMode?.let { AppSettings.darkMode = it }
        s.soundOn?.let { SoundSettings.set(context, it) }
    }
}

private suspend fun pushProfile() {
    val uid = userId() ?: return
    // Never save an empty profile (for example right after logging out)
    if (Session.userName.isBlank() || Session.studentId.isBlank()) return
    Supa.client.from("profiles").update(
        ProfileWrite(
            fullName = Session.userName,
            studentId = Session.studentId,
            bio = Session.bio,
            course = Session.course,
            yearLevel = Session.yearLevel,
            contactEmail = Session.userEmail
        )
    ) {
        filter { eq("id", uid) }
    }
}

private suspend fun pushSettings() {
    val uid = userId() ?: return
    Supa.client.from("user_settings").upsert(
        SettingsWrite(
            userId = uid,
            textSize = AppSettings.textSize.name,
            darkMode = AppSettings.darkMode,
            soundOn = SoundSettings.enabled
        )
    )
}

@Composable
fun CloudSync() {
    val context = LocalContext.current

    // When someone logs in: load their profile and settings
    LaunchedEffect(Unit) {
        safely {
            Supa.client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val uid = status.session.user?.id
                        if (uid != null && uid != CloudState.pulledFor) {
                            CloudState.ready = false
                            safely {
                                pullAll(context, uid)
                                CloudState.pulledFor = uid
                                CloudState.ready = true
                                pushProfile()
                                pushSettings()
                            }
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        CloudState.ready = false
                        CloudState.pulledFor = null
                    }
                    else -> {}
                }
            }
        }
    }

    // Save profile changes a moment after the last edit
    LaunchedEffect(Unit) {
        snapshotFlow {
            listOf(
                Session.userName, Session.bio, Session.course,
                Session.yearLevel, Session.userEmail, Session.studentId
            )
        }.collectLatest {
            delay(800)
            if (CloudState.ready) safely { pushProfile() }
        }
    }

    // Save settings changes a moment after the last change
    LaunchedEffect(Unit) {
        snapshotFlow {
            Triple(AppSettings.darkMode, AppSettings.textSize, SoundSettings.enabled)
        }.collectLatest {
            delay(800)
            if (CloudState.ready) safely { pushSettings() }
        }
    }
}