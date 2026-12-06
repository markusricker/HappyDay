package com.happyday.alarm.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream

data class AlarmSoundFile(
    val fileName: String,
    val file: File,
    val sizeBytes: Long
)

class AlarmSoundRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(
        "happyday_bundled_alarms",
        Context.MODE_PRIVATE
    )

    private val _alarmFiles = MutableStateFlow<List<AlarmSoundFile>>(emptyList())
    val alarmFiles: StateFlow<List<AlarmSoundFile>> = _alarmFiles.asStateFlow()

    val alarmsDirectory: File
        get() = File(context.filesDir, ALARMS_DIR_NAME).apply {
            if (!exists()) {
                mkdirs()
            }
        }

    init {
        refreshList()
    }

    fun refreshList() {
        _alarmFiles.value = listMp3Files()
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

    /**
     * Copies any newly bundled .mp3 files from APK assets/alarms/ into filesDir/alarms/.
     * Returns the first bundled filename if this is the initial default setup, else null.
     */
    @Synchronized
    fun syncBundledAlarms(): String? {
        val assetNames = runCatching {
            context.assets.list(BUNDLED_ASSETS_DIR)?.toList().orEmpty()
        }.getOrDefault(emptyList())
            .filter { it.lowercase().endsWith(".mp3") }
            .sortedBy { it.lowercase() }

        val previouslySynced = prefs.getStringSet(KEY_SYNCED_ASSETS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        var copiedAny = false
        for (assetName in assetNames) {
            val safeName = sanitizeMp3FileName(assetName)
            val destFile = File(alarmsDirectory, safeName)

            val alreadySynced = assetName in previouslySynced
            if (!alreadySynced || !destFile.exists() || destFile.length() == 0L) {
                if (!alreadySynced) {
                    val tempFile = File(alarmsDirectory, "$safeName.bundled_tmp")
                    val success = runCatching {
                        context.assets.open("$BUNDLED_ASSETS_DIR/$assetName").use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val bytes = input.copyTo(output)
                                output.flush()
                                bytes > 0L
                            }
                        }
                    }.getOrDefault(false)

                    if (success && tempFile.exists() && tempFile.length() > 0L) {
                        if (destFile.exists()) {
                            destFile.delete()
                        }
                        if (!tempFile.renameTo(destFile)) {
                            tempFile.copyTo(destFile, overwrite = true)
                            tempFile.delete()
                        }
                        previouslySynced.add(assetName)
                        copiedAny = true
                    } else {
                        tempFile.delete()
                    }
                }
            }
        }

        if (copiedAny) {
            prefs.edit().putStringSet(KEY_SYNCED_ASSETS, previouslySynced).apply()
        }

        refreshList()

        val initialDefaultApplied = prefs.getBoolean(KEY_INITIAL_DEFAULT_APPLIED, false)
        if (!initialDefaultApplied && assetNames.isNotEmpty()) {
            prefs.edit().putBoolean(KEY_INITIAL_DEFAULT_APPLIED, true).apply()
            val firstSafeName = sanitizeMp3FileName(assetNames.first())
            if (File(alarmsDirectory, firstSafeName).exists()) {
                return firstSafeName
            }
        }

        return null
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

            refreshList()
            destination.name
        }
    }

    fun deleteMp3File(fileName: String): Boolean {
        val target = File(alarmsDirectory, fileName)
        val deleted = if (
            target.exists() &&
            target.isFile &&
            target.canonicalPath.startsWith(alarmsDirectory.canonicalPath)
        ) {
            target.delete()
        } else {
            false
        }
        if (deleted) {
            refreshList()
        }
        return deleted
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
        private const val BUNDLED_ASSETS_DIR = "alarms"
        private const val KEY_SYNCED_ASSETS = "synced_assets"
        private const val KEY_INITIAL_DEFAULT_APPLIED = "initial_default_applied"
    }
}
