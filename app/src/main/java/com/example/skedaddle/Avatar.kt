package com.example.skedaddle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

private fun avatarInitials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
fun UserAvatar(size: Dp, textSize: TextUnit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uri = Session.photoUri

    val bitmap = remember(uri) {
        if (uri == null) {
            null
        } else {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, options)
                }?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF2F6BF0), Color(0xFF7458F0)))),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Profile photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                avatarInitials(Session.userName),
                color = Color.White,
                fontSize = textSize,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ---------- saving the photo on the phone and online ----------

object AvatarStore {

    private fun prefs(context: Context) =
        context.getSharedPreferences("sked_avatar", Context.MODE_PRIVATE)

    private fun currentFile(context: Context, uid: String): File? {
        val name = prefs(context).getString("file_$uid", null) ?: return null
        val file = File(context.filesDir, name)
        return if (file.exists()) file else null
    }

    // Saves the photo on the phone under a new name and removes the old one
    private fun saveNewFile(context: Context, uid: String, bytes: ByteArray): File {
        val old = currentFile(context, uid)
        val name = "avatar_${uid}_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, name)
        file.writeBytes(bytes)
        prefs(context).edit().putString("file_$uid", name).apply()
        old?.delete()
        return file
    }

    // Shrinks the picked photo to about 512 px and turns it into a small JPEG
    private fun processPhoto(context: Context, uri: Uri): ByteArray? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null

            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (e: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            val scale = 512f / max(bmp.width, bmp.height)
            if (scale < 1f) {
                bmp = Bitmap.createScaledBitmap(
                    bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true
                )
            }
            if (degrees != 0f) {
                val m = Matrix().apply { postRotate(degrees) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun upload(uid: String, bytes: ByteArray) {
        Supa.client.storage.from("avatars").upload("$uid/avatar.jpg", bytes) {
            upsert = true
        }
    }

    // A new photo was picked: shrink it, keep a copy on the phone, upload it
    suspend fun savePicked(context: Context, uri: Uri) {
        val uid = Supa.client.auth.currentUserOrNull()?.id ?: return
        val bytes = withContext(Dispatchers.IO) { processPhoto(context, uri) } ?: return
        val file = withContext(Dispatchers.IO) { saveNewFile(context, uid, bytes) }
        Session.photoUri = Uri.fromFile(file)
        try {
            upload(uid, bytes)
            prefs(context).edit().putBoolean("pending_$uid", false).apply()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // offline: try again at the next login
            prefs(context).edit().putBoolean("pending_$uid", true).apply()
        }
    }

    // After login: show the saved copy, then fetch the online photo
    suspend fun pull(context: Context, uid: String) {
        val local = currentFile(context, uid)
        if (local != null) Session.photoUri = Uri.fromFile(local)

        try {
            if (local != null && prefs(context).getBoolean("pending_$uid", false)) {
                upload(uid, local.readBytes())
                prefs(context).edit().putBoolean("pending_$uid", false).apply()
                return
            }
            val bytes = Supa.client.storage.from("avatars").downloadAuthenticated("$uid/avatar.jpg")
            if (local == null || !local.readBytes().contentEquals(bytes)) {
                val file = withContext(Dispatchers.IO) { saveNewFile(context, uid, bytes) }
                Session.photoUri = Uri.fromFile(file)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // no online photo yet, or offline: keep what we have
        }
    }
}

// Put this once in MainActivity
@Composable
fun AvatarSync() {
    val context = LocalContext.current

    // When someone logs in: load their photo
    LaunchedEffect(Unit) {
        var pulledFor: String? = null
        try {
            Supa.client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val uid = status.session.user?.id
                        if (uid != null && uid != pulledFor) {
                            pulledFor = uid
                            AvatarStore.pull(context, uid)
                        }
                    }
                    is SessionStatus.NotAuthenticated -> pulledFor = null
                    else -> {}
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore
        }
    }

    // When a new photo is picked in Profile: save and upload it
    LaunchedEffect(Unit) {
        try {
            snapshotFlow { Session.photoUri }.collect { uri ->
                if (uri != null && uri.scheme != "file") {
                    AvatarStore.savePicked(context, uri)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // ignore
        }
    }
}