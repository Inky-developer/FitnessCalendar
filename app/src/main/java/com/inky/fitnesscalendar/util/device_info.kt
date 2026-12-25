package com.inky.fitnesscalendar.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private val deviceIdMutex = Mutex()

/**
 * Returns a random id unique per device
 */
suspend fun getDeviceId(context: Context): String = deviceIdMutex.withLock {
    withContext(Dispatchers.IO) {
        val file = File(context.noBackupFilesDir, DEVICE_ID_FILE)
        val existingId = if (file.exists()) file.readText() else ""

        existingId.ifBlank {
            UUID.randomUUID().toString().also(file::writeText)
        }
    }
}
