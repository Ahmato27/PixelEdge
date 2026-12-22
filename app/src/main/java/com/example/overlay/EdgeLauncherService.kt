package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.view.ViewCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EdgeDockGraph
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.HandleStyle
import com.example.ui.components.EdgeTriggerHandle
import com.example.ui.components.SideLauncherOverlay
import com.example.ui.theme.EdgeDockTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class EdgeLauncherService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var windowManager: WindowManager

  private var handleView: ComposeView? = null
  private var handleLifecycle: OverlayLifecycleOwner? = null
  private var handleParams: WindowManager.LayoutParams? = null

  private var drawerView: ViewGroup? = null
  private var drawerLifecycle: OverlayLifecycleOwner? = null
  private var isDrawerShowing by mutableStateOf(false)
  private var isDrawerAttached by mutableStateOf(false)

  private var openSlidersSignal by mutableIntStateOf(0)

  private var latestConfig by mutableStateOf(EdgeLauncherConfig())
  private var isLandscape by mutableStateOf(false)

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    createNotificationChannel()

    val notification = buildNotification(latestConfig)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    if (!Settings.canDrawOverlays(this)) {
      stopSelf()
      return
    }

    val repo = EdgeDockGraph.getRepository(this)
    serviceScope.launch { repo.ensureSeededIfEmpty() }

    syncHandleForOrientation(latestConfig, isLandscape)

    serviceScope.launch {
      repo.configRepository.configFlow.collectLatest { config ->
        latestConfig = config
        syncHandleForOrientation(config, isLandscape)
        updateDrawerBlur(config, isDrawerShowing)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(config))
      }
    }
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    val nowLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
    isLandscape = nowLandscape
    syncHandleForOrientation(latestConfig, nowLandscape)
    updateDrawerLayoutParams()
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(NOTIFICATION_ID, buildNotification(latestConfig))
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        val repo = EdgeDockGraph.getRepository(this)
        serviceScope.launch {
          repo.configRepository.updateConfig { it.copy(systemOverlayEnabled = false) }
          stopSelf()
        }
      }
      ACTION_OPEN_DRAWER -> openDrawer()
    }
    return START_STICKY
  }

  private fun attachEdgeHandle() {
    if (handleView != null) return
    val repo = EdgeDockGraph.getRepository(this)
    val lifecycleOwner = OverlayLifecycleOwner()
    val view =
      ComposeView(this).apply {
        lifecycleOwner.attachToView(this)
        setContent {
          val config by repo.configRepository.configFlow.collectAsState(initial = latestConfig)
          EdgeDockTheme(themeMode = config.themeMode) {
            EdgeTriggerHandle(
              config = config,
              onTriggerOnce = { openDrawer() },
              accessibilityLabel = getString(R.string.cd_edge_handle),
            )
          }
        }
      }

    val params = createHandleLayoutParams(latestConfig)
    view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
      applySystemGestureExclusion(view, latestConfig)
    }
    lifecycleOwner.onCreateAndResume()
    runCatching { windowManager.addView(view, params) }
      .onSuccess {
        handleView = view
        handleLifecycle = lifecycleOwner
        handleParams = params
        applySystemGestureExclusion(view, latestConfig)
      }
      .onFailure { lifecycleOwner.onDestroy() }
  }

  private fun realScreenBounds(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.maximumWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val dm = android.util.DisplayMetrics()
      @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealMetrics(dm)
      dm.widthPixels to dm.heightPixels
    }
  }

  private fun createHandleLayoutParams(
    config: EdgeLauncherConfig,
    landscape: Boolean = isLandscape,
  ): WindowManager.LayoutParams {
    val density = resources.displayMetrics.density
    val (_, screenHeightPx) = realScreenBounds()
    val isGlow = config.handleStyle == HandleStyle.GLOW_BAR
    val activeHeightDp = config.effectiveHandleHeightDp(landscape)
    val rawHeightPx = ((activeHeightDp + if (isGlow) 36 else 0) * density).toInt()
    val maxSafeHeightPx = (screenHeightPx - (if (landscape) 12 else 24) * density).toInt().coerceAtLeast(1)
    val handleHeightPx = rawHeightPx.coerceAtMost(maxSafeHeightPx)
    val handleWidthPx = ((if (isGlow) 64 else 40) * density).toInt()
    val safePadPx =
      if (handleHeightPx + (24 * density).toInt() <= screenHeightPx) (12 * density).toInt() else 0
    val centerY = (screenHeightPx * config.effectiveVerticalPosition(landscape)).toInt()
    val maxTopY = (screenHeightPx - handleHeightPx - safePadPx).coerceAtLeast(safePadPx)
    val yOffset = (centerY - handleHeightPx / 2).coerceIn(safePadPx, maxTopY)

    val gravity =
      if (config.effectiveEdgeSide(landscape) == EdgeSide.LEFT) {
        Gravity.TOP or Gravity.START
      } else {
        Gravity.TOP or Gravity.END
      }

    return WindowManager.LayoutParams(
        handleWidthPx,
        handleHeightPx,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
      )
      .apply {
        this.gravity = gravity
        this.x = 0
        this.y = yOffset
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          fitInsetsTypes = 0
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }
  }

  private fun updateHandleLayoutParams(
    config: EdgeLauncherConfig,
    landscape: Boolean = isLandscape,
  ) {
    val view = handleView ?: return
    val updated = createHandleLayoutParams(config, landscape)
    handleParams = updated
    if (view.isAttachedToWindow) {
      runCatching { windowManager.updateViewLayout(view, updated) }
      applySystemGestureExclusion(view, config)
    }
  }

  private fun desiredBlurRadiusPx(config: EdgeLauncherConfig, showing: Boolean): Int {
    if (!showing || !config.backgroundBlurEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      return 0
    }
    val blurEnabled = runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
    if (!blurEnabled) return 0
    val radiusDp = 42f * config.backgroundBlurIntensity.coerceIn(0.05f, 1.0f)
    return (radiusDp * resources.displayMetrics.density).toInt().coerceIn(0, 120)
  }

  private fun updateDrawerBlur(config: EdgeLauncherConfig, showing: Boolean) {
    val view = drawerView ?: return
    if (!view.isAttachedToWindow || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val lp = (view.layoutParams as? WindowManager.LayoutParams) ?: return
    val radiusPx = desiredBlurRadiusPx(config, showing)
    if (radiusPx > 0) {
      lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
      lp.blurBehindRadius = radiusPx
    } else {
      lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
      lp.blurBehindRadius = 0
    }
    runCatching { windowManager.updateViewLayout(view, lp) }
  }

  private fun updateDrawerLayoutParams() {
    val view = drawerView ?: return
    if (!view.isAttachedToWindow) return
    val (realW, realH) = realScreenBounds()
    val updated =
      (view.layoutParams as? WindowManager.LayoutParams)?.apply {
        width = realW
        height = realH
      } ?: return
    runCatching { windowManager.updateViewLayout(view, updated) }
  }

  private fun applySystemGestureExclusion(view: ComposeView, config: EdgeLauncherConfig) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val rects =
      if (config.overrideBackGesture && view.width > 0 && view.height > 0) {
        val maxHeightPx = (200 * resources.displayMetrics.density).toInt()
        val clampedH = view.height.coerceAtMost(maxHeightPx)
        val top = ((view.height - clampedH) / 2).coerceAtLeast(0)
        listOf(Rect(0, top, view.width, top + clampedH))
      } else {
        emptyList()
      }
    runCatching { ViewCompat.setSystemGestureExclusionRects(view, rects) }
  }

  private fun syncHandleForOrientation(config: EdgeLauncherConfig, landscape: Boolean) {
    if (config.isSidebarHiddenIn(landscape)) {
      closeDrawer()
      detachEdgeHandle()
    } else if (handleView == null) {
      attachEdgeHandle()
    } else {
      updateHandleLayoutParams(config, landscape)
    }
  }

  private fun detachEdgeHandle() {
    handleView?.let { v ->
      if (v.isAttachedToWindow) {
        runCatching { windowManager.removeViewImmediate(v) }
      }
    }
    handleLifecycle?.onDestroy()
    handleView = null
    handleLifecycle = null
    handleParams = null
  }

  private fun openDrawer() {
    if (latestConfig.isSidebarHiddenIn(isLandscape)) return
    if (isDrawerAttached) {
      isDrawerShowing = true
      return
    }
    val repo = EdgeDockGraph.getRepository(this)
    val lifecycleOwner = OverlayLifecycleOwner(onBackPressedFallback = { closeDrawer() })

    val composeView =
      ComposeView(this).apply {
        setContent {
          val config by repo.configRepository.configFlow.collectAsState(initial = latestConfig)
          val pages by repo.pagesFlow.collectAsState(initial = emptyList())

          LaunchedEffect(Unit) { isDrawerShowing = true }

          EdgeDockTheme(themeMode = config.themeMode) {
            SideLauncherOverlay(
              visible = isDrawerShowing,
              config = config,
              pages = pages,
              appsRepository = repo.appsRepository,
              onLaunchShortcut = { item ->
                val isInstant = repo.appsRepository.isInstantSystemAction(item)
                repo.appsRepository.launchShortcut(item)
                if (config.autoCloseOnLaunch && !isInstant) {
                  closeDrawer()
                }
              },
              onDismiss = { closeDrawer() },
              onOpenSidebarSettings = {
                closeDrawer()
                val settingsIntent =
                  Intent(this@EdgeLauncherService, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.ROUTE_GESTURE)
                    addFlags(
                      Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                  }
                runCatching { startActivity(settingsIntent) }
              },
              openSlidersSignal = openSlidersSignal,
            )
          }
        }
      }

    val container =
      object : FrameLayout(this) {
          private var hadWindowFocus = false

          override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
            super.onWindowFocusChanged(hasWindowFocus)
            if (hasWindowFocus) {
              hadWindowFocus = true
            } else if (hadWindowFocus && isDrawerShowing) {
              closeDrawer()
            }
          }

          override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
              lifecycleOwner.onBackPressedDispatcher.onBackPressed()
              return true
            }
            return super.dispatchKeyEvent(event)
          }
        }
        .apply {
          isFocusableInTouchMode = true
          lifecycleOwner.attachToView(this)
          addView(
            composeView,
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            ),
          )
        }

    val (realW, realH) = realScreenBounds()
    val params =
      WindowManager.LayoutParams(
        realW,
        realH,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
      ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 0
        y = 0
        @Suppress("DEPRECATION")
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val blurPx = desiredBlurRadiusPx(latestConfig, true)
          if (blurPx > 0) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            blurBehindRadius = blurPx
          }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          fitInsetsTypes = 0
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }

    lifecycleOwner.onCreateAndResume()
    runCatching { windowManager.addView(container, params) }
      .onSuccess {
        drawerView = container
        drawerLifecycle = lifecycleOwner
        isDrawerAttached = true
        isDrawerShowing = true
      }
      .onFailure { lifecycleOwner.onDestroy() }
  }

  private fun closeDrawer() {
    if (!isDrawerAttached) return
    isDrawerShowing = false
    updateDrawerBlur(latestConfig, false)
    serviceScope.launch {
      delay(360L)
      if (!isDrawerShowing) {
        detachDrawer()
      }
    }
  }

  private fun detachDrawer() {
    drawerView?.let { v ->
      if (v.isAttachedToWindow) {
        runCatching { windowManager.removeViewImmediate(v) }
      }
    }
    drawerLifecycle?.onDestroy()
    drawerView = null
    drawerLifecycle = null
    isDrawerAttached = false
  }

  override fun onDestroy() {
    detachDrawer()
    detachEdgeHandle()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply { description = getString(R.string.notification_channel_desc) }
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(config: EdgeLauncherConfig): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        10,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val stopIntent =
      PendingIntent.getService(
        this,
        11,
        Intent(this, EdgeLauncherService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val sideText = if (config.effectiveEdgeSide(isLandscape) == EdgeSide.LEFT) "left" else "right"
    val bodyText =
      if (config.isSidebarHiddenIn(isLandscape)) {
        getString(R.string.notification_text_hidden_landscape)
      } else {
        getString(R.string.notification_text, sideText)
      }
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notif_edge)
      .setContentTitle(getString(R.string.notification_title))
      .setContentText(bodyText)
      .setContentIntent(openIntent)
      .setOngoing(true)
      .setSilent(true)
      .addAction(0, getString(R.string.notification_action_stop), stopIntent)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "edgedock_trigger_channel"
    private const val NOTIFICATION_ID = 4001
    const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
    const val ACTION_OPEN_DRAWER = "com.example.overlay.ACTION_OPEN_DRAWER"

    fun start(context: Context) {
      val intent = Intent(context, EdgeLauncherService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, EdgeLauncherService::class.java))
    }
  }
}
