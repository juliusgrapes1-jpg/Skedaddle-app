package com.example.skedaddle

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object Session {
    var userName by mutableStateOf("")
    var userEmail by mutableStateOf("")
    var bio by mutableStateOf("")
    var course by mutableStateOf("")
    var yearLevel by mutableStateOf("")
    var studentId by mutableStateOf("")
    var photoUri by mutableStateOf<Uri?>(null)

    fun clearProfile() {
        bio = ""
        course = ""
        yearLevel = ""
        studentId = ""
        photoUri = null
    }
}