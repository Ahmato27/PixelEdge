package com.example.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutItem
import com.example.model.ShortcutType
import com.example.model.SystemActionTemplate
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

  private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

  private var torchEnabled: Boolean = false

  val systemActions: List<SystemActionTemplate> =
    listOf(
      // Quick Toggles & Instant Controls
      SystemActionTemplate(
        actionId = "action://flashlight",
        label = "Flashlight",
        subtitle = "Toggle rear torch instantly",
        defaultIconKey = "flashlight",
        defaultBgHex = 0xFF332A16,
        defaultTintHex = 0xFFFFDF8E,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://sound_mode",
        label = "Ringer Mode",
        subtitle = "Cycle sound and vibrate",
        defaultIconKey = "sound_mode",
        defaultBgHex = 0xFF28223A,
        defaultTintHex = 0xFFCDB8FF,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://auto_rotate",
        label = "Auto-Rotate",
        subtitle = "Toggle screen rotation lock",
        defaultIconKey = "auto_rotate",
        defaultBgHex = 0xFF1A2D38,
        defaultTintHex = 0xFF8CD3F5,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://auto_brightness",
        label = "Auto Bright",
        subtitle = "Toggle adaptive brightness",
        defaultIconKey = "auto_brightness",
        defaultBgHex = 0xFF2E2A19,
        defaultTintHex = 0xFFF5DB7F,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://internet_panel",
        label = "Network Panel",
        subtitle = "Floating Wi-Fi & data sheet",
        defaultIconKey = "internet",
        defaultBgHex = 0xFF162F30,
        defaultTintHex = 0xFF7CE0D3,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://volume_panel",
        label = "Volume Panel",
        subtitle = "Open Android volume sheet",
        defaultIconKey = "volume",
        defaultBgHex = 0xFF1D2940,
        defaultTintHex = 0xFFA8C7FA,
        category = "Controls",
      ),
      SystemActionTemplate(
        actionId = "action://nfc_panel",
        label = "NFC Panel",
        subtitle = "Toggle contactless NFC",
        defaultIconKey = "nfc",
        defaultBgHex = 0xFF222A3A,
        defaultTintHex = 0xFF9AC9FF,
        category = "Controls",
      ),
      // Media Controls
      SystemActionTemplate(
        actionId = "action://play_pause",
        label = "Play / Pause",
        subtitle = "Control active media playback",
        defaultIconKey = "play_pause",
        defaultBgHex = 0xFF1E3328,
        defaultTintHex = 0xFF8CE5AA,
        category = "Media",
      ),
      SystemActionTemplate(
        actionId = "action://next_track",
        label = "Next Track",
        subtitle = "Skip to the next song or video",
        defaultIconKey = "skip_next",
        defaultBgHex = 0xFF1E2D3A,
        defaultTintHex = 0xFF9ACBF5,
        category = "Media",
      ),
      SystemActionTemplate(
        actionId = "action://prev_track",
        label = "Prev Track",
        subtitle = "Jump back to previous track",
        defaultIconKey = "skip_prev",
        defaultBgHex = 0xFF1E2D3A,
        defaultTintHex = 0xFF9ACBF5,
        category = "Media",
      ),
      SystemActionTemplate(
        actionId = "action://media_player",
        label = "Media Player",
        subtitle = "Open your default music app",
        defaultIconKey = "music",
        defaultBgHex = 0xFF24243D,
        defaultTintHex = 0xFFD0BCFF,
        category = "Media",
      ),
      SystemActionTemplate(
        actionId = "action://cast",
        label = "Cast Screen",
        subtitle = "Mirror to TV or wireless display",
        defaultIconKey = "cast",
        defaultBgHex = 0xFF24293F,
        defaultTintHex = 0xFFB0C4FF,
        category = "Media",
      ),
      // System Quick Settings & Tools
      SystemActionTemplate(
        actionId = "action://wifi",
        label = "Wi-Fi",
        subtitle = "Jump to Wi-Fi network settings",
        defaultIconKey = "wifi",
        defaultBgHex = 0xFF19302D,
        defaultTintHex = 0xFF7FD9C7,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://bluetooth",
        label = "Bluetooth",
        subtitle = "Manage connected devices",
        defaultIconKey = "bluetooth",
        defaultBgHex = 0xFF1C2942,
        defaultTintHex = 0xFF9EC5FF,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://hotspot",
        label = "Hotspot",
        subtitle = "Tethering and wireless settings",
        defaultIconKey = "hotspot",
        defaultBgHex = 0xFF18312B,
        defaultTintHex = 0xFF7DE0C0,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://airplane",
        label = "Airplane Mode",
        subtitle = "Quick network radio settings",
        defaultIconKey = "airplane",
        defaultBgHex = 0xFF36241F,
        defaultTintHex = 0xFFFFB89E,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://dnd",
        label = "Do Not Disturb",
        subtitle = "Silence alerts and focus modes",
        defaultIconKey = "dnd",
        defaultBgHex = 0xFF2D213B,
        defaultTintHex = 0xFFD9B8FF,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://sound",
        label = "Sound",
        subtitle = "Ringtones, vibration & alerts",
        defaultIconKey = "tune",
        defaultBgHex = 0xFF1F2B3D,
        defaultTintHex = 0xFF9DC6FA,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://display",
        label = "Display",
        subtitle = "Brightness, dark mode & refresh",
        defaultIconKey = "brightness",
        defaultBgHex = 0xFF2E2C1B,
        defaultTintHex = 0xFFF2DE8A,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://battery",
        label = "Battery",
        subtitle = "Usage stats & charging health",
        defaultIconKey = "battery",
        defaultBgHex = 0xFF1C3325,
        defaultTintHex = 0xFF92E0A6,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://battery_saver",
        label = "Battery Saver",
        subtitle = "Extend screen-on battery life",
        defaultIconKey = "battery_saver",
        defaultBgHex = 0xFF24331C,
        defaultTintHex = 0xFFB8E892,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://location",
        label = "Location",
        subtitle = "GPS and app location access",
        defaultIconKey = "location",
        defaultBgHex = 0xFF332224,
        defaultTintHex = 0xFFFFB0B8,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://notifications",
        label = "Notifications",
        subtitle = "Notification history & controls",
        defaultIconKey = "notifications",
        defaultBgHex = 0xFF2A263D,
        defaultTintHex = 0xFFC5BBFF,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://storage",
        label = "Storage",
        subtitle = "Inspect device space & files",
        defaultIconKey = "storage",
        defaultBgHex = 0xFF212B36,
        defaultTintHex = 0xFFA2C4E8,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://camera",
        label = "Camera",
        subtitle = "Capture photo right away",
        defaultIconKey = "camera",
        defaultBgHex = 0xFF2F233A,
        defaultTintHex = 0xFFD9B8FF,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://dialer",
        label = "Phone",
        subtitle = "Open system phone dialer",
        defaultIconKey = "phone",
        defaultBgHex = 0xFF1B3328,
        defaultTintHex = 0xFF8BE0A8,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://alarms",
        label = "Alarms",
        subtitle = "View alarms and world clock",
        defaultIconKey = "clock",
        defaultBgHex = 0xFF33261F,
        defaultTintHex = 0xFFFFC599,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://timer",
        label = "Timers",
        subtitle = "Quick countdowns and timers",
        defaultIconKey = "timer",
        defaultBgHex = 0xFF332520,
        defaultTintHex = 0xFFFFBC9E,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://accessibility",
        label = "Accessibility",
        subtitle = "Screen helpers & text size",
        defaultIconKey = "accessibility",
        defaultBgHex = 0xFF1C2C3A,
        defaultTintHex = 0xFF91C9F5,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://developer",
        label = "Dev Options",
        subtitle = "Developer debugging settings",
        defaultIconKey = "developer",
        defaultBgHex = 0xFF232730,
        defaultTintHex = 0xFFB8C4D9,
        category = "System",
      ),
      SystemActionTemplate(
        actionId = "action://settings",
        label = "Settings",
        subtitle = "Open Android system settings",
        defaultIconKey = "settings",
        defaultBgHex = 0xFF202B3D,
        defaultTintHex = 0xFFA8C7FA,
        category = "System",
      ),
    )

  /** True when launching the shortcut performs an in-place toggle/command without leaving the app. */
  fun isInstantSystemAction(item: ShortcutItem): Boolean =
    item.type == ShortcutType.SYSTEM_ACTION && isInstantSystemActionId(item.targetUri)

  fun isInstantSystemActionId(actionId: String): Boolean =
    actionId in
      setOf(
        "action://flashlight",
        "action://play_pause",
        "action://next_track",
        "action://prev_track",
        "action://sound_mode",
        "action://auto_rotate",
        "action://auto_brightness",
      )

  fun findSystemAction(actionId: String): SystemActionTemplate? =
    systemActions.firstOrNull { it.actionId == actionId }

  fun executeSystemActionById(actionId: String): Boolean {
    val template = findSystemAction(actionId)
    val item =
      ShortcutItem(
        pageId = 0L,
        orderIndex = 0,
        label = template?.label ?: actionId,
        type = ShortcutType.SYSTEM_ACTION,
        targetUri = actionId,
      )
    return launchShortcut(item)
  }

  /** Reads real live toggle state for instant system toggles to drive active pill styling. */
  fun readQuickToggleActiveState(actionId: String): Boolean =
    when (actionId) {
      "action://flashlight" -> torchEnabled
      "action://auto_rotate" ->
        runCatching {
          Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            0,
          ) == 1
        }.getOrDefault(false)
      "action://auto_brightness" ->
        runCatching {
          Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
          ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)
      "action://sound_mode" ->
        runCatching {
          val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
          am.ringerMode == AudioManager.RINGER_MODE_VIBRATE
        }.getOrDefault(false)
      "action://play_pause" ->
        runCatching {
          val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
          am.isMusicActive
        }.getOrDefault(false)
      else -> false
    }

  suspend fun getInstalledLaunchableApps(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolveInfos =
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
          .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }

      resolveInfos
        .filter { it.activityInfo.packageName != context.packageName }
        .mapNotNull { info ->
          val pkg = info.activityInfo.packageName
          val act = info.activityInfo.name
          val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
          if (label.isEmpty()) return@mapNotNull null
          val bitmap = loadAppIconBitmap(pkg, act, info.loadIcon(pm))
          InstalledAppInfo(
            packageName = pkg,
            activityName = act,
            label = label,
            iconBitmap = bitmap,
          )
        }
        .sortedBy { it.label.lowercase() }
    }

  suspend fun getIconForApp(packageName: String, activityName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      val key = "$packageName/$activityName"
      iconCache[key]?.let { return@withContext it }
      val pm = context.packageManager
      val drawable =
        runCatching {
            if (activityName.isNotEmpty()) {
              pm.getActivityIcon(ComponentName(packageName, activityName))
            } else {
              pm.getApplicationIcon(packageName)
            }
          }
          .getOrElse { runCatching { pm.getApplicationIcon(packageName) }.getOrNull() }
          ?: return@withContext null
      loadAppIconBitmap(packageName, activityName, drawable)
    }

  private fun loadAppIconBitmap(
    packageName: String,
    activityName: String,
    drawable: Drawable?,
  ): ImageBitmap? {
    if (drawable == null) return null
    val key = "$packageName/$activityName"
    iconCache[key]?.let { return it }

    val imageBitmap =
      runCatching {
          val bitmap = drawableToBitmap(drawable, 144)
          val safeBitmap =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
              bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
              bitmap
            }
          safeBitmap.asImageBitmap()
        }
        .getOrNull() ?: return null
    iconCache[key] = imageBitmap
    return imageBitmap
  }

  private fun drawableToBitmap(drawable: Drawable, targetSizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val src = drawable.bitmap
      if (src.width <= targetSizePx && src.height <= targetSizePx) {
        return src
      }
      return Bitmap.createScaledBitmap(src, targetSizePx, targetSizePx, true)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
      val size = targetSizePx.coerceIn(96, 192)
      val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      // Adaptive icons reserve 25% on each side outside the 72dp safe viewport; expand bounds so
      // background & foreground fill the square unmasked before Compose clips to the chosen shape.
      val expand = (size * 0.25f).toInt()
      val bg = drawable.background
      val fg = drawable.foreground
      if (bg != null || fg != null) {
        if (bg != null) {
          bg.setBounds(-expand, -expand, size + expand, size + expand)
          bg.draw(canvas)
        } else {
          canvas.drawColor(android.graphics.Color.WHITE)
        }
        fg?.let {
          it.setBounds(-expand, -expand, size + expand, size + expand)
          it.draw(canvas)
        }
        return bitmap
      }
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetSizePx
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetSizePx
    val size = maxOf(width, height).coerceIn(72, targetSizePx)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }

  suspend fun copyCustomIconToInternalStorage(uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
        val file = File(dir, "icon_${UUID.randomUUID()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(file).use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        file.absolutePath
      }.getOrNull()
    }

  fun launchShortcut(item: ShortcutItem): Boolean {
    if (item.type == ShortcutType.SYSTEM_ACTION && isInstantSystemAction(item)) {
      return executeInstantAction(item.targetUri)
    }

    val intent =
      when (item.type) {
        ShortcutType.APP -> {
          if (item.targetActivity.isNotEmpty()) {
            Intent(Intent.ACTION_MAIN).apply {
              addCategory(Intent.CATEGORY_LAUNCHER)
              component = ComponentName(item.targetPackage, item.targetActivity)
            }
          } else {
            context.packageManager.getLaunchIntentForPackage(item.targetPackage)
          }
        }
        ShortcutType.SYSTEM_ACTION -> buildSystemActionIntent(item.targetUri)
        ShortcutType.WEB_URL -> {
          val normalized =
            if (item.targetUri.startsWith("http://") || item.targetUri.startsWith("https://")) {
              item.targetUri
            } else {
              "https://${item.targetUri}"
            }
          Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        }
      } ?: return false

    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrElse {
        if (item.type == ShortcutType.SYSTEM_ACTION) {
          runCatching {
              context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
              true
            }
            .getOrDefault(false)
        } else {
          false
        }
      }
  }

  private fun executeInstantAction(actionUri: String): Boolean {
    return when (actionUri) {
      "action://flashlight" -> toggleFlashlight()
      "action://play_pause" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
      "action://next_track" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
      "action://prev_track" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
      "action://sound_mode" -> cycleRingerMode()
      "action://auto_rotate" -> toggleAutoRotate()
      "action://auto_brightness" -> toggleAutoBrightness()
      else -> false
    }
  }

  private fun toggleFlashlight(): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val camId =
          cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
              chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
          } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
          }
        if (camId == null) {
          return false
        }
        val next = !torchEnabled
        cm.setTorchMode(camId, next)
        torchEnabled = next
        true
      }
      .getOrElse { false }
  }

  private fun dispatchMediaKey(keyCode: Int): Boolean {
    return runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        true
      }
      .getOrDefault(false)
  }

  /**
   * Resolves the label of the device's default music app via zero-permission `CATEGORY_APP_MUSIC`
   * intent matching, returning null if only a generic resolver or none is found.
   */
  fun resolveDefaultMediaPlayerLabel(): String? {
    val pm = context.packageManager
    val candidates =
      listOf(
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
        Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER),
      )
    for (intent in candidates) {
      val resolved = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
      val pkg = resolved?.activityInfo?.packageName ?: continue
      if (pkg == "android" || pkg == "com.android.internal.app" || pkg == context.packageName) {
        continue
      }
      val label = runCatching { resolved.loadLabel(pm)?.toString()?.trim() }.getOrNull()
      if (!label.isNullOrEmpty()) return label
    }
    return null
  }

  /** Builds a zero-permission launch intent for the user's default media player app. */
  fun buildDefaultMediaPlayerIntent(): Intent? {
    val pm = context.packageManager
    val selectorIntent =
      Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
    if (runCatching { pm.resolveActivity(selectorIntent, 0) != null }.getOrDefault(false)) {
      return selectorIntent
    }
    val legacyIntent = Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER)
    if (runCatching { pm.resolveActivity(legacyIntent, 0) != null }.getOrDefault(false)) {
      return legacyIntent
    }
    return null
  }

  /** Opens the device's default music player app via zero-permission intent. */
  fun launchDefaultMediaPlayer(): Boolean {
    val intent = buildDefaultMediaPlayerIntent() ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  private fun cycleRingerMode(): Boolean {
    return runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nextMode =
          if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            AudioManager.RINGER_MODE_VIBRATE
          } else {
            AudioManager.RINGER_MODE_NORMAL
          }
        audioManager.ringerMode = nextMode
        true
      }
      .getOrElse {
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
        false
      }
  }

  private fun toggleAutoRotate(): Boolean {
    if (!Settings.System.canWrite(context)) {
      openWriteSettingsScreen()
      return false
    }
    return runCatching {
        val current =
          Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            0,
          )
        val next = if (current == 1) 0 else 1
        Settings.System.putInt(
          context.contentResolver,
          Settings.System.ACCELEROMETER_ROTATION,
          next,
        )
        true
      }
      .getOrDefault(false)
  }

  private fun toggleAutoBrightness(): Boolean {
    if (!Settings.System.canWrite(context)) {
      openWriteSettingsScreen()
      return false
    }
    return runCatching {
        val current =
          Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
          )
        val next =
          if (current == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
          } else {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
          }
        Settings.System.putInt(
          context.contentResolver,
          Settings.System.SCREEN_BRIGHTNESS_MODE,
          next,
        )
        true
      }
      .getOrDefault(false)
  }

  private fun openWriteSettingsScreen() {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_WRITE_SETTINGS,
        Uri.parse("package:${context.packageName}"),
      )
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }

  private fun buildSystemActionIntent(actionUri: String): Intent =
    when (actionUri) {
      "action://settings" -> Intent(Settings.ACTION_SETTINGS)
      "action://wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
      "action://internet_panel" ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
          Intent(Settings.ACTION_WIFI_SETTINGS)
        }
      "action://volume_panel" ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_VOLUME)
        } else {
          Intent(Settings.ACTION_SOUND_SETTINGS)
        }
      "action://nfc_panel" ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_NFC)
        } else {
          Intent(Settings.ACTION_NFC_SETTINGS)
        }
      "action://bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
      "action://hotspot" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
      "action://airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
      "action://dnd" ->
        Intent("android.settings.ZEN_MODE_SETTINGS").takeIf {
          it.resolveActivity(context.packageManager) != null
        } ?: Intent(Settings.ACTION_SOUND_SETTINGS)
      "action://sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
      "action://display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
      "action://battery" -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
      "action://battery_saver" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
      "action://location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
      "action://notifications" -> Intent(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS)
      "action://storage" -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
      "action://cast" -> Intent(Settings.ACTION_CAST_SETTINGS)
      "action://media_player" ->
        buildDefaultMediaPlayerIntent() ?: Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER)
      "action://camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
      "action://dialer" -> Intent(Intent.ACTION_DIAL)
      "action://alarms" -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
      "action://timer" -> Intent(AlarmClock.ACTION_SHOW_TIMERS)
      "action://accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
      "action://developer" -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
      else -> Intent(Settings.ACTION_SETTINGS)
    }
}
