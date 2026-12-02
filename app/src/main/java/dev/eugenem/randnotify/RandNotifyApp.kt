package dev.eugenem.randnotify

import android.app.Application
import dev.eugenem.randnotify.audio.SoundPlaybackManager
import dev.eugenem.randnotify.data.DataStoreSoundRepository
import dev.eugenem.randnotify.data.SoundRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RandNotifyApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var soundRepository: SoundRepository
        private set

    lateinit var playbackManager: SoundPlaybackManager
        private set

    override fun onCreate() {
        super.onCreate()
        soundRepository = DataStoreSoundRepository(applicationContext)
        playbackManager = SoundPlaybackManager(applicationContext)
        appScope.launch {
            soundRepository.cleanupOrphanFiles()
        }
    }
}
