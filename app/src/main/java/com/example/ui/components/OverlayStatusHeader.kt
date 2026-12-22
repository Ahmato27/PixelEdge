package com.example.ui.components

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarSurfaceStyle
import com.example.model.StatusHeaderStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

enum class NetworkStatusKind(val label: String) {
  WIFI("Wi-Fi"),
  CELLULAR("Cellular"),
  ETHERNET("Ethernet"),
  AIRPLANE("Airplane"),
  OFFLINE("Offline"),
}

enum class RingerStatusKind(val label: String) {
  NORMAL("Ring"),
  VIBRATE("Vibrate"),
  SILENT("Silent"),
}

data class NextCalendarEvent(
  val eventId: Long,
  val title: String,
  val startMillis: Long,
  val endMillis: Long,
  val isAllDay: Boolean,
)

data class SystemStatusSnapshot(
  val network: NetworkStatusKind = NetworkStatusKind.OFFLINE,
  val bluetoothEnabled: Boolean = false,
  val ringerMode: RingerStatusKind = RingerStatusKind.NORMAL,
  val dndActive: Boolean = false,
  val batteryPercent: Int? = null,
  val isCharging: Boolean = false,
)

private fun NetworkStatusKind.icon(): ImageVector =
  when (this) {
    NetworkStatusKind.WIFI -> Icons.Rounded.Wifi
    NetworkStatusKind.CELLULAR -> Icons.Rounded.SignalCellularAlt
    NetworkStatusKind.ETHERNET -> Icons.Rounded.Lan
    NetworkStatusKind.AIRPLANE -> Icons.Rounded.AirplanemodeActive
    NetworkStatusKind.OFFLINE -> Icons.Rounded.WifiOff
  }

private fun RingerStatusKind.icon(): ImageVector =
  when (this) {
    RingerStatusKind.NORMAL -> Icons.Rounded.NotificationsActive
    RingerStatusKind.VIBRATE -> Icons.Rounded.Vibration
    RingerStatusKind.SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
  }

fun openClockApp(context: Context) {
  val showAlarms =
    Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  val launched = runCatching { context.startActivity(showAlarms) }.isSuccess
  if (!launched) {
    val showTimers =
      Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(showTimers) }
  }
}

fun openCalendarApp(
  context: Context,
  eventId: Long? = null,
  beginMillis: Long? = null,
  endMillis: Long? = null,
) {
  val intent =
    if (eventId != null && eventId > 0L) {
      Intent(Intent.ACTION_VIEW).apply {
        data = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        if (beginMillis != null && beginMillis > 0L) {
          putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
        }
        if (endMillis != null && endMillis > 0L) {
          putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_CALENDAR)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  runCatching { context.startActivity(intent) }.onFailure {
    val fallback =
      Intent(Intent.ACTION_VIEW).apply {
        data =
          ContentUris.withAppendedId(
            CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(),
            beginMillis ?: System.currentTimeMillis(),
          )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(fallback) }
  }
}

fun hasCalendarPermission(context: Context): Boolean =
  ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
    PackageManager.PERMISSION_GRANTED

fun readNextCalendarEvent(context: Context): NextCalendarEvent? =
  readUpcomingCalendarEvents(context, daysAhead = 7, maxEvents = 1).firstOrNull()

fun readUpcomingCalendarEvents(
  context: Context,
  daysAhead: Int = 7,
  maxEvents: Int = 14,
): List<NextCalendarEvent> {
  if (!hasCalendarPermission(context)) return emptyList()
  return runCatching {
      val now = System.currentTimeMillis()
      val windowEnd = now + daysAhead.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
      val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
      ContentUris.appendId(builder, now)
      ContentUris.appendId(builder, windowEnd)
      val projection =
        arrayOf(
          CalendarContract.Instances.EVENT_ID,
          CalendarContract.Instances.TITLE,
          CalendarContract.Instances.BEGIN,
          CalendarContract.Instances.END,
          CalendarContract.Instances.ALL_DAY,
        )
      val events = mutableListOf<NextCalendarEvent>()
      val seen = HashSet<Pair<Long, Long>>()
      context.contentResolver
        .query(
          builder.build(),
          projection,
          "${CalendarContract.Instances.END} >= ?",
          arrayOf(now.toString()),
          "${CalendarContract.Instances.BEGIN} ASC",
        )
        ?.use { cursor ->
          while (cursor.moveToNext() && events.size < maxEvents) {
            val title = cursor.getString(1)?.trim().orEmpty()
            if (title.isEmpty()) continue
            val eventId = cursor.getLong(0)
            val start = cursor.getLong(2)
            val end = cursor.getLong(3)
            val allDay = cursor.getInt(4) != 0
            if (seen.add(eventId to start)) {
              events.add(
                NextCalendarEvent(
                  eventId = eventId,
                  title = title,
                  startMillis = start,
                  endMillis = end,
                  isAllDay = allDay,
                )
              )
            }
          }
        }
      events.toList()
    }
    .getOrDefault(emptyList())
}

fun readAirplaneModeEnabled(context: Context): Boolean =
  runCatching {
      Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
    }
    .getOrDefault(false)

fun readNetworkStatus(context: Context): NetworkStatusKind {
  if (readAirplaneModeEnabled(context)) return NetworkStatusKind.AIRPLANE
  return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
      val active = cm.activeNetwork ?: return NetworkStatusKind.OFFLINE
      val caps = cm.getNetworkCapabilities(active) ?: return NetworkStatusKind.OFFLINE
      if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
        return NetworkStatusKind.OFFLINE
      }
      when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkStatusKind.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkStatusKind.ETHERNET
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkStatusKind.CELLULAR
        else -> NetworkStatusKind.OFFLINE
      }
    }
    .getOrDefault(NetworkStatusKind.OFFLINE)
}

fun readBluetoothEnabled(context: Context): Boolean {
  val fromGlobal =
    runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) != 0
      }
      .getOrNull()
  val fromAdapter =
    runCatching {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter?.isEnabled
      }
      .getOrNull()
  return fromAdapter ?: fromGlobal ?: false
}

fun readRingerStatus(context: Context): RingerStatusKind =
  runCatching {
      val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
      when (am.ringerMode) {
        AudioManager.RINGER_MODE_SILENT -> RingerStatusKind.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> RingerStatusKind.VIBRATE
        else -> RingerStatusKind.NORMAL
      }
    }
    .getOrDefault(RingerStatusKind.NORMAL)

fun readDndActive(context: Context): Boolean =
  runCatching {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
        nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }
    .getOrDefault(false)

fun readBatteryStatus(context: Context): Pair<Int?, Boolean> =
  runCatching {
      val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      if (intent == null) {
        null to false
      } else {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct =
          if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging =
          status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
      }
    }
    .getOrDefault(null to false)

fun readSystemStatusSnapshot(context: Context): SystemStatusSnapshot {
  val (pct, charging) = readBatteryStatus(context)
  return SystemStatusSnapshot(
    network = readNetworkStatus(context),
    bluetoothEnabled = readBluetoothEnabled(context),
    ringerMode = readRingerStatus(context),
    dndActive = readDndActive(context),
    batteryPercent = pct,
    isCharging = charging,
  )
}

/**
 * Top overlay status header displaying the live tappable clock (with optional date, seconds,
 * and next calendar event underneath) on the left and live connectivity/device status on the right.
 */
@Composable
fun OverlayStatusHeader(
  visible: Boolean,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  dismissProgress: Float = 0f,
  weekEventsExpanded: Boolean = false,
  onWeekEventsExpandedChange: (Boolean) -> Unit = {},
  maxExpandedAreaHeight: Dp = 460.dp,
  isLeft: Boolean = true,
  verticalFraction: Float = 0.5f,
  hiddenForSearch: Boolean = false,
  onOpenClock: () -> Unit = {},
  onOpenCalendar: (Long?) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (!config.showOverlayStatusHeader) return

  val context = LocalContext.current
  val density = LocalDensity.current
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  var now by remember { mutableStateOf(Date()) }
  var status by remember { mutableStateOf(readSystemStatusSnapshot(context)) }
  var upcomingEvents by remember { mutableStateOf<List<NextCalendarEvent>>(emptyList()) }
  var headerBarHeightPx by remember { mutableStateOf(0) }

  LaunchedEffect(visible, config.statusShowSeconds, config.statusShowNextEvent) {
    if (!visible) return@LaunchedEffect
    if (config.statusShowNextEvent) {
      upcomingEvents = readUpcomingCalendarEvents(context, daysAhead = 7, maxEvents = 14)
    } else {
      upcomingEvents = emptyList()
      if (weekEventsExpanded) onWeekEventsExpandedChange(false)
    }
    while (true) {
      val currentMillis = System.currentTimeMillis()
      now = Date(currentMillis)
      val sleepMs =
        if (config.statusShowSeconds) {
          (1_000L - (currentMillis % 1_000L)).coerceAtLeast(100L)
        } else {
          15_000L
        }
      delay(sleepMs)
    }
  }

  DisposableEffect(visible, context) {
    if (!visible) return@DisposableEffect onDispose {}
    status = readSystemStatusSnapshot(context)

    val cm =
      runCatching {
          context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        }
        .getOrNull()
    val netCallback =
      object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
          status = status.copy(network = readNetworkStatus(context))
        }

        override fun onLost(network: Network) {
          status = status.copy(network = readNetworkStatus(context))
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
          status = status.copy(network = readNetworkStatus(context))
        }
      }
    if (cm != null) {
      runCatching { cm.registerDefaultNetworkCallback(netCallback) }
    }

    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          when (intent?.action) {
            BluetoothAdapter.ACTION_STATE_CHANGED ->
              status = status.copy(bluetoothEnabled = readBluetoothEnabled(context))
            AudioManager.RINGER_MODE_CHANGED_ACTION ->
              status = status.copy(ringerMode = readRingerStatus(context))
            NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED ->
              status = status.copy(dndActive = readDndActive(context))
            Intent.ACTION_AIRPLANE_MODE_CHANGED ->
              status = status.copy(network = readNetworkStatus(context))
            Intent.ACTION_BATTERY_CHANGED -> {
              val (pct, charging) = readBatteryStatus(context)
              status = status.copy(batteryPercent = pct, isCharging = charging)
            }
            Intent.ACTION_POWER_CONNECTED -> status = status.copy(isCharging = true)
            Intent.ACTION_POWER_DISCONNECTED -> status = status.copy(isCharging = false)
          }
        }
      }
    val filter =
      IntentFilter().apply {
        addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
      }
    runCatching {
      ContextCompat.registerReceiver(
        context,
        receiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
    }

    onDispose {
      if (cm != null) {
        runCatching { cm.unregisterNetworkCallback(netCallback) }
      }
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  val use24HourFormat = DateFormat.is24HourFormat(context)
  val timePattern =
    when {
      use24HourFormat && config.statusShowSeconds -> "HH:mm:ss"
      use24HourFormat -> "HH:mm"
      config.statusShowSeconds -> "h:mm:ss"
      else -> "h:mm"
    }
  val timeText =
    remember(now, timePattern) { SimpleDateFormat(timePattern, Locale.getDefault()).format(now) }
  val dateText =
    remember(now, config.statusShowDate) {
      if (config.statusShowDate) SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
      else null
    }
  val nextEvent = upcomingEvents.firstOrNull()
  val eventLabel =
    remember(nextEvent, now, use24HourFormat) {
      nextEvent?.let { formatNextEventHeaderLabel(it, now.time, use24HourFormat) }
    }

  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))
  val hasAnyRightStatus =
    config.statusShowNetwork ||
      config.statusShowBluetooth ||
      config.statusShowRingerMode ||
      (config.statusShowDnd && status.dndActive) ||
      (config.statusShowBattery && status.batteryPercent != null)

  val handleClockTap: () -> Unit = {
    openClockApp(context)
    onOpenClock()
  }
  val handleEventTap: (Long?, Long?, Long?) -> Unit = { eventId, beginMillis, endMillis ->
    openCalendarApp(context, eventId, beginMillis, endMillis)
    onOpenCalendar(eventId)
  }

  AnimatedVisibility(
    visible = visible,
    enter =
      overlayRegionEnterTransition(
        region = OverlayUiRegion.TOP_HEADER,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    exit =
      overlayRegionExitTransition(
        region = OverlayUiRegion.TOP_HEADER,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    modifier =
      modifier.graphicsLayer {
        translationY = -easedDismiss * 36f
        alpha = (1f - easedDismiss * 1.25f).coerceIn(0f, 1f)
      },
  ) {
    AnimatedVisibility(
      visible = !hiddenForSearch,
      enter =
        fadeIn(tween(durationMillis = 210, delayMillis = 75, easing = FastOutSlowInEasing)) +
          scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(durationMillis = 210, delayMillis = 75, easing = FastOutSlowInEasing),
          ),
      exit =
        fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
          scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
          ),
    ) {
      Column(
        modifier = Modifier.widthIn(max = OVERLAY_MAX_WIDTH).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
      Box(
        modifier =
          Modifier.fillMaxWidth().onSizeChanged { size -> headerBarHeightPx = size.height }
      ) {
        when (config.statusHeaderStyle) {
          StatusHeaderStyle.BAR -> {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(OVERLAY_CONTAINER_CORNER))
                  .background(surfaceBrush)
                  .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
                  .border(1.dp, borderColor, RoundedCornerShape(OVERLAY_CONTAINER_CORNER))
                  .padding(horizontal = 14.dp, vertical = 6.dp)
                  .testTag("overlay_status_header"),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                StatusClockRow(
                  timeText = timeText,
                  dateText = dateText,
                  contentColor = contentColor,
                  onClockClick = handleClockTap,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (hasAnyRightStatus) {
                  Box(
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    contentAlignment = Alignment.CenterEnd,
                  ) {
                    StatusIndicatorsGroup(
                      status = status,
                      config = config,
                      accentPrimary = accentPrimary,
                      contentColor = contentColor,
                    )
                  }
                }
              }
              if (!eventLabel.isNullOrEmpty() && nextEvent != null) {
                HorizontalDivider(
                  thickness = 0.75.dp,
                  color = contentColor.copy(alpha = 0.14f),
                  modifier = Modifier.padding(vertical = 1.dp),
                )
                CalendarEventRow(
                  eventLabel = eventLabel,
                  showExpandButton = config.statusExpandableWeekEvents,
                  expanded = weekEventsExpanded,
                  accentPrimary = accentPrimary,
                  contentColor = contentColor,
                  onEventClick = {
                    handleEventTap(nextEvent.eventId, nextEvent.startMillis, nextEvent.endMillis)
                  },
                  onToggleExpand = { onWeekEventsExpandedChange(!weekEventsExpanded) },
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }

          StatusHeaderStyle.PILL -> {
            Column(
              modifier = Modifier.fillMaxWidth().testTag("overlay_status_header"),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Box(
                  modifier =
                    Modifier.weight(1f, fill = false)
                      .defaultMinSize(minHeight = 48.dp)
                      .clip(CircleShape)
                      .background(surfaceBrush)
                      .liquidGlassOverlay(isLiquidGlass, accentPrimary, 24f)
                      .border(1.dp, borderColor, CircleShape)
                      .padding(horizontal = 14.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  StatusClockRow(
                    timeText = timeText,
                    dateText = dateText,
                    contentColor = contentColor,
                    onClockClick = handleClockTap,
                  )
                }
                if (hasAnyRightStatus) {
                  Box(
                    modifier =
                      Modifier.padding(start = 8.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(surfaceBrush)
                        .liquidGlassOverlay(isLiquidGlass, accentPrimary, 24f)
                        .border(1.dp, borderColor, CircleShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    StatusIndicatorsGroup(
                      status = status,
                      config = config,
                      accentPrimary = accentPrimary,
                      contentColor = contentColor,
                    )
                  }
                }
              }
              if (!eventLabel.isNullOrEmpty() && nextEvent != null) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(CircleShape)
                      .background(surfaceBrush)
                      .liquidGlassOverlay(isLiquidGlass, accentPrimary, 20f)
                      .border(1.dp, borderColor, CircleShape)
                ) {
                  CalendarEventRow(
                    eventLabel = eventLabel,
                    showExpandButton = config.statusExpandableWeekEvents,
                    expanded = weekEventsExpanded,
                    accentPrimary = accentPrimary,
                    contentColor = contentColor,
                    onEventClick = {
                      handleEventTap(nextEvent.eventId, nextEvent.startMillis, nextEvent.endMillis)
                    },
                    onToggleExpand = { onWeekEventsExpandedChange(!weekEventsExpanded) },
                    rowShape = CircleShape,
                    rowPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }
          }

          StatusHeaderStyle.MINIMAL -> {
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(vertical = 2.dp)
                  .testTag("overlay_status_header"),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                StatusClockRow(
                  timeText = timeText,
                  dateText = dateText,
                  contentColor = contentColor,
                  onClockClick = handleClockTap,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (hasAnyRightStatus) {
                  Box(
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    contentAlignment = Alignment.CenterEnd,
                  ) {
                    StatusIndicatorsGroup(
                      status = status,
                      config = config,
                      accentPrimary = accentPrimary,
                      contentColor = contentColor,
                    )
                  }
                }
              }
              if (!eventLabel.isNullOrEmpty() && nextEvent != null) {
                CalendarEventRow(
                  eventLabel = eventLabel,
                  showExpandButton = config.statusExpandableWeekEvents,
                  expanded = weekEventsExpanded,
                  accentPrimary = accentPrimary,
                  contentColor = contentColor,
                  onEventClick = {
                    handleEventTap(nextEvent.eventId, nextEvent.startMillis, nextEvent.endMillis)
                  },
                  onToggleExpand = { onWeekEventsExpandedChange(!weekEventsExpanded) },
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }
      }

      val headerBarHeightDp = with(density) { headerBarHeightPx.toDp() }
      val panelTargetHeight = (maxExpandedAreaHeight - headerBarHeightDp - 8.dp).coerceAtLeast(120.dp)

      AnimatedVisibility(
        visible =
          config.statusShowNextEvent &&
            config.statusExpandableWeekEvents &&
            weekEventsExpanded &&
            upcomingEvents.isNotEmpty(),
        enter =
          expandVertically(
            expandFrom = Alignment.Top,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
          ) + fadeIn(tween(durationMillis = 210, delayMillis = 75, easing = FastOutSlowInEasing)),
        exit =
          fadeOut(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
            shrinkVertically(
              shrinkTowards = Alignment.Top,
              animationSpec = tween(durationMillis = 220, delayMillis = 20, easing = FastOutSlowInEasing),
            ),
      ) {
        ExpandedWeekEventsPanel(
          events = upcomingEvents,
          panelHeight = panelTargetHeight,
          nowMillis = now.time,
          use24HourFormat = use24HourFormat,
          surfaceBrush = surfaceBrush,
          borderColor = borderColor,
          accentPrimary = accentPrimary,
          contentColor = contentColor,
          isLiquidGlass = isLiquidGlass,
          onOpenEvent = { ev -> handleEventTap(ev.eventId, ev.startMillis, ev.endMillis) },
          onOpenFullCalendar = { handleEventTap(null, null, null) },
        )
      }
    }
    }
  }
}

private fun formatNextEventHeaderLabel(
  ev: NextCalendarEvent,
  nowMillis: Long,
  use24HourFormat: Boolean,
): String {
  val dayTag = formatRelativeDayTag(ev.startMillis, nowMillis)
  return when {
    ev.isAllDay ->
      if (dayTag == null) ev.title else "$dayTag · ${ev.title}"
    ev.startMillis <= nowMillis -> "Now · ${ev.title}"
    else -> {
      val fmt = if (use24HourFormat) "HH:mm" else "h:mm a"
      val startStr = SimpleDateFormat(fmt, Locale.getDefault()).format(Date(ev.startMillis))
      if (dayTag == null) "$startStr · ${ev.title}" else "$dayTag $startStr · ${ev.title}"
    }
  }
}

private fun formatRelativeDayTag(eventMillis: Long, nowMillis: Long): String? {
  val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
  val evCal = Calendar.getInstance().apply { timeInMillis = eventMillis }
  val sameYear = nowCal.get(Calendar.YEAR) == evCal.get(Calendar.YEAR)
  val dayDiff = evCal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)
  return when {
    sameYear && dayDiff == 0 -> null
    sameYear && dayDiff == 1 -> "Tomorrow"
    else -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(eventMillis))
  }
}

@Composable
private fun StatusClockRow(
  timeText: String,
  dateText: String?,
  contentColor: Color,
  onClockClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClockClick)
        .padding(horizontal = 2.dp, vertical = 2.dp)
        .testTag("overlay_clock_button"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = timeText,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.sp,
      color = contentColor,
      maxLines = 1,
    )
    if (!dateText.isNullOrEmpty()) {
      Text(
        text = dateText,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = contentColor.copy(alpha = 0.72f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CalendarEventRow(
  eventLabel: String,
  showExpandButton: Boolean,
  expanded: Boolean,
  accentPrimary: Color,
  contentColor: Color,
  onEventClick: () -> Unit,
  onToggleExpand: () -> Unit,
  modifier: Modifier = Modifier,
  rowShape: Shape = RoundedCornerShape(12.dp),
  rowPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
) {
  val chevronRotation by
    animateFloatAsState(
      targetValue = if (expanded) 180f else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "week_events_chevron",
    )

  Row(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .clip(rowShape)
        .clickable(onClick = if (showExpandButton) onToggleExpand else onEventClick)
        .padding(rowPadding)
        .testTag("overlay_calendar_expand_button"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier =
        Modifier.weight(1f, fill = false)
          .padding(end = 8.dp)
          .testTag("overlay_next_event"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Event,
        contentDescription = "Next calendar event",
        tint = accentPrimary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = eventLabel,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.5.sp,
        color = contentColor.copy(alpha = 0.88f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (showExpandButton) {
      Box(
        modifier =
          Modifier.size(26.dp)
            .clip(CircleShape)
            .background(
              if (expanded) accentPrimary.copy(alpha = 0.22f)
              else accentPrimary.copy(alpha = 0.12f)
            )
            .border(
              width = 0.75.dp,
              color =
                if (expanded) accentPrimary.copy(alpha = 0.58f)
                else accentPrimary.copy(alpha = 0.30f),
              shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = if (expanded) "Hide week events" else "Show week events",
          tint = accentPrimary,
          modifier = Modifier.size(17.dp).graphicsLayer { rotationZ = chevronRotation },
        )
      }
    }
  }
}

@Composable
private fun ExpandedWeekEventsPanel(
  events: List<NextCalendarEvent>,
  panelHeight: Dp,
  nowMillis: Long,
  use24HourFormat: Boolean,
  surfaceBrush: Brush,
  borderColor: Color,
  accentPrimary: Color,
  contentColor: Color,
  isLiquidGlass: Boolean,
  onOpenEvent: (NextCalendarEvent) -> Unit,
  onOpenFullCalendar: () -> Unit,
) {
  val panelShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
  val timeFmt = remember(use24HourFormat) { if (use24HourFormat) "HH:mm" else "h:mm a" }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .height(panelHeight)
        .clip(panelShape)
        .background(surfaceBrush)
        .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
        .border(1.dp, borderColor, panelShape)
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .testTag("overlay_week_events_panel"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "THIS WEEK · ${events.size} ${if (events.size == 1) "EVENT" else "EVENTS"}",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = accentPrimary,
      )
      Text(
        text = "Open Calendar",
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        color = contentColor.copy(alpha = 0.85f),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onOpenFullCalendar)
            .padding(horizontal = 10.dp, vertical = 4.dp),
      )
    }

    HorizontalDivider(color = contentColor.copy(alpha = 0.12f))

    Column(
      modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      events.forEach { ev ->
        val dayLabel = formatRelativeDayTag(ev.startMillis, nowMillis) ?: "Today"
        val timeRange =
          if (ev.isAllDay) "All day"
          else SimpleDateFormat(timeFmt, Locale.getDefault()).format(Date(ev.startMillis))

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onOpenEvent(ev) }
              .padding(horizontal = 8.dp, vertical = 8.dp)
              .testTag("overlay_week_event_${ev.eventId}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.widthIn(min = 66.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentPrimary.copy(alpha = 0.15f))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = dayLabel,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = accentPrimary,
              maxLines = 1,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = ev.title,
              fontWeight = FontWeight.Medium,
              fontSize = 13.5.sp,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = timeRange,
              fontSize = 10.5.sp,
              color = contentColor.copy(alpha = 0.68f),
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatusIndicatorsGroup(
  status: SystemStatusSnapshot,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  contentColor: Color,
) {
  val muted = contentColor.copy(alpha = 0.48f)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (config.statusShowDnd && status.dndActive) {
      Icon(
        imageVector = Icons.Rounded.DoNotDisturbOn,
        contentDescription = "Do Not Disturb active",
        tint = accentPrimary,
        modifier = Modifier.size(15.dp),
      )
    }

    if (config.statusShowRingerMode) {
      val ringerTint =
        when (status.ringerMode) {
          RingerStatusKind.NORMAL -> accentPrimary
          RingerStatusKind.VIBRATE -> accentPrimary
          RingerStatusKind.SILENT -> muted
        }
      Icon(
        imageVector = status.ringerMode.icon(),
        contentDescription = "Ringer mode: ${status.ringerMode.label}",
        tint = ringerTint,
        modifier = Modifier.size(15.dp),
      )
    }

    if (config.statusShowBluetooth) {
      Icon(
        imageVector =
          if (status.bluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
        contentDescription = if (status.bluetoothEnabled) "Bluetooth on" else "Bluetooth off",
        tint = if (status.bluetoothEnabled) accentPrimary else muted,
        modifier = Modifier.size(15.dp),
      )
    }

    if (config.statusShowNetwork) {
      val netTint =
        if (status.network == NetworkStatusKind.OFFLINE) muted else accentPrimary
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = status.network.icon(),
          contentDescription = "${status.network.label} connectivity",
          tint = netTint,
          modifier = Modifier.size(16.dp),
        )
        if (config.statusNetworkShowLabel) {
          Text(
            text = status.network.label,
            style = MaterialTheme.typography.labelMedium,
            color =
              contentColor.copy(
                alpha = if (status.network == NetworkStatusKind.OFFLINE) 0.62f else 0.92f
              ),
            maxLines = 1,
          )
        }
      }
    }

    if (config.statusShowBattery && status.batteryPercent != null) {
      val isLow = status.batteryPercent <= 15 && !status.isCharging
      val batteryTint = if (isLow) Color(0xFFFF8A80) else accentPrimary
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Icon(
          imageVector =
            if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
          contentDescription =
            if (status.isCharging) "Battery charging ${status.batteryPercent}%"
            else "Battery ${status.batteryPercent}%",
          tint = batteryTint,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = "${status.batteryPercent}%",
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          color = batteryTint,
          maxLines = 1,
        )
      }
    }
  }
}
