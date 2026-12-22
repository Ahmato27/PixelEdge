package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.HandleStyle
import com.example.model.SidebarAccentPalette

@Composable
fun EdgeTriggerHandle(
  config: EdgeLauncherConfig,
  onTriggerOnce: () -> Unit,
  modifier: Modifier = Modifier,
  accessibilityLabel: String = "Side launcher gesture handle",
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var dragInwardPx by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }

  val triggerThresholdPx = with(density) { config.triggerThresholdDp.dp.toPx() }
  val maxExclusionHeightPx = with(density) { 200.dp.toPx() }
  val rawPull = (dragInwardPx / triggerThresholdPx).coerceIn(0f, 1.3f)

  // GPU-only spring animations so the touch container never resizes or clips during drags
  val pullFraction by
    animateFloatAsState(
      targetValue = rawPull,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
      label = "edge_pull_fraction",
    )
  val animatedPillAlpha by
    animateFloatAsState(
      targetValue = if (isDragging) 1f else config.handleOpacity,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "edge_alpha",
    )
  val stealthAlpha by
    animateFloatAsState(
      targetValue = if (isDragging) pullFraction.coerceIn(0f, 0.85f) else 0f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
      label = "stealth_alpha",
    )

  val configuration = LocalConfiguration.current
  val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
  val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
  val activeHandleHeightDp = config.effectiveHandleHeightDp(isLandscape)

  val isLeft = activeEdgeSide == EdgeSide.LEFT
  val isGlowBar = config.handleStyle == HandleStyle.GLOW_BAR
  val isHyperDrop =
    config.handleStyle == HandleStyle.HYPER_DROP ||
      config.handleStyle == HandleStyle.HYPER_DROP_PURE
  val dir = if (isLeft) 1f else -1f

  val primaryAccent =
    if (config.sidebarAccentPalette == SidebarAccentPalette.DYNAMIC) {
      MaterialTheme.colorScheme.primary
    } else {
      Color(config.sidebarAccentPalette.primaryHex)
    }
  val tertiaryAccent =
    if (config.sidebarAccentPalette == SidebarAccentPalette.DYNAMIC) {
      MaterialTheme.colorScheme.tertiary
    } else {
      Color(config.sidebarAccentPalette.tertiaryHex)
    }

  val gestureModifier =
    Modifier.pointerInput(
      activeEdgeSide,
      config.hapticFeedback,
      config.triggerSensitivity,
    ) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val startX = down.position.x
        var triggered = false
        val pointerId = down.id

        isDragging = true
        dragInwardPx = 0f

        try {
          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) {
              break
            }

            val deltaX = change.position.x - startX
            val inward = if (activeEdgeSide == EdgeSide.LEFT) deltaX else -deltaX
            dragInwardPx = inward.coerceAtLeast(0f)

            if (!triggered && inward >= triggerThresholdPx) {
              triggered = true
              change.consume()
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              }
              onTriggerOnce()
              break
            }
          }
        } finally {
          isDragging = false
          dragInwardPx = 0f
        }
      }
    }

  val backOverrideModifier =
    if (config.overrideBackGesture) {
      Modifier.systemGestureExclusion { coords ->
        val w = coords.size.width.toFloat()
        val h = coords.size.height.toFloat()
        val clampedH = h.coerceAtMost(maxExclusionHeightPx)
        val top = ((h - clampedH) / 2f).coerceAtLeast(0f)
        Rect(left = 0f, top = top, right = w, bottom = top + clampedH)
      }
    } else {
      Modifier
    }

  // Extra transparent room for GLOW_BAR halo and HYPER_DROP pull stretch
  val boxWidth = if (isGlowBar) 64.dp else if (isHyperDrop) 38.dp else 34.dp
  val rawBoxHeight = if (isGlowBar) (activeHandleHeightDp + 36) else activeHandleHeightDp
  val maxScreenHeight = (configuration.screenHeightDp - 16).coerceAtLeast(64)
  val boxHeight = rawBoxHeight.coerceAtMost(maxScreenHeight).dp

  Box(
    modifier =
      modifier
        .width(boxWidth)
        .height(boxHeight)
        .then(backOverrideModifier)
        .semantics { contentDescription = accessibilityLabel }
        .then(gestureModifier),
    contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd,
  ) {
    val container = MaterialTheme.colorScheme.surfaceContainerHighest
    val pullOffsetPx = with(density) { (pullFraction * 5f).dp.toPx() * dir }

    when (config.handleStyle) {
      HandleStyle.PIXEL_PILL -> {
        Box(
          modifier =
            Modifier.padding(horizontal = 3.dp)
              .graphicsLayer {
                translationX = pullOffsetPx
                scaleX = 1f + pullFraction * 0.22f
                scaleY = 1f + pullFraction * 0.04f
              }
              .width(8.dp)
              .fillMaxHeight(0.80f)
              .alpha(animatedPillAlpha)
              .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.28f),
              )
              .clip(CircleShape)
              .background(container.copy(alpha = 0.92f))
              .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = 0.28f),
                shape = CircleShape,
              )
              .padding(vertical = 8.dp, horizontal = 2.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.width(3.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(primaryAccent, tertiaryAccent)))
          )
        }
      }

      HandleStyle.GLOW_BAR -> {
        Canvas(
          modifier =
            Modifier.fillMaxSize().alpha(animatedPillAlpha)
        ) {
          if (size.width <= 1f || size.height <= 1f) return@Canvas
          val w = size.width
          val h = size.height
          val verticalPad = 18.dp.toPx()
          val barH = (h - verticalPad * 2f).coerceAtLeast(32.dp.toPx())
          val topY = (h - barH) / 2f
          val pullShift = pullOffsetPx * 0.65f
          val baseEdgeX = if (isLeft) 5.dp.toPx() else w - 5.dp.toPx()
          val edgeCenterX = (baseEdgeX + pullShift).coerceIn(4.dp.toPx(), w - 4.dp.toPx())

          // Elliptical radial halo guaranteed to hit Color.Transparent strictly inside Canvas bounds
          val maxAvailableInward =
            if (isLeft) (w - edgeCenterX - 2.dp.toPx()) else (edgeCenterX - 2.dp.toPx())
          val radiusX = maxAvailableInward.coerceAtLeast(14.dp.toPx())
          val radiusY = (h * 0.46f).coerceAtLeast(24.dp.toPx())
          val baseR = 100f
          val center = Offset(edgeCenterX, h / 2f)

          withTransform({
            scale(scaleX = radiusX / baseR, scaleY = radiusY / baseR, pivot = center)
          }) {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colorStops =
                    arrayOf(
                      0.0f to primaryAccent.copy(alpha = 0.46f + pullFraction * 0.22f),
                      0.35f to primaryAccent.copy(alpha = 0.22f + pullFraction * 0.10f),
                      0.70f to tertiaryAccent.copy(alpha = 0.08f),
                      1.0f to Color.Transparent,
                    ),
                  center = center,
                  radius = baseR,
                ),
              radius = baseR,
              center = center,
            )
          }

          // Secondary tighter inner aura hugging the filament
          val innerRx = (radiusX * 0.34f).coerceAtLeast(8.dp.toPx())
          val innerRy = (barH * 0.48f).coerceAtLeast(16.dp.toPx())
          withTransform({
            scale(scaleX = innerRx / baseR, scaleY = innerRy / baseR, pivot = center)
          }) {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      Color.White.copy(alpha = 0.34f + pullFraction * 0.16f),
                      primaryAccent.copy(alpha = 0.20f),
                      Color.Transparent,
                    ),
                  center = center,
                  radius = baseR,
                ),
              radius = baseR,
              center = center,
            )
          }

          // Tapered luminous vertical core filament
          val coreW = (3.5f + pullFraction * 1.8f).dp.toPx()
          drawRoundRect(
            brush =
              Brush.verticalGradient(
                colorStops =
                  arrayOf(
                    0.0f to primaryAccent.copy(alpha = 0.0f),
                    0.18f to primaryAccent.copy(alpha = 0.90f),
                    0.50f to Color.White.copy(alpha = 0.94f),
                    0.82f to tertiaryAccent.copy(alpha = 0.90f),
                    1.0f to tertiaryAccent.copy(alpha = 0.0f),
                  ),
                startY = topY,
                endY = topY + barH,
              ),
            topLeft = Offset(edgeCenterX - coreW / 2f, topY),
            size = Size(coreW, barH),
            cornerRadius = CornerRadius(coreW / 2f, coreW / 2f),
          )
        }
      }

      HandleStyle.MINIMAL_LINE -> {
        Box(
          modifier =
            Modifier.padding(horizontal = 4.dp)
              .graphicsLayer {
                translationX = pullOffsetPx
                scaleX = 1f + pullFraction * 0.28f
              }
              .width(3.5.dp)
              .fillMaxHeight(0.72f)
              .alpha(animatedPillAlpha)
              .shadow(
                elevation = 3.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.20f),
                spotColor = Color.Black.copy(alpha = 0.26f),
              )
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  listOf(
                    primaryAccent.copy(alpha = 0.72f),
                    primaryAccent,
                    tertiaryAccent.copy(alpha = 0.85f),
                  )
                )
              )
        )
      }

      HandleStyle.HYPER_DROP -> {
        Canvas(modifier = Modifier.fillMaxSize().alpha(animatedPillAlpha)) {
          if (size.width <= 1f || size.height <= 1f) return@Canvas
          val w = size.width
          val h = size.height
          val centerY = h / 2f
          val pull = pullFraction.coerceIn(0f, 1.3f)
          val edgeX = if (isLeft) 0f else w
          val idleDepth = 6.5.dp.toPx()
          val maxPullDepth = (w - 4.dp.toPx() - idleDepth).coerceAtLeast(14.dp.toPx())
          val depth = idleDepth + (pull / 1.3f) * maxPullDepth
          val halfSpan = (h * (0.44f - pull * 0.08f)).coerceAtLeast(20.dp.toPx())
          val topY = (centerY - halfSpan).coerceAtLeast(2.dp.toPx())
          val botY = (centerY + halfSpan).coerceAtMost(h - 2.dp.toPx())
          val peakX = edgeX + dir * depth

          val rimPath =
            Path().apply {
              moveTo(edgeX, topY)
              cubicTo(
                edgeX,
                topY + halfSpan * 0.42f,
                peakX,
                centerY - halfSpan * 0.34f,
                peakX,
                centerY,
              )
              cubicTo(
                peakX,
                centerY + halfSpan * 0.34f,
                edgeX,
                botY - halfSpan * 0.42f,
                edgeX,
                botY,
              )
            }
          val bodyPath =
            Path().apply {
              addPath(rimPath)
              close()
            }

          drawPath(
            path = rimPath,
            color = Color.Black.copy(alpha = 0.24f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
          )
          drawPath(
            path = bodyPath,
            brush =
              Brush.horizontalGradient(
                colors = listOf(Color(0xFF030407), Color(0xFF10131A)),
                startX = if (isLeft) edgeX else peakX,
                endX = if (isLeft) peakX else edgeX,
              ),
          )
          drawPath(
            path = rimPath,
            color = Color.White.copy(alpha = 0.16f + pull * 0.14f),
            style = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round),
          )

          val indicatorX = edgeX + dir * (depth * 0.46f)
          if (pull < 0.20f) {
            val restAlpha = 0.34f * (1f - pull / 0.20f)
            val pillW = 1.6.dp.toPx()
            val pillH = 10.dp.toPx()
            drawRoundRect(
              color = Color.White.copy(alpha = restAlpha),
              topLeft = Offset(indicatorX - pillW / 2f, centerY - pillH / 2f),
              size = Size(pillW, pillH),
              cornerRadius = CornerRadius(pillW / 2f, pillW / 2f),
            )
          }
          val chevronAlpha = ((pull - 0.08f) * 1.45f).coerceIn(0f, 0.94f)
          if (chevronAlpha > 0.02f) {
            val chevR = (2.6.dp.toPx() + pull * 1.4.dp.toPx())
            val chevPath =
              Path().apply {
                moveTo(indicatorX - dir * chevR * 0.45f, centerY - chevR)
                lineTo(indicatorX + dir * chevR * 0.55f, centerY)
                lineTo(indicatorX - dir * chevR * 0.45f, centerY + chevR)
              }
            drawPath(
              path = chevPath,
              color = Color.White.copy(alpha = chevronAlpha),
              style =
                Stroke(
                  width = 1.6.dp.toPx(),
                  cap = StrokeCap.Round,
                  join = StrokeJoin.Round,
                ),
            )
          }
        }
      }

      HandleStyle.HYPER_DROP_PURE -> {
        Canvas(modifier = Modifier.fillMaxSize().alpha(animatedPillAlpha)) {
          if (size.width <= 1f || size.height <= 1f) return@Canvas
          val w = size.width
          val h = size.height
          val centerY = h / 2f
          val pull = pullFraction.coerceIn(0f, 1.3f)
          val edgeX = if (isLeft) 0f else w
          val idleDepth = 6.5.dp.toPx()
          val maxPullDepth = (w - 4.dp.toPx() - idleDepth).coerceAtLeast(14.dp.toPx())
          val depth = idleDepth + (pull / 1.3f) * maxPullDepth
          val halfSpan = (h * (0.44f - pull * 0.08f)).coerceAtLeast(20.dp.toPx())
          val topY = (centerY - halfSpan).coerceAtLeast(2.dp.toPx())
          val botY = (centerY + halfSpan).coerceAtMost(h - 2.dp.toPx())
          val peakX = edgeX + dir * depth

          val bodyPath =
            Path().apply {
              moveTo(edgeX, topY)
              cubicTo(
                edgeX,
                topY + halfSpan * 0.42f,
                peakX,
                centerY - halfSpan * 0.34f,
                peakX,
                centerY,
              )
              cubicTo(
                peakX,
                centerY + halfSpan * 0.34f,
                edgeX,
                botY - halfSpan * 0.42f,
                edgeX,
                botY,
              )
              close()
            }
          drawPath(path = bodyPath, color = Color.Black)
        }
      }

      HandleStyle.STEALTH -> {
        if (stealthAlpha > 0.01f) {
          Box(
            modifier =
              Modifier.padding(horizontal = 4.dp)
                .graphicsLayer {
                  translationX = pullOffsetPx
                  alpha = stealthAlpha
                  scaleX = 0.8f + pullFraction * 0.35f
                }
                .width(4.5.dp)
                .fillMaxHeight(0.60f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(primaryAccent, tertiaryAccent)))
          )
        }
      }
    }
  }
}
