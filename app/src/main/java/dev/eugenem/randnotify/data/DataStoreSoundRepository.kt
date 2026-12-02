package dev.eugenem.randnotify.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.eugenem.randnotify.model.AppSettings
import dev.eugenem.randnotify.model.SoundItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

private val Context.randNotifyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rand_notify_preferences",
)

class DataStoreSoundRepository(
    private val context: Context,
) : SoundRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val soundsDir: File
        get() = File(context.filesDir, SOUNDS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    override val sounds: Flow<List<SoundItem>> = context.randNotifyDataStore.data.map { prefs ->
        decodeSounds(prefs[KEY_SOUNDS_JSON])
    }

    override val settings: Flow<AppSettings> = context.randNotifyDataStore.data.map { prefs ->
        AppSettings(
            isEnabled = prefs[KEY_IS_ENABLED] ?: true,
            isOnboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
        )
    }

    override suspend fun getSoundsSnapshot(): List<SoundItem> = sounds.first()

    override suspend fun getSettingsSnapshot(): AppSettings = settings.first()

    override suspend fun setEnabled(enabled: Boolean) {
        context.randNotifyDataStore.edit { prefs ->
            prefs[KEY_IS_ENABLED] = enabled
        }
    }

    override suspend fun completeOnboarding() {
        context.randNotifyDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = true
            prefs[KEY_IS_ENABLED] = true
        }
    }

    override suspend fun importSounds(uris: List<Uri>): ImportResult = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext ImportResult(0, 0)

        val imported = mutableListOf<SoundItem>()
        var skipped = 0

        for (uri in uris) {
            val item = importSingleSound(uri)
            if (item != null) {
                imported.add(item)
            } else {
                skipped++
            }
        }

        if (imported.isNotEmpty()) {
            context.randNotifyDataStore.edit { prefs ->
                val existing = decodeSounds(prefs[KEY_SOUNDS_JSON])
                val updated = (imported + existing).sortedByDescending { it.addedAt }
                prefs[KEY_SOUNDS_JSON] = json.encodeToString(updated)
            }
        }

        ImportResult(importedCount = imported.size, skippedCount = skipped)
    }

    override suspend fun removeSoundMetadata(id: String): SoundItem? {
        var removed: SoundItem? = null
        context.randNotifyDataStore.edit { prefs ->
            val current = decodeSounds(prefs[KEY_SOUNDS_JSON])
            val target = current.firstOrNull { it.id == id } ?: return@edit
            removed = target
            val updated = current.filterNot { it.id == id }
            prefs[KEY_SOUNDS_JSON] = json.encodeToString(updated)
        }
        return removed
    }

    override suspend fun restoreSoundMetadata(item: SoundItem) {
        context.randNotifyDataStore.edit { prefs ->
            val current = decodeSounds(prefs[KEY_SOUNDS_JSON])
            if (current.any { it.id == item.id }) return@edit
            val updated = (current + item).sortedByDescending { it.addedAt }
            prefs[KEY_SOUNDS_JSON] = json.encodeToString(updated)
        }
    }

    override suspend fun deleteSoundFile(fileName: String) = withContext(Dispatchers.IO) {
        val file = File(soundsDir, fileName)
        if (file.exists()) {
            runCatching { file.delete() }
        }
        Unit
    }

    override suspend fun cleanupOrphanFiles() {
        withContext(Dispatchers.IO) {
            val knownFiles = getSoundsSnapshot().map { it.fileName }.toSet()
            soundsDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name !in knownFiles) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    override fun getSoundFile(item: SoundItem): File = File(soundsDir, item.fileName)

    private fun importSingleSound(uri: Uri): SoundItem? {
        val displayName = resolveDisplayName(uri)
        val extension = resolveSupportedExtension(uri, displayName) ?: return null

        val id = UUID.randomUUID().toString()
        val fileName = "$id.$extension"
        val destFile = File(soundsDir, fileName)

        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            true
        }.getOrDefault(false)

        if (!copied || !destFile.exists() || destFile.length() == 0L) {
            runCatching { destFile.delete() }
            return null
        }

        val durationMs = extractValidAudioDuration(destFile)
        if (durationMs == null) {
            runCatching { destFile.delete() }
            return null
        }

        return SoundItem(
            id = id,
            displayName = displayName,
            fileName = fileName,
            durationMs = durationMs,
            addedAt = System.currentTimeMillis(),
        )
    }

    private fun resolveDisplayName(uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()

        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Sound"
    }

    private fun resolveSupportedExtension(uri: Uri, displayName: String): String? {
        val nameExt = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (nameExt in SUPPORTED_EXTENSIONS) {
            return nameExt
        }

        val mimeType = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT)
        val mapped = when (mimeType) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/ogg", "application/ogg" -> "ogg"
            "audio/opus" -> "opus"
            "audio/wav", "audio/x-wav", "audio/vnd.wave" -> "wav"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/aac", "audio/x-aac", "audio/aacp" -> "aac"
            "audio/flac", "audio/x-flac" -> "flac"
            else -> mimeType?.let {
                MimeTypeMap.getSingleton().getExtensionFromMimeType(it)?.lowercase(Locale.ROOT)
            }
        }

        return mapped?.takeIf { it in SUPPORTED_EXTENSIONS }
    }

    private fun extractValidAudioDuration(file: File): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val duration = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            val hasAudio = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)

            when {
                duration != null && duration > 0L -> duration
                hasAudio.equals("yes", ignoreCase = true) -> 0L
                else -> null
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeSounds(raw: String?): List<SoundItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<SoundItem>>(raw)
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val SOUNDS_DIR_NAME = "sounds"
        private val KEY_SOUNDS_JSON = stringPreferencesKey("sounds_json")
        private val KEY_IS_ENABLED = booleanPreferencesKey("is_enabled")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        val SUPPORTED_EXTENSIONS = setOf("mp3", "ogg", "wav", "m4a", "aac", "flac", "opus")
    }
}
