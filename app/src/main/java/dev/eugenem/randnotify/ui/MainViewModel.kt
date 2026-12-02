package dev.eugenem.randnotify.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.eugenem.randnotify.RandNotifyApp
import dev.eugenem.randnotify.model.SoundItem
import dev.eugenem.randnotify.service.PlaybackBlockReason
import dev.eugenem.randnotify.service.SystemStateChecker
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class MainUiState(
    val isLoaded: Boolean = false,
    val isOnboardingCompleted: Boolean = false,
    val isEnabled: Boolean = true,
    val hasNotificationAccess: Boolean = false,
    val sounds: List<SoundItem> = emptyList(),
    val playingPreviewId: String? = null,
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShowUndoDelete(val item: SoundItem) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RandNotifyApp
    private val repository = app.soundRepository
    private val playbackManager = app.playbackManager

    private val hasNotificationAccess = MutableStateFlow(
        SystemStateChecker.isNotificationAccessGranted(application),
    )

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var pendingDeletedItem: SoundItem? = null

    val uiState: StateFlow<MainUiState> = combine(
        repository.settings,
        repository.sounds,
        playbackManager.playingPreviewId,
        hasNotificationAccess,
    ) { settings, sounds, previewId, hasAccess ->
        MainUiState(
            isLoaded = true,
            isOnboardingCompleted = settings.isOnboardingCompleted,
            isEnabled = settings.isEnabled,
            hasNotificationAccess = hasAccess,
            sounds = sounds,
            playingPreviewId = previewId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(),
    )

    fun refreshNotificationAccess() {
        hasNotificationAccess.value = SystemStateChecker.isNotificationAccessGranted(app)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.completeOnboarding()
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(enabled)
        }
    }

    fun importSounds(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val result = repository.importSounds(uris)
            if (result.skippedCount > 0) {
                val fileWord = if (result.skippedCount == 1) "file" else "files"
                val message = if (result.importedCount > 0) {
                    "Added ${result.importedCount}, skipped ${result.skippedCount} unsupported $fileWord"
                } else {
                    "Skipped ${result.skippedCount} unsupported $fileWord"
                }
                _events.send(UiEvent.ShowMessage(message))
            }
        }
    }

    fun togglePreview(item: SoundItem) {
        playbackManager.togglePreview(item.id, repository.getSoundFile(item))
    }

    fun stopPreview() {
        playbackManager.stopPreview()
    }

    fun testRandomSound() {
        val currentSounds = uiState.value.sounds
        if (currentSounds.isEmpty()) return

        val blockReason = SystemStateChecker.getBlockReason(app, matchesInterruptionFilter = null)
        if (blockReason != null) {
            val msg = when (blockReason) {
                PlaybackBlockReason.RINGER_NOT_NORMAL -> "Phone is in Silent/Vibrate mode"
                PlaybackBlockReason.NOTIFICATION_VOLUME_ZERO -> "Notification volume is muted"
                PlaybackBlockReason.DO_NOT_DISTURB -> "Do Not Disturb is active"
                PlaybackBlockReason.ACTIVE_CALL -> "Phone is in an active call"
            }
            viewModelScope.launch {
                _events.send(UiEvent.ShowMessage(msg))
            }
            return
        }

        val chosen = currentSounds[Random.nextInt(currentSounds.size)]
        playbackManager.playConcurrent(repository.getSoundFile(chosen))
    }

    fun deleteSound(item: SoundItem) {
        viewModelScope.launch {
            if (playbackManager.playingPreviewId.value == item.id) {
                playbackManager.stopPreview()
            }
            pendingDeletedItem?.let { previous ->
                if (previous.id != item.id) {
                    repository.deleteSoundFile(previous.fileName)
                }
            }
            val removed = repository.removeSoundMetadata(item.id)
            if (removed != null) {
                pendingDeletedItem = removed
                _events.send(UiEvent.ShowUndoDelete(removed))
            }
        }
    }

    fun undoDelete(item: SoundItem) {
        viewModelScope.launch {
            if (pendingDeletedItem?.id == item.id) {
                pendingDeletedItem = null
                repository.restoreSoundMetadata(item)
            }
        }
    }

    fun commitDelete(item: SoundItem) {
        viewModelScope.launch {
            if (pendingDeletedItem?.id == item.id) {
                pendingDeletedItem = null
                repository.deleteSoundFile(item.fileName)
            }
        }
    }

    override fun onCleared() {
        playbackManager.stopPreview()
        super.onCleared()
    }
}
