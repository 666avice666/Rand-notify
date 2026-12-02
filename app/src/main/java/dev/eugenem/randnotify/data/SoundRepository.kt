package dev.eugenem.randnotify.data

import android.net.Uri
import dev.eugenem.randnotify.model.AppSettings
import dev.eugenem.randnotify.model.SoundItem
import kotlinx.coroutines.flow.Flow
import java.io.File

data class ImportResult(
    val importedCount: Int,
    val skippedCount: Int,
)

interface SoundRepository {
    val sounds: Flow<List<SoundItem>>
    val settings: Flow<AppSettings>

    suspend fun getSoundsSnapshot(): List<SoundItem>
    suspend fun getSettingsSnapshot(): AppSettings

    suspend fun setEnabled(enabled: Boolean)
    suspend fun completeOnboarding()

    suspend fun importSounds(uris: List<Uri>): ImportResult
    suspend fun removeSoundMetadata(id: String): SoundItem?
    suspend fun restoreSoundMetadata(item: SoundItem)
    suspend fun deleteSoundFile(fileName: String)
    suspend fun cleanupOrphanFiles()

    fun getSoundFile(item: SoundItem): File
}
