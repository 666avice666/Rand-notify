package dev.eugenem.randnotify.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.eugenem.randnotify.RandNotifyApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

class RandomSoundNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeKeys = ConcurrentHashMap.newKeySet<String>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeKeys.clear()
        runCatching { activeNotifications }
            .getOrNull()
            ?.forEach { activeKeys.add(it.key) }
    }

    override fun onListenerDisconnected() {
        activeKeys.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let { activeKeys.remove(it) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn == null) return

        val key = sbn.key
        val wasAlreadyActive = !activeKeys.add(key)

        val ranking = Ranking()
        val hasRanking = rankingMap?.getRanking(key, ranking) == true
        val importance = if (hasRanking) ranking.importance else null
        val isAmbient = if (hasRanking) ranking.isAmbient else false
        val matchesInterruptionFilter = if (hasRanking) ranking.matchesInterruptionFilter() else null

        val candidate = NotificationCandidate(
            packageName = sbn.packageName,
            ownPackageName = packageName,
            key = key,
            flags = sbn.notification.flags,
            isAlreadyActive = wasAlreadyActive,
            importance = importance,
            isAmbient = isAmbient,
        )

        val app = application as? RandNotifyApp ?: return

        serviceScope.launch {
            val settings = app.soundRepository.getSettingsSnapshot()
            val sounds = app.soundRepository.getSoundsSnapshot()

            val shouldPlay = NotificationFilter.shouldPlaySound(
                isEnabled = settings.isEnabled,
                hasSounds = sounds.isNotEmpty(),
                candidate = candidate,
            )
            if (!shouldPlay) return@launch

            val blockReason = SystemStateChecker.getBlockReason(
                context = applicationContext,
                matchesInterruptionFilter = matchesInterruptionFilter,
            )
            if (blockReason != null) return@launch

            val selected = sounds[Random.nextInt(sounds.size)]
            val soundFile = app.soundRepository.getSoundFile(selected)
            app.playbackManager.playConcurrent(soundFile)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
