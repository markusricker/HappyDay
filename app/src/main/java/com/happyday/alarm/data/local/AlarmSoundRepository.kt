package com.happyday.alarm.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

data class AlarmSoundFile(
    val fileName: String,
    val file: File,
    val sizeBytes: Long
)

class AlarmSoundRepository(private val context: Context) {

    val alarmsDirectory: File
        get() = File(context.filesDir, ALARMS_DIR_NAME).apply {
            if (!exists()) {
                mkdirs()
            }
        }

    fun listMp3Files(): List<AlarmSoundFile> {
        val dir = alarmsDirectory
        val files = dir.listFiles { file ->
            file.isFile &&
                file.length() > 0L &&
                file.name.lowercase().endsWith(".mp3")
        } ?: return emptyList()

        return files
            .sortedBy { it.name.lowercase() }
            .map { file ->
                AlarmSoundFile(
                    fileName = file.name,
                    file = file,
                    sizeBytes = file.length()
                )
            }
    }

    fun resolvePlayableMp3(selectedFileName: String?): File? {
        if (selectedFileName.isNullOrBlank()) {
            return null
        }
        val candidate = File(alarmsDirectory, selectedFileName)
        return if (
            candidate.exists() &&
            candidate.isFile &&
            candidate.length() > 0L &&
            candidate.canonicalPath.startsWith(alarmsDirectory.canonicalPath)
        ) {
            candidate
        } else {
            null
        }
    }

    fun importMp3FromUri(uri: Uri): Result<String> {
        return runCatching {
            val rawName = queryDisplayName(uri)
                ?: "alarm_${System.currentTimeMillis()}.mp3"
            val sanitizedName = sanitizeMp3FileName(rawName)
            val destination = resolveUniqueDestination(sanitizedName)
            val tempFile = File(alarmsDirectory, "${destination.name}.importing")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val copied = input.copyTo(output)
                    output.flush()
                    if (copied <= 0L) {
                        throw IllegalStateException("Selected MP3 file is empty.")
                    }
                }
            } ?: throw IllegalStateException("Unable to read selected MP3 file.")

            if (destination.exists()) {
                destination.delete()
            }
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }

            if (!destination.exists() || destination.length() <= 0L) {
                throw IllegalStateException("Failed to store imported MP3 file.")
            }

            destination.name
        }
    }

    fun deleteMp3File(fileName: String): Boolean {
        val target = File(alarmsDirectory, fileName)
        return if (
            target.exists() &&
            target.isFile &&
            target.canonicalPath.startsWith(alarmsDirectory.canonicalPath)
        ) {
            target.delete()
        } else {
            false
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    return cursor.getString(index)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeMp3FileName(rawName: String): String {
        val cleaned = rawName
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .ifBlank { "alarm_${System.currentTimeMillis()}" }
        return if (cleaned.lowercase().endsWith(".mp3")) {
            cleaned
        } else {
            "$cleaned.mp3"
        }
    }

    private fun resolveUniqueDestination(fileName: String): File {
        val initial = File(alarmsDirectory, fileName)
        if (!initial.exists()) {
            return initial
        }
        val base = fileName.removeSuffix(".mp3").removeSuffix(".MP3")
        var counter = 1
        while (counter < 1000) {
            val candidate = File(alarmsDirectory, "${base}_$counter.mp3")
            if (!candidate.exists()) {
                return candidate
            }
            counter++
        }
        return File(alarmsDirectory, "${base}_${System.currentTimeMillis()}.mp3")
    }

    companion object {
        private const val ALARMS_DIR_NAME = "alarms"
    }
}
