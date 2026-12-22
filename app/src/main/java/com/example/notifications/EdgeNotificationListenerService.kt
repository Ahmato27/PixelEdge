package com.example.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.apps.InstalledAppsRepository
import com.example.ui.components.AppNotificationBadgeStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveMediaSessionState(
  val title: String?,
  val artist: String?,
  val albumArt: ImageBitmap?,
  val packageName: String?,
  val appLabel: String?,
  val isPlaying: Boolean,
)

/**
 * Shared live bridge populated by [EdgeNotificationListenerService] and Android's
 * [MediaSessionManager] to surface real active media track metadata, artwork, and transport
 * controls without coupling UI directly to the system service lifecycle.
 */
object EdgeMediaSessionBridge {
  private val _mediaState = MutableStateFlow<ActiveMediaSessionState?>(null)
  val mediaState: StateFlow<ActiveMediaSessionState?> = _mediaState.asStateFlow()

  private val _listenerConnected = MutableStateFlow(false)
  val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

  private var activeController: MediaController? = null
  private var activeCallback: MediaController.Callback? = null
  @Volatile private var testOverrideActive: Boolean = false

  fun componentName(context: Context): ComponentName =
    ComponentName(context.applicationContext, EdgeNotificationListenerService::class.java)

  fun isNotificationAccessGranted(context: Context): Boolean {
    val component = componentName(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
      val nm =
        runCatching {
          context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        }.getOrNull()
      if (nm != null) {
        val granted = runCatching { nm.isNotificationListenerAccessGranted(component) }.getOrNull()
        if (granted != null) return granted
      }
    }
    val enabledListeners =
      runCatching {
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
      }.getOrNull() ?: return false
    val full = component.flattenToString()
    val short = component.flattenToShortString()
    return enabledListeners.split(":").any { entry ->
      val trimmed = entry.trim()
      trimmed == full || trimmed == short
    }
  }

  fun openNotificationAccessSettings(context: Context) {
    val component = componentName(context)
    val detailIntent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
          putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        }
      } else {
        null
      }
    val fallbackIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    val chosen =
      if (detailIntent != null &&
        runCatching { context.packageManager.resolveActivity(detailIntent, 0) != null }.getOrDefault(false)
      ) {
        detailIntent
      } else {
        fallbackIntent
      }
    chosen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(chosen) }
  }

  internal fun setListenerConnected(connected: Boolean) {
    _listenerConnected.value = connected
    if (!connected) {
      detachActiveController()
      if (!testOverrideActive) {
        _mediaState.value = null
      }
      AppNotificationBadgeStore.clear()
    }
  }

  fun syncActiveSessions(context: Context) {
    if (testOverrideActive) return
    if (!isNotificationAccessGranted(context)) {
      detachActiveController()
      _mediaState.value = null
      return
    }
    val msm =
      runCatching {
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
      }.getOrNull() ?: return
    val controllers =
      runCatching { msm.getActiveSessions(componentName(context)) }.getOrNull() ?: return
    updateControllers(context.applicationContext, controllers)
  }

  internal fun updateControllers(context: Context, controllers: List<MediaController>?) {
    val list = controllers.orEmpty()
    val preferred =
      list.firstOrNull { isPlayingState(it.playbackState?.state) }
        ?: list.firstOrNull {
          val state = it.playbackState?.state
          state == PlaybackState.STATE_PAUSED || state == PlaybackState.STATE_STOPPED
        }
        ?: list.firstOrNull()

    if (preferred == null) {
      detachActiveController()
      _mediaState.value = null
      return
    }

    if (activeController?.sessionToken != preferred.sessionToken) {
      detachActiveController()
      activeController = preferred
      val cb =
        object : MediaController.Callback() {
          override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromController(context, preferred)
          }

          override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromController(context, preferred)
          }

          override fun onSessionDestroyed() {
            if (activeController?.sessionToken == preferred.sessionToken) {
              detachActiveController()
              _mediaState.value = null
              syncActiveSessions(context)
            }
          }
        }
      activeCallback = cb
      runCatching {
        preferred.registerCallback(cb, Handler(Looper.getMainLooper()))
      }
    }

    publishFromController(context, preferred)
  }

  private fun publishFromController(context: Context, controller: MediaController) {
    val metadata = controller.metadata
    val playbackState = controller.playbackState
    val isPlaying = isPlayingState(playbackState?.state)
    val title =
      metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
    val artist =
      metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf { it.isNotBlank() }
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
    val rawBitmap =
      metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    val albumArt = rawBitmap?.let { safeScaledImageBitmap(it, 144) }
    val pkg = controller.packageName
    val appLabel =
      runCatching {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(pkg, 0)
        pm.getApplicationLabel(info).toString().trim().takeIf { it.isNotEmpty() }
      }.getOrNull()

    _mediaState.value =
      ActiveMediaSessionState(
        title = title,
        artist = artist,
        albumArt = albumArt,
        packageName = pkg,
        appLabel = appLabel,
        isPlaying = isPlaying,
      )
  }

  private fun detachActiveController() {
    val ctrl = activeController
    val cb = activeCallback
    if (ctrl != null && cb != null) {
      runCatching { ctrl.unregisterCallback(cb) }
    }
    activeController = null
    activeCallback = null
  }

  fun togglePlayPause(fallbackRepo: InstalledAppsRepository): Boolean {
    val ctrl = activeController
    if (ctrl != null) {
      val playing = isPlayingState(ctrl.playbackState?.state)
      val ok =
        runCatching {
          if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
          true
        }.getOrDefault(false)
      if (ok) return true
    }
    return fallbackRepo.executeSystemActionById("action://play_pause")
  }

  fun skipToNext(fallbackRepo: InstalledAppsRepository): Boolean {
    val ctrl = activeController
    if (ctrl != null) {
      val ok =
        runCatching {
          ctrl.transportControls.skipToNext()
          true
        }.getOrDefault(false)
      if (ok) return true
    }
    return fallbackRepo.executeSystemActionById("action://next_track")
  }

  fun skipToPrevious(fallbackRepo: InstalledAppsRepository): Boolean {
    val ctrl = activeController
    if (ctrl != null) {
      val ok =
        runCatching {
          ctrl.transportControls.skipToPrevious()
          true
        }.getOrDefault(false)
      if (ok) return true
    }
    return fallbackRepo.executeSystemActionById("action://prev_track")
  }

  fun openPlayer(context: Context, fallbackRepo: InstalledAppsRepository): Boolean {
    val ctrl = activeController
    val pending = ctrl?.sessionActivity
    if (pending != null) {
      val launched =
        runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opts =
              ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                  ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            pending.send(context, 0, null, null, null, null, opts.toBundle())
          } else {
            pending.send()
          }
          true
        }.getOrDefault(false)
      if (launched) return true
    }

    val pkg = _mediaState.value?.packageName ?: ctrl?.packageName
    if (!pkg.isNullOrEmpty()) {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
      if (launchIntent != null) {
        launchIntent.addFlags(
          Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )
        if (runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)) {
          return true
        }
      }
    }

    return fallbackRepo.launchDefaultMediaPlayer()
  }

  fun setStateForTesting(state: ActiveMediaSessionState?) {
    testOverrideActive = state != null
    _mediaState.value = state
  }

  private fun isPlayingState(state: Int?): Boolean =
    state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING

  private fun safeScaledImageBitmap(src: Bitmap, maxDimPx: Int): ImageBitmap? {
    return runCatching {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val scaled =
          if (w > maxDimPx || h > maxDimPx) {
            val scale = maxDimPx.toFloat() / maxOf(w, h).toFloat()
            Bitmap.createScaledBitmap(
              src,
              (w * scale).toInt().coerceAtLeast(1),
              (h * scale).toInt().coerceAtLeast(1),
              true,
            )
          } else {
            src
          }
        val safe =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            scaled.config == Bitmap.Config.HARDWARE
          ) {
            scaled.copy(Bitmap.Config.ARGB_8888, false)
          } else {
            scaled
          }
        safe.asImageBitmap()
      }
      .getOrNull()
  }
}

/**
 * Computes per-package notification badge counts from active status bar notifications, skipping
 * our own package, persistent ongoing/foreground service alerts, and redundant group summary rows.
 */
fun computeNotificationBadgeCounts(
  notifications: Array<StatusBarNotification>?,
  ownPackageName: String,
): Map<String, Int> {
  if (notifications.isNullOrEmpty()) return emptyMap()
  val active =
    notifications.filter { sbn ->
      val pkg = sbn.packageName
      val flags = sbn.notification?.flags ?: 0
      pkg.isNotEmpty() &&
        pkg != ownPackageName &&
        (flags and Notification.FLAG_ONGOING_EVENT) == 0 &&
        (flags and Notification.FLAG_FOREGROUND_SERVICE) == 0
    }
  val childGroupKeysByPackage =
    active
      .filter { sbn ->
        val flags = sbn.notification?.flags ?: 0
        (flags and Notification.FLAG_GROUP_SUMMARY) == 0 && !sbn.groupKey.isNullOrEmpty()
      }
      .groupBy { it.packageName }
      .mapValues { (_, list) -> list.mapNotNull { it.groupKey }.toSet() }

  val counts = LinkedHashMap<String, Int>()
  for (sbn in active) {
    val pkg = sbn.packageName
    val notification = sbn.notification ?: continue
    val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
    val hasChildrenInSameGroup =
      isSummary && childGroupKeysByPackage[pkg]?.contains(sbn.groupKey) == true
    if (hasChildrenInSameGroup) continue

    val increment = if (notification.number > 0) notification.number else 1
    counts[pkg] = (counts[pkg] ?: 0) + increment
  }
  return counts
}

/**
 * System [NotificationListenerService] that feeds unread app notification badge counts into
 * [AppNotificationBadgeStore] and tracks active media sessions via [MediaSessionManager].
 */
class EdgeNotificationListenerService : NotificationListenerService() {

  private var mediaSessionManager: MediaSessionManager? = null
  private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

  override fun onListenerConnected() {
    super.onListenerConnected()
    EdgeMediaSessionBridge.setListenerConnected(true)
    refreshBadgeCounts()
    registerMediaSessionListener()
  }

  override fun onListenerDisconnected() {
    unregisterMediaSessionListener()
    EdgeMediaSessionBridge.setListenerConnected(false)
    super.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    refreshBadgeCounts()
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    refreshBadgeCounts()
  }

  override fun onDestroy() {
    unregisterMediaSessionListener()
    super.onDestroy()
  }

  private fun refreshBadgeCounts() {
    val current = runCatching { activeNotifications }.getOrNull()
    val counts = computeNotificationBadgeCounts(current, packageName)
    AppNotificationBadgeStore.setBadgeCounts(counts)
  }

  private fun registerMediaSessionListener() {
    val msm =
      runCatching {
        getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
      }.getOrNull() ?: return
    val component = EdgeMediaSessionBridge.componentName(this)
    unregisterMediaSessionListener()

    val listener =
      MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        EdgeMediaSessionBridge.updateControllers(applicationContext, controllers)
      }
    mediaSessionManager = msm
    activeSessionsListener = listener
    runCatching {
      msm.addOnActiveSessionsChangedListener(
        listener,
        component,
        Handler(Looper.getMainLooper()),
      )
      EdgeMediaSessionBridge.updateControllers(
        applicationContext,
        msm.getActiveSessions(component),
      )
    }
  }

  private fun unregisterMediaSessionListener() {
    val msm = mediaSessionManager
    val listener = activeSessionsListener
    if (msm != null && listener != null) {
      runCatching { msm.removeOnActiveSessionsChangedListener(listener) }
    }
    mediaSessionManager = null
    activeSessionsListener = null
  }
}
