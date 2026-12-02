package dev.eugenem.randnotify.audio

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import android.media.AudioAttributes as AndroidAudioAttributes
import androidx.media3.common.AudioAttributes as Media3AudioAttributes

class SoundPlaybackManager(
    private val context: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val activePlayers = mutableSetOf<ExoPlayer>()
    private var notificationFocusRequest: AudioFocusRequest? = null

    private var previewPlayer: ExoPlayer? = null
    private val _playingPreviewId = MutableStateFlow<String?>(null)
    val playingPreviewId: StateFlow<String?> = _playingPreviewId.asStateFlow()

    fun playConcurrent(file: File) {
        runOnMain {
            if (!file.exists()) return@runOnMain
            if (activePlayers.size >= MAX_CONCURRENT_STREAMS) return@runOnMain

            val player = ExoPlayer.Builder(context).build()
            val attrs = Media3AudioAttributes.Builder()
                .setUsage(C.USAGE_NOTIFICATION)
                .setContentType(C.AUDIO_CONTENT_TYPE_SONIFICATION)
                .build()

            // handleAudioFocus = false prevents a new stream from pausing existing overlapping streams.
            player.setAudioAttributes(attrs, false)

            val wasEmpty = activePlayers.isEmpty()
            activePlayers.add(player)
            if (wasEmpty) {
                requestNotificationDuckFocus()
            }

            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        releaseConcurrentPlayer(player)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    releaseConcurrentPlayer(player)
                }
            })

            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            player.play()
        }
    }

    fun togglePreview(soundId: String, file: File) {
        runOnMain {
            if (_playingPreviewId.value == soundId) {
                stopPreviewInternal()
                return@runOnMain
            }

            stopPreviewInternal()
            if (!file.exists()) return@runOnMain

            val player = ExoPlayer.Builder(context).build()
            val attrs = Media3AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
            player.setAudioAttributes(attrs, true)

            previewPlayer = player
            _playingPreviewId.value = soundId

            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        if (previewPlayer === player) {
                            stopPreviewInternal()
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (previewPlayer === player) {
                        stopPreviewInternal()
                    }
                }
            })

            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            player.play()
        }
    }

    fun stopPreview() {
        runOnMain {
            stopPreviewInternal()
        }
    }

    private fun stopPreviewInternal() {
        previewPlayer?.let { player ->
            runCatching {
                player.stop()
                player.release()
            }
        }
        previewPlayer = null
        _playingPreviewId.value = null
    }

    private fun releaseConcurrentPlayer(player: ExoPlayer) {
        if (activePlayers.remove(player)) {
            runCatching { player.release() }
            if (activePlayers.isEmpty()) {
                abandonNotificationDuckFocus()
            }
        }
    }

    private fun requestNotificationDuckFocus() {
        val attrs = AndroidAudioAttributes.Builder()
            .setUsage(AndroidAudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AndroidAudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { /* Ducking managed centrally across overlapping streams */ }
            .build()
        notificationFocusRequest = request
        runCatching { audioManager.requestAudioFocus(request) }
    }

    private fun abandonNotificationDuckFocus() {
        notificationFocusRequest?.let { request ->
            runCatching { audioManager.abandonAudioFocusRequest(request) }
            notificationFocusRequest = null
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        const val MAX_CONCURRENT_STREAMS = 8
    }
}
