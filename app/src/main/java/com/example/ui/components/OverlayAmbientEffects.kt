package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Zero-permission check of active media playback on the device via [AudioManager]. */
fun readSystemMusicPlaying(context: Context): Boolean =
  runCatching {
      val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
      if (audioManager.isMusicActive) return@runCatching true
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioManager.activePlaybackConfigurations.any { cfg ->
          val usage = cfg.audioAttributes.usage
          usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
        }
      } else {
        false
      }
    }
    .getOrDefault(false)

/** Parses charger connection status directly from an [Intent.ACTION_BATTERY_CHANGED] intent. */
fun parseBatteryChargingIntent(intent: Intent?): Boolean? {
  if (intent == null) return null
  val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
  val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
  return status == BatteryManager.BATTERY_STATUS_CHARGING ||
    (plugged != 0 && status == BatteryManager.BATTERY_STATUS_FULL) ||
    plugged != 0
}

/** Zero-permission check of whether the device is actively receiving charger power. */
fun readDeviceChargingState(context: Context): Boolean =
  runCatching {
      val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      parseBatteryChargingIntent(intent) ?: false
    }
    .getOrDefault(false)

@Composable
fun rememberSystemMusicPlaying(overlayVisible: Boolean): State<Boolean> {
  val context = LocalContext.current
  val state = remember { mutableStateOf(readSystemMusicPlaying(context)) }

  DisposableEffect(overlayVisible, context) {
    if (!overlayVisible) return@DisposableEffect onDispose {}
    state.value = readSystemMusicPlaying(context)

    val audioManager =
      runCatching { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }.getOrNull()
    val callback =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
        object : AudioManager.AudioPlaybackCallback() {
          override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            state.value = readSystemMusicPlaying(context)
          }
        }
      } else {
        null
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null && callback != null) {
      runCatching {
        audioManager.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
      }
    }

    onDispose {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null && callback != null) {
        runCatching { audioManager.unregisterAudioPlaybackCallback(callback) }
      }
    }
  }

  LaunchedEffect(overlayVisible) {
    if (!overlayVisible) return@LaunchedEffect
    while (true) {
      state.value = readSystemMusicPlaying(context)
      delay(550L)
    }
  }

  return state
}

@Composable
fun rememberDeviceChargingState(overlayVisible: Boolean): State<Boolean> {
  val context = LocalContext.current
  val state = remember { mutableStateOf(readDeviceChargingState(context)) }

  DisposableEffect(overlayVisible, context) {
    if (!overlayVisible) return@DisposableEffect onDispose {}
    state.value = readDeviceChargingState(context)

    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          when (intent?.action) {
            Intent.ACTION_POWER_CONNECTED -> state.value = true
            Intent.ACTION_POWER_DISCONNECTED -> state.value = false
            Intent.ACTION_BATTERY_CHANGED -> {
              parseBatteryChargingIntent(intent)?.let { state.value = it }
            }
          }
        }
      }
    val filter =
      IntentFilter().apply {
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

    onDispose { runCatching { context.unregisterReceiver(receiver) } }
  }

  return state
}

/**
 * Sleek organic equalizer/waveform bar integrated cleanly inside the top of the bottom
 * Quick Settings dock whenever music is playing.
 */
@Composable
fun QuickSettingsMusicVisualizer(
  accentPrimary: Color,
  accentTertiary: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "quick_music_visualizer")
  val phase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2.0 * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1900, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "visualizer_phase",
    )
  val pulse by
    infiniteTransition.animateFloat(
      initialValue = 0.65f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "visualizer_pulse",
    )

  Column(
    modifier = modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(20.dp)
            .clip(CircleShape)
            .background(accentPrimary.copy(alpha = 0.16f + 0.08f * pulse)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.MusicNote,
          contentDescription = null,
          tint = accentPrimary,
          modifier = Modifier.size(12.dp),
        )
      }

      Canvas(modifier = Modifier.weight(1f).height(18.dp)) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val barCount = 28
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.48f).coerceIn(2.dp.toPx(), 3.6.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
          val xNorm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
          // Taper gently at the left/right edges so the wave breathes naturally
          val edgeEnvelope = 0.42f + 0.58f * sin(xNorm * PI).toFloat()
          val w1 = sin(phase * 1f + i * 0.52f)
          val w2 = cos(phase * 2f - i * 0.87f)
          val w3 = sin(phase * 3f + i * 1.35f)
          val energy = ((0.5f + 0.25f * w1 + 0.16f * w2 + 0.09f * w3) * edgeEnvelope).coerceIn(0.16f, 1f)

          val barHeight = (size.height * energy).coerceAtLeast(3.dp.toPx())
          val barX = i * spacing + (spacing - barWidth) / 2f
          val barTop = centerY - barHeight / 2f
          val barColor =
            lerp(accentPrimary, accentTertiary, (0.5f + 0.5f * sin(xNorm * PI + phase)).toFloat())
              .copy(alpha = (0.52f + 0.42f * energy).coerceIn(0f, 1f))

          drawRoundRect(
            color = barColor,
            topLeft = Offset(barX, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
          )
        }
      }
    }

    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(0.75.dp)
          .background(
            Brush.horizontalGradient(
              listOf(
                Color.Transparent,
                contentColor.copy(alpha = 0.14f),
                Color.Transparent,
              )
            )
          )
    )
  }
}

private data class ChargingMoteSpec(
  val offsetFraction: Float,
  val xSpreadRatio: Float,
  val radiusDp: Float,
  val speedMultiplier: Float,
)

private val CHARGING_MOTE_SPECS =
  listOf(
    ChargingMoteSpec(offsetFraction = 0.00f, xSpreadRatio = 0.00f, radiusDp = 2.1f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.16f, xSpreadRatio = -0.34f, radiusDp = 1.6f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.31f, xSpreadRatio = 0.32f, radiusDp = 1.7f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.48f, xSpreadRatio = -0.16f, radiusDp = 1.9f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.64f, xSpreadRatio = 0.18f, radiusDp = 1.5f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.80f, xSpreadRatio = -0.44f, radiusDp = 1.3f, speedMultiplier = 1.0f),
    ChargingMoteSpec(offsetFraction = 0.91f, xSpreadRatio = 0.42f, radiusDp = 1.4f, speedMultiplier = 1.0f),
  )

/**
 * Subtle ambient charging shimmer anchored at the very bottom center of the screen,
 * emulating gentle energy flowing upward from the charging port into the device.
 */
@Composable
fun BottomCenterChargingEffect(
  visible: Boolean,
  isCharging: Boolean,
  accentPrimary: Color,
  dismissProgress: Float = 0f,
  modifier: Modifier = Modifier,
) {
  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))
  val alphaFactor = (1f - easedDismiss * 1.35f).coerceIn(0f, 1f)
  val targetPresence = if (visible && isCharging) 1f else 0f
  val chargePresence by
    animateFloatAsState(
      targetValue = targetPresence,
      animationSpec =
        tween(
          durationMillis = if (visible && isCharging) 700 else 580,
          easing = FastOutSlowInEasing,
        ),
      label = "charging_presence",
    )

  if (chargePresence <= 0.005f) return

  val infiniteTransition = rememberInfiniteTransition(label = "bottom_charging_flow")
  val flowProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2300, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "charging_flow_progress",
    )
  val breathe by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "charging_breathe",
    )

  val chargeMint = Color(0xFF7CE8A8)
  val energyColor = lerp(accentPrimary, chargeMint, 0.55f)
  val brightCore = lerp(energyColor, Color.White, 0.45f)
  val presence = chargePresence.coerceIn(0f, 1f)
  val verticalReach = 0.24f + 0.76f * presence

  Box(
    modifier =
      modifier
        .graphicsLayer { alpha = alphaFactor * presence }
        .testTag("overlay_charging_animation")
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val cx = size.width / 2f
      val bottom = size.height
      val glowRadius = size.width * (0.20f + (0.14f + 0.05f * breathe) * presence)

      // Soft bottom-edge port glow radiating gently upward
      drawCircle(
        brush =
          Brush.radialGradient(
            colorStops =
              arrayOf(
                0.0f to brightCore.copy(alpha = (0.24f + 0.08f * breathe) * presence),
                0.42f to energyColor.copy(alpha = (0.14f + 0.04f * breathe) * presence),
                1.0f to Color.Transparent,
              ),
            center = Offset(cx, bottom + glowRadius * 0.28f),
            radius = glowRadius,
          ),
        radius = glowRadius,
        center = Offset(cx, bottom + glowRadius * 0.28f),
      )

      // Delicate bottom bezel energy rim directly at the USB-C entry center
      val rimHalfWidth = (34.dp.toPx() + 6.dp.toPx() * breathe) * (0.25f + 0.75f * presence)
      drawLine(
        brush =
          Brush.horizontalGradient(
            colors =
              listOf(
                Color.Transparent,
                energyColor.copy(alpha = 0.55f * presence),
                brightCore.copy(alpha = 0.80f * presence),
                energyColor.copy(alpha = 0.55f * presence),
                Color.Transparent,
              ),
            startX = cx - rimHalfWidth,
            endX = cx + rimHalfWidth,
          ),
        start = Offset(cx - rimHalfWidth, bottom - 1.dp.toPx()),
        end = Offset(cx + rimHalfWidth, bottom - 1.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )

      // Dual gentle rising energy filaments that swell on plug-in and recede on unplug
      val filamentProgressA = flowProgress
      val filamentProgressB = (flowProgress + 0.5f) % 1f
      listOf(filamentProgressA, filamentProgressB).forEach { p ->
        val fade = sin(p * PI).toFloat().coerceIn(0f, 1f) * presence
        val rise = size.height * (0.18f + p * 0.72f) * verticalReach
        val halfSpan =
          (30.dp.toPx() * (1f - p * 0.55f) * (0.4f + 0.6f * presence)).coerceAtLeast(8.dp.toPx())
        val path =
          Path().apply {
            moveTo(cx - halfSpan, bottom)
            quadraticTo(cx, bottom - rise, cx + halfSpan, bottom)
          }
        drawPath(
          path = path,
          brush =
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  energyColor.copy(alpha = 0.34f * fade),
                  brightCore.copy(alpha = 0.42f * fade),
                  energyColor.copy(alpha = 0.34f * fade),
                  Color.Transparent,
                ),
              startX = cx - halfSpan,
              endX = cx + halfSpan,
            ),
          style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      // Subtle rising micro-motes emulating current drifting upward into the device
      val maxSpread = 28.dp.toPx() * (0.35f + 0.65f * presence)
      CHARGING_MOTE_SPECS.forEach { mote ->
        val p = ((flowProgress * mote.speedMultiplier + mote.offsetFraction) % 1f)
        val fade = sin(p * PI).toFloat().coerceIn(0f, 1f) * presence
        val travelHeight = size.height * 0.86f * verticalReach
        val y = bottom - p * travelHeight
        val sway = sin((p * 2f + mote.offsetFraction) * PI).toFloat() * 3.dp.toPx() * presence
        val x = cx + mote.xSpreadRatio * maxSpread * (1f - p * 0.45f) + sway
        val r = mote.radiusDp.dp.toPx() * (1f - p * 0.45f) * (0.5f + 0.5f * presence)

        drawCircle(
          color = brightCore.copy(alpha = 0.58f * fade),
          radius = r,
          center = Offset(x, y),
        )
      }
    }
  }
}
