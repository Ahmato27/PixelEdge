package com.example.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import kotlin.math.max

/** Snapshot of the currently active media session discovered via Notification Access. */
data class ActiveMediaInfo(
  val packageName: String,
  val title: String,
  val artist: String,
  val albumArt: Bitmap?,
  val isPlaying: Boolean,
  val canSkipNext: Boolean,
  val canSkipPrevious: Boolean,
  val canPlayPause: Boolean,
)

/**
 * Shared in-process bridge holding live unread notification counts per package and the active
 * media session state published by [EdgeNotificationListenerService].
 */
object NotificationListenerState {

  private val _notificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
  val notificationCounts: StateFlow<Map<String, Int>> = _notificationCounts.asStateFlow()

  private val _activeMedia = MutableStateFlow<ActiveMediaInfo?>(null)
  val activeMedia: StateFlow<ActiveMediaInfo?> = _activeMedia.asStateFlow()

  private val _listenerConnected = MutableStateFlow(false)
  val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

  @Volatile private var serviceRef: WeakReference<EdgeNotificationListenerService>? = null
  @Volatile private var activeController: MediaController? = null

  internal fun attach(service: EdgeNotificationListenerService) {
    serviceRef = WeakReference(service)
    _listenerConnected.value = true
  }

  internal fun detach(service: EdgeNotificationListenerService) {
    if (serviceRef?.get() === service) {
      serviceRef = null
    }
    activeController = null
    _listenerConnected.value = false
    _notificationCounts.value = emptyMap()
    _activeMedia.value = null
  }

  internal fun updateCounts(counts: Map<String, Int>) {
    _notificationCounts.value = counts
  }

  internal fun updateMedia(info: ActiveMediaInfo?, controller: MediaController?) {
    activeController = controller
    _activeMedia.value = info
  }

  /** Forces a fresh read of active notifications & media sessions when the listener is bound. */
  fun refresh() {
    serviceRef?.get()?.refreshAll()
  }

  fun togglePlayPause(): Boolean {
    val controller = activeController ?: return false
    return runCatching {
        val state = controller.playbackState?.state
        val playing =
          state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        if (playing) {
          controller.transportControls.pause()
        } else {
          controller.transportControls.play()
        }
        true
      }
      .getOrDefault(false)
  }

  fun skipNext(): Boolean {
    val controller = activeController ?: return false
    return runCatching {
        controller.transportControls.skipToNext()
        true
      }
      .getOrDefault(false)
  }

  fun skipPrevious(): Boolean {
    val controller = activeController ?: return false
    return runCatching {
        controller.transportControls.skipToPrevious()
        true
      }
      .getOrDefault(false)
  }

  fun openActiveMediaApp(context: Context): Boolean {
    val media = _activeMedia.value ?: return false
    return runCatching {
        val controller = activeController
        val sessionActivity = controller?.sessionActivity
        if (sessionActivity != null) {
          sessionActivity.send()
          return@runCatching true
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(media.packageName)
        if (launchIntent != null) {
          launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          context.startActivity(launchIntent)
          true
        } else {
          false
        }
      }
      .getOrDefault(false)
  }

  /** Returns true if the user has granted Notification Access to PixelEdge in system settings. */
  fun isNotificationAccessEnabled(context: Context): Boolean {
    return runCatching {
        val flat =
          Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return@runCatching false
        val expected = ComponentName(context, EdgeNotificationListenerService::class.java)
        flat.split(":").any { entry ->
          val cn = ComponentName.unflattenFromString(entry)
          cn != null &&
            cn.packageName == expected.packageName &&
            cn.className == expected.className
        }
      }
      .getOrDefault(false)
  }

  /** Opens Android's Notification Access settings screen so the user can enable PixelEdge. */
  fun openNotificationAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }
}

/**
 * Listens for active notifications (for app icon indicator badges) and active [MediaSession]s
 * (for live track info, artwork, and transport controls in the overlay).
 */
class EdgeNotificationListenerService : NotificationListenerService() {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var mediaSessionManager: MediaSessionManager? = null
  private var currentController: MediaController? = null

  private val sessionsChangedListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      bindBestController(controllers.orEmpty())
    }

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onPlaybackStateChanged(state: PlaybackState?) {
        publishControllerState(currentController)
      }

      override fun onMetadataChanged(metadata: MediaMetadata?) {
        publishControllerState(currentController)
      }

      override fun onSessionDestroyed() {
        refreshMediaSessions()
      }
    }

  override fun onListenerConnected() {
    super.onListenerConnected()
    NotificationListenerState.attach(this)
    registerMediaSessionListener()
    refreshAll()
  }

  override fun onListenerDisconnected() {
    unregisterMediaSessionListener()
    NotificationListenerState.detach(this)
    super.onListenerDisconnected()
  }

  override fun onDestroy() {
    unregisterMediaSessionListener()
    NotificationListenerState.detach(this)
    super.onDestroy()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    refreshNotificationCounts()
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    refreshNotificationCounts()
  }

  internal fun refreshAll() {
    refreshNotificationCounts()
    refreshMediaSessions()
  }

  private fun registerMediaSessionListener() {
    runCatching {
      val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
      mediaSessionManager = manager
      val component = ComponentName(this, EdgeNotificationListenerService::class.java)
      manager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
      manager.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
    }
  }

  private fun unregisterMediaSessionListener() {
    runCatching { currentController?.unregisterCallback(controllerCallback) }
    currentController = null
    runCatching {
      mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
    }
    mediaSessionManager = null
  }

  private fun refreshMediaSessions() {
    runCatching {
      val manager =
        mediaSessionManager
          ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)?.also {
            mediaSessionManager = it
          }
          ?: return
      val component = ComponentName(this, EdgeNotificationListenerService::class.java)
      val controllers = manager.getActiveSessions(component)
      bindBestController(controllers)
    }
  }

  private fun bindBestController(controllers: List<MediaController>) {
    val best = selectPreferredController(controllers)
    if (best?.sessionToken != currentController?.sessionToken) {
      runCatching { currentController?.unregisterCallback(controllerCallback) }
      currentController = best
      if (best != null) {
        runCatching { best.registerCallback(controllerCallback, mainHandler) }
      }
    }
    publishControllerState(best)
  }

  private fun selectPreferredController(controllers: List<MediaController>): MediaController? {
    if (controllers.isEmpty()) return null
    val playing =
      controllers.firstOrNull { ctrl ->
        val state = ctrl.playbackState?.state
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
      }
    if (playing != null) return playing

    val pausedWithMeta =
      controllers.firstOrNull { ctrl ->
        val state = ctrl.playbackState?.state
        val hasTitle =
          !ctrl.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
        (state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_CONNECTING) && hasTitle
      }
    if (pausedWithMeta != null) return pausedWithMeta

    return controllers.firstOrNull { ctrl ->
      !ctrl.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
    }
  }

  private fun publishControllerState(controller: MediaController?) {
    if (controller == null) {
      NotificationListenerState.updateMedia(null, null)
      return
    }
    val metadata = controller.metadata
    val playback = controller.playbackState
    val stateCode = playback?.state ?: PlaybackState.STATE_NONE

    if (stateCode == PlaybackState.STATE_STOPPED && metadata == null) {
      NotificationListenerState.updateMedia(null, null)
      return
    }

    val title =
      metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
        ?: appLabelFor(controller.packageName)
    val artist =
      metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf {
          it.isNotBlank()
        }
        ?: appLabelFor(controller.packageName)

    val rawArt =
      metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    val scaledArt = rawArt?.let { scaleArtwork(it, maxPx = 192) }

    val actions = playback?.actions ?: 0L
    val isPlaying =
      stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING
    val canSkipNext =
      actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L
    val canSkipPrevious =
      actions == 0L || (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L
    val canPlayPause =
      actions == 0L ||
        (actions and
          (PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE)) != 0L

    NotificationListenerState.updateMedia(
      ActiveMediaInfo(
        packageName = controller.packageName,
        title = title,
        artist = artist,
        albumArt = scaledArt,
        isPlaying = isPlaying,
        canSkipNext = canSkipNext,
        canSkipPrevious = canSkipPrevious,
        canPlayPause = canPlayPause,
      ),
      controller,
    )
  }

  private fun refreshNotificationCounts() {
    val active = runCatching { activeNotifications }.getOrNull() ?: return
    val selfPackage = packageName
    val counts = LinkedHashMap<String, Int>()
    val groupHasChildren = HashSet<String>()

    for (sbn in active) {
      val notif = sbn.notification ?: continue
      if (sbn.packageName == selfPackage) continue
      val isSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
      if (!isSummary && sbn.groupKey != null) {
        groupHasChildren.add(sbn.groupKey)
      }
    }

    for (sbn in active) {
      val notif = sbn.notification ?: continue
      if (sbn.packageName == selfPackage) continue
      if (sbn.isOngoing) continue
      if (notif.category == Notification.CATEGORY_TRANSPORT) continue
      val isSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
      if (isSummary && sbn.groupKey != null && sbn.groupKey in groupHasChildren) {
        continue
      }
      counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + 1
    }

    NotificationListenerState.updateCounts(counts)
  }

  private fun appLabelFor(pkg: String): String {
    return runCatching {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
      }
      .getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
  }

  private fun scaleArtwork(source: Bitmap, maxPx: Int): Bitmap {
    val largest = max(source.width, source.height)
    if (largest <= maxPx || source.width <= 0 || source.height <= 0) return source
    val scale = maxPx.toFloat() / largest.toFloat()
    val w = (source.width * scale).toInt().coerceAtLeast(1)
    val h = (source.height * scale).toInt().coerceAtLeast(1)
    return runCatching { Bitmap.createScaledBitmap(source, w, h, true) }.getOrDefault(source)
  }
}
