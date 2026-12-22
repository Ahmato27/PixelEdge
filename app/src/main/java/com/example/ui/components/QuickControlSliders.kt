package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarSurfaceStyle
import kotlin.math.roundToInt

enum class QuickControlType {
  BRIGHTNESS,
  VOLUME,
}

private fun Context.findActivity(): Activity? {
  var ctx = this
  while (ctx is ContextWrapper) {
    if (ctx is Activity) return ctx
    ctx = ctx.baseContext
  }
  return null
}

private const val PREFS_BRIGHTNESS = "pixeledge_brightness_prefs"
private const val KEY_LAST_MANUAL_BRIGHTNESS = "last_manual_brightness"

fun saveLastManualBrightness(context: Context, fraction: Float) {
  val clamped = fraction.coerceIn(0.02f, 1f)
  runCatching {
    context
      .getSharedPreferences(PREFS_BRIGHTNESS, Context.MODE_PRIVATE)
      .edit()
      .putFloat(KEY_LAST_MANUAL_BRIGHTNESS, clamped)
      .apply()
  }
}

fun readLastManualBrightness(context: Context, fallback: Float): Float {
  return runCatching {
      val prefs = context.getSharedPreferences(PREFS_BRIGHTNESS, Context.MODE_PRIVATE)
      if (prefs.contains(KEY_LAST_MANUAL_BRIGHTNESS)) {
        prefs.getFloat(KEY_LAST_MANUAL_BRIGHTNESS, fallback).coerceIn(0.02f, 1f)
      } else {
        fallback.coerceIn(0.02f, 1f)
      }
    }
    .getOrDefault(fallback.coerceIn(0.02f, 1f))
}

fun readSystemBrightnessFraction(context: Context): Float {
  return runCatching {
      val raw =
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
      (raw / 255f).coerceIn(0.02f, 1f)
    }
    .getOrDefault(0.55f)
}

fun readAdaptiveBrightnessEnabled(context: Context): Boolean {
  return runCatching {
      Settings.System.getInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
      ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }
    .getOrDefault(false)
}

fun applyAdaptiveBrightness(context: Context, enabled: Boolean): Boolean {
  if (!Settings.System.canWrite(context)) return false
  return runCatching {
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        if (enabled) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
      )
      true
    }
    .getOrDefault(false)
}

fun restoreManualBrightness(context: Context, fallback: Float = readSystemBrightnessFraction(context)): Float {
  val restored = readLastManualBrightness(context, fallback)
  applyBrightness(context, restored)
  return restored
}

fun openWriteSettingsPermission(context: Context) {
  val intent =
    Intent(
      Settings.ACTION_MANAGE_WRITE_SETTINGS,
      Uri.parse("package:${context.packageName}"),
    )
  intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  runCatching { context.startActivity(intent) }
}

private fun applyBrightness(context: Context, fraction: Float) {
  val clamped = fraction.coerceIn(0.02f, 1f)
  context.findActivity()?.window?.let { window ->
    val params = window.attributes
    params.screenBrightness = clamped
    window.attributes = params
  }
  if (Settings.System.canWrite(context)) {
    runCatching {
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
      )
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS,
        (clamped * 255f).roundToInt().coerceIn(5, 255),
      )
    }
  }
}

private fun readMediaVolumeFraction(audioManager: AudioManager): Float {
  val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
  val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
  return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

private fun applyMediaVolume(audioManager: AudioManager, fraction: Float) {
  val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
  val target = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
  audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
}

/**
 * Unified collapsible frosted-glass brightness and media volume control card pinned directly
 * above the bottom Quick Settings toggles dock. Keeps a steady pill width when toggling so
 * nothing jumps or fights layout bounds while unfolding smoothly from the bottom edge.
 */
@Composable
fun CollapsibleHorizontalSlidersCard(
  overlayVisible: Boolean,
  expanded: Boolean,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  dismissProgress: Float = 0f,
  isLeft: Boolean = true,
  verticalFraction: Float = 0.5f,
  onToggleExpanded: () -> Unit,
  onPermissionOpened: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val audioManager =
    remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val haptic = LocalHapticFeedback.current
  val canWriteSettings = Settings.System.canWrite(context)

  var brightnessValue by remember { mutableFloatStateOf(readSystemBrightnessFraction(context)) }
  var volumeValue by remember { mutableFloatStateOf(readMediaVolumeFraction(audioManager)) }
  var adaptiveBrightnessEnabled by remember {
    mutableStateOf(readAdaptiveBrightnessEnabled(context))
  }

  LaunchedEffect(overlayVisible, expanded) {
    if (overlayVisible) {
      adaptiveBrightnessEnabled = readAdaptiveBrightnessEnabled(context)
      brightnessValue = readSystemBrightnessFraction(context)
      volumeValue = readMediaVolumeFraction(audioManager)
    }
  }

  DisposableEffect(overlayVisible, context) {
    if (!overlayVisible) return@DisposableEffect onDispose {}
    val observer =
      object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          adaptiveBrightnessEnabled = readAdaptiveBrightnessEnabled(context)
          brightnessValue = readSystemBrightnessFraction(context)
        }
      }
    runCatching {
      context.contentResolver.registerContentObserver(
        Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
        false,
        observer,
      )
      context.contentResolver.registerContentObserver(
        Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE),
        false,
        observer,
      )
    }
    onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
  }

  LaunchedEffect(overlayVisible, expanded, adaptiveBrightnessEnabled) {
    if (overlayVisible && adaptiveBrightnessEnabled) {
      while (true) {
        brightnessValue = readSystemBrightnessFraction(context)
        delay(500L)
      }
    }
  }

  val chevronRotation by
    animateFloatAsState(
      targetValue = if (expanded) 180f else 0f,
      animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
      label = "horizontal_sliders_chevron",
    )
  val borderTint by
    animateColorAsState(
      targetValue = if (expanded) accentPrimary.copy(alpha = 0.42f) else borderColor,
      animationSpec = tween(220, easing = FastOutSlowInEasing),
      label = "horizontal_sliders_border",
    )
  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))
  val cardCorner = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)

  AnimatedVisibility(
    visible = overlayVisible,
    enter =
      overlayRegionEnterTransition(
        region = OverlayUiRegion.BOTTOM_SLIDERS,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    exit =
      overlayRegionExitTransition(
        region = OverlayUiRegion.BOTTOM_SLIDERS,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    modifier =
      modifier.graphicsLayer {
        translationY = easedDismiss * 40f
        alpha = (1f - easedDismiss * 1.25f).coerceIn(0f, 1f)
      },
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = OVERLAY_MAX_WIDTH)
          .fillMaxWidth()
          .clip(cardCorner)
          .background(surfaceBrush)
          .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
          .border(1.dp, borderTint, cardCorner),
    ) {
      // Expandable tracks unfold smoothly INSIDE the same continuous frosted-glass card
      AnimatedVisibility(
        visible = expanded,
        enter =
          expandVertically(
            expandFrom = Alignment.Bottom,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
          ) + fadeIn(animationSpec = tween(durationMillis = 185, delayMillis = 50, easing = FastOutSlowInEasing)),
        exit =
          fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
            shrinkVertically(
              shrinkTowards = Alignment.Bottom,
              animationSpec = tween(durationMillis = 200, delayMillis = 25, easing = FastOutSlowInEasing),
            ),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
              .testTag("horizontal_quick_sliders"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SingleHorizontalSliderTrack(
              type = QuickControlType.BRIGHTNESS,
              value = brightnessValue,
              onValueChange = { next ->
                brightnessValue = next
                saveLastManualBrightness(context, next)
                if (adaptiveBrightnessEnabled) {
                  adaptiveBrightnessEnabled = false
                }
                applyBrightness(context, next)
              },
              hapticEnabled = config.hapticFeedback,
              accentPrimary = accentPrimary,
              accentTertiary = accentTertiary,
              contentColor = contentColor,
              borderColor = borderColor,
              modifier = Modifier.weight(1f),
            )

            val autoBg by
              animateColorAsState(
                targetValue =
                  if (adaptiveBrightnessEnabled) accentPrimary
                  else contentColor.copy(alpha = 0.11f),
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "horizontal_auto_bg",
              )
            val autoFg by
              animateColorAsState(
                targetValue =
                  if (adaptiveBrightnessEnabled) Color(0xFF0A1424)
                  else contentColor.copy(alpha = 0.92f),
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                label = "horizontal_auto_fg",
              )

            Surface(
              onClick = {
                if (!Settings.System.canWrite(context)) {
                  openWriteSettingsPermission(context)
                  onPermissionOpened()
                } else {
                  val next = !adaptiveBrightnessEnabled
                  if (next) {
                    saveLastManualBrightness(context, brightnessValue)
                    if (applyAdaptiveBrightness(context, true)) {
                      adaptiveBrightnessEnabled = true
                      context.findActivity()?.window?.let { window ->
                        val params = window.attributes
                        params.screenBrightness = -1f
                        window.attributes = params
                      }
                      brightnessValue = readSystemBrightnessFraction(context)
                    }
                  } else {
                    if (applyAdaptiveBrightness(context, false)) {
                      adaptiveBrightnessEnabled = false
                      brightnessValue =
                        restoreManualBrightness(context, fallback = brightnessValue)
                    }
                  }
                }
              },
              shape = CircleShape,
              color = autoBg,
              modifier =
                Modifier.height(48.dp)
                  .border(
                    width = 0.75.dp,
                    color =
                      if (adaptiveBrightnessEnabled) accentPrimary
                      else Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                  )
                  .testTag("horizontal_adaptive_brightness_toggle"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.BrightnessAuto,
                  contentDescription = "Toggle adaptive brightness",
                  tint = autoFg,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Auto",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = autoFg,
                  maxLines = 1,
                )
              }
            }
          }

          SingleHorizontalSliderTrack(
            type = QuickControlType.VOLUME,
            value = volumeValue,
            onValueChange = { next ->
              volumeValue = next
              applyMediaVolume(audioManager, next)
            },
            hapticEnabled = config.hapticFeedback,
            accentPrimary = accentPrimary,
            accentTertiary = accentTertiary,
            contentColor = contentColor,
            borderColor = borderColor,
            modifier = Modifier.fillMaxWidth(),
          )

          if (!canWriteSettings) {
            Surface(
              onClick = {
                openWriteSettingsPermission(context)
                onPermissionOpened()
              },
              shape = CircleShape,
              color = accentContainer.copy(alpha = 0.90f),
              modifier =
                Modifier.fillMaxWidth()
                  .height(48.dp)
                  .border(0.75.dp, accentPrimary.copy(alpha = 0.45f), CircleShape)
                  .testTag("horizontal_brightness_permission_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "Allow brightness permission",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }

          Box(
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 2.dp, start = 4.dp, end = 4.dp)
                .height(0.75.dp)
                .background(contentColor.copy(alpha = 0.10f))
          )
        }
      }

      // Steady, clean bottom header strip: live brightness & volume readout + smooth chevron
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(48.dp)
            .clickable {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              onToggleExpanded()
            }
            .padding(horizontal = 16.dp)
            .testTag("sliders_collapse_chip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          MiniStatusChipReadout(
            icon =
              when {
                adaptiveBrightnessEnabled -> Icons.Rounded.BrightnessAuto
                brightnessValue < 0.33f -> Icons.Rounded.BrightnessLow
                brightnessValue < 0.72f -> Icons.Rounded.BrightnessMedium
                else -> Icons.Rounded.BrightnessHigh
              },
            valueText = "${(brightnessValue * 100f).roundToInt()}%",
            accentPrimary = accentPrimary,
            contentColor = contentColor,
            highlighted = expanded || adaptiveBrightnessEnabled,
          )
          Box(
            modifier =
              Modifier.width(1.dp)
                .height(14.dp)
                .background(contentColor.copy(alpha = 0.16f))
          )
          MiniStatusChipReadout(
            icon =
              when {
                volumeValue <= 0.02f -> Icons.AutoMirrored.Rounded.VolumeOff
                volumeValue < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                else -> Icons.AutoMirrored.Rounded.VolumeUp
              },
            valueText = "${(volumeValue * 100f).roundToInt()}%",
            accentPrimary = accentPrimary,
            contentColor = contentColor,
            highlighted = expanded,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Controls",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (expanded) accentPrimary else contentColor.copy(alpha = 0.72f),
            maxLines = 1,
          )
          Icon(
            imageVector = Icons.Rounded.ExpandLess,
            contentDescription = if (expanded) "Collapse sliders" else "Expand sliders",
            tint = if (expanded) accentPrimary else contentColor.copy(alpha = 0.72f),
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevronRotation },
          )
        }
      }
    }
  }
}

@Composable
private fun MiniStatusChipReadout(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  valueText: String,
  accentPrimary: Color,
  contentColor: Color,
  highlighted: Boolean,
) {
  val tint by
    animateColorAsState(
      targetValue = if (highlighted) accentPrimary else contentColor.copy(alpha = 0.88f),
      animationSpec = tween(180, easing = FastOutSlowInEasing),
      label = "mini_readout_tint",
    )
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = valueText,
      fontWeight = FontWeight.Medium,
      fontSize = 11.5.sp,
      color = contentColor.copy(alpha = 0.88f),
      maxLines = 1,
    )
  }
}

@Composable
private fun SingleHorizontalSliderTrack(
  type: QuickControlType,
  value: Float,
  onValueChange: (Float) -> Unit,
  hapticEnabled: Boolean,
  accentPrimary: Color,
  accentTertiary: Color,
  contentColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var lastDetentBucket by remember { mutableIntStateOf((value * 5f).roundToInt()) }
  var isDragging by remember { mutableStateOf(false) }

  // Snap 1:1 to finger while dragging; spring smoothly when tapping or syncing externally
  val sprungFill by
    animateFloatAsState(
      targetValue = value.coerceIn(0f, 1f),
      animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
      label = "horizontal_slider_fill_${type.name}",
    )
  val effectiveFill = if (isDragging) value.coerceIn(0f, 1f) else sprungFill

  val iconTint by
    animateColorAsState(
      targetValue = if (effectiveFill > 0.14f) Color(0xFF0A1424) else contentColor.copy(alpha = 0.90f),
      animationSpec = tween(140),
      label = "horizontal_slider_icon_tint_${type.name}",
    )
  val percentTint by
    animateColorAsState(
      targetValue = if (effectiveFill > 0.84f) Color(0xFF0A1424) else contentColor.copy(alpha = 0.88f),
      animationSpec = tween(140),
      label = "horizontal_slider_percent_tint_${type.name}",
    )

  val percentText = "${(value * 100f).roundToInt()}%"
  val activeIcon =
    when (type) {
      QuickControlType.BRIGHTNESS ->
        when {
          value < 0.33f -> Icons.Rounded.BrightnessLow
          value < 0.72f -> Icons.Rounded.BrightnessMedium
          else -> Icons.Rounded.BrightnessHigh
        }
      QuickControlType.VOLUME ->
        when {
          value <= 0.02f -> Icons.AutoMirrored.Rounded.VolumeOff
          value < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
          else -> Icons.AutoMirrored.Rounded.VolumeUp
        }
    }

  fun commitValue(next: Float) {
    val clamped = next.coerceIn(0f, 1f)
    onValueChange(clamped)
    val bucket = (clamped * 5f).roundToInt()
    if (bucket != lastDetentBucket) {
      lastDetentBucket = bucket
      if (hapticEnabled) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    }
  }

  val trackShape = RoundedCornerShape(24.dp)

  Box(
    modifier =
      modifier
        .height(48.dp)
        .clip(trackShape)
        .background(contentColor.copy(alpha = 0.09f))
        .border(0.75.dp, Color.White.copy(alpha = 0.14f), trackShape)
        .pointerInput(type) {
          detectTapGestures { offset ->
            val fraction = offset.x / size.width.toFloat().coerceAtLeast(1f)
            commitValue(fraction)
          }
        }
        .pointerInput(type) {
          detectHorizontalDragGestures(
            onDragStart = { isDragging = true },
            onDragEnd = { isDragging = false },
            onDragCancel = { isDragging = false },
            onHorizontalDrag = { change, _ ->
              change.consume()
              val fraction = change.position.x / size.width.toFloat().coerceAtLeast(1f)
              commitValue(fraction)
            },
          )
        }
        .testTag("horizontal_slider_${type.name.lowercase()}"),
  ) {
    // Active filled capsule bar clipped cleanly by outer trackShape with subtle Pixel-style indicator
    if (effectiveFill > 0.005f) {
      val trailingCorner = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
      Box(
        modifier =
          Modifier.align(Alignment.CenterStart)
            .fillMaxHeight()
            .fillMaxWidth(effectiveFill.coerceIn(0f, 1f))
            .clip(if (effectiveFill < 0.96f) trailingCorner else trackShape)
            .background(
              Brush.horizontalGradient(
                listOf(accentTertiary.copy(alpha = 0.88f), accentPrimary)
              )
            )
      ) {
        if (effectiveFill in 0.08f..0.985f) {
          Box(
            modifier =
              Modifier.align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .width(3.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A1424).copy(alpha = 0.34f))
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Icon(
        imageVector = activeIcon,
        contentDescription = type.name,
        tint = iconTint,
        modifier = Modifier.size(20.dp),
      )

      Text(
        text = percentText,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        color = percentTint,
        maxLines = 1,
      )
    }
  }
}





