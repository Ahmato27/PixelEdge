package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarAccentPalette
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle

val OVERLAY_HORIZONTAL_PADDING = 18.dp
val OVERLAY_MAX_WIDTH = 480.dp
const val OVERLAY_CONTAINER_CORNER_DP = 24f
val OVERLAY_CONTAINER_CORNER = 24.dp

@Composable
fun resolveSidebarAccent(config: EdgeLauncherConfig): Triple<Color, Color, Color> {
  val palette = config.sidebarAccentPalette
  return if (palette == SidebarAccentPalette.DYNAMIC) {
    Triple(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.tertiary,
      MaterialTheme.colorScheme.primaryContainer,
    )
  } else {
    Triple(Color(palette.primaryHex), Color(palette.tertiaryHex), Color(palette.containerHex))
  }
}

@Composable
fun resolveSidebarOnAccent(config: EdgeLauncherConfig): Color {
  return if (config.sidebarAccentPalette == SidebarAccentPalette.DYNAMIC) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    Color(config.sidebarAccentPalette.onContainerHex)
  }
}

@Composable
fun sidebarSurfaceBrush(
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
): Brush {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
  return when (config.sidebarSurfaceStyle) {
    // Clean iOS-style uniform translucent frosted glass (pairs with real background blur)
    SidebarSurfaceStyle.LIQUID_GLASS ->
      if (isDark) {
        Brush.verticalGradient(
          colorStops =
            arrayOf(
              0.0f to Color(0xFFFFFFFF).copy(alpha = 0.16f),
              0.18f to Color(0xFF1F2735).copy(alpha = 0.46f),
              0.82f to Color(0xFF141A24).copy(alpha = 0.50f),
              1.0f to Color(0xFFFFFFFF).copy(alpha = 0.10f),
            )
        )
      } else {
        Brush.verticalGradient(
          colorStops =
            arrayOf(
              0.0f to Color.White.copy(alpha = 0.62f),
              0.50f to Color(0xFFF3F6FB).copy(alpha = 0.48f),
              1.0f to Color.White.copy(alpha = 0.56f),
            )
        )
      }
    SidebarSurfaceStyle.FROSTED_GLASS ->
      Brush.verticalGradient(
        listOf(
          MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.68f else 0.78f),
          MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.62f else 0.72f),
        )
      )
    SidebarSurfaceStyle.MATERIAL_TONAL ->
      Brush.verticalGradient(
        listOf(accentContainer.copy(alpha = 0.94f), accentContainer.copy(alpha = 0.84f))
      )
    SidebarSurfaceStyle.OBSIDIAN_PILL ->
      Brush.verticalGradient(listOf(Color(0xF20E121A), Color(0xF2141A24)))
    SidebarSurfaceStyle.EXPRESSIVE_GRADIENT ->
      Brush.verticalGradient(
        listOf(
          accentContainer.copy(alpha = 0.94f),
          MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
          accentTertiary.copy(alpha = 0.28f),
        )
      )
  }
}

@Composable
fun sidebarBorderColor(
  config: EdgeLauncherConfig,
  accentPrimary: Color,
): Color {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
  return when (config.sidebarSurfaceStyle) {
    SidebarSurfaceStyle.LIQUID_GLASS ->
      if (isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.68f)
    SidebarSurfaceStyle.OBSIDIAN_PILL -> accentPrimary.copy(alpha = 0.34f)
    SidebarSurfaceStyle.EXPRESSIVE_GRADIENT -> accentPrimary.copy(alpha = 0.52f)
    SidebarSurfaceStyle.MATERIAL_TONAL -> accentPrimary.copy(alpha = 0.36f)
    SidebarSurfaceStyle.FROSTED_GLASS -> Color.White.copy(alpha = if (isDark) 0.18f else 0.48f)
  }
}

@Composable
fun sidebarContentColor(
  config: EdgeLauncherConfig,
  onAccentContainer: Color,
): Color {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.45f
  return when (config.sidebarSurfaceStyle) {
    SidebarSurfaceStyle.OBSIDIAN_PILL -> Color(0xFFE9EEF7)
    SidebarSurfaceStyle.MATERIAL_TONAL -> onAccentContainer
    SidebarSurfaceStyle.LIQUID_GLASS -> if (isDark) Color(0xFFF6F8FC) else Color(0xFF141821)
    else -> MaterialTheme.colorScheme.onSurface
  }
}

/**
 * Adds a crisp, minimalist iOS-style specular hairline rim around frosted Liquid Glass
 * surfaces without any stray inner shade blobs.
 */
fun Modifier.liquidGlassOverlay(
  enabled: Boolean,
  accentPrimary: Color,
  cornerRadiusDp: Float = 36f,
): Modifier =
  if (!enabled) this
  else
    this.drawWithContent {
      drawContent()
      val r = cornerRadiusDp.dp.toPx()
      val strokeW = 1.dp.toPx()
      // Crisp diagonal glass bevel rim (bright upper-left catchlight, soft mid, subtle lower-right)
      drawRoundRect(
        brush =
          Brush.linearGradient(
            colorStops =
              arrayOf(
                0.0f to Color.White.copy(alpha = 0.54f),
                0.30f to Color.White.copy(alpha = 0.14f),
                0.68f to Color.White.copy(alpha = 0.05f),
                1.0f to Color.White.copy(alpha = 0.28f),
              ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
          ),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokeW),
      )
      // Delicate recessed inner top highlight line mimicking curved optical glass thickness
      val inset = strokeW * 1.15f
      val innerW = (size.width - inset * 2f).coerceAtLeast(0f)
      val innerH = (size.height - inset * 2f).coerceAtLeast(0f)
      if (innerW > 0f && innerH > 0f) {
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colorStops =
                arrayOf(
                  0.0f to Color.White.copy(alpha = 0.20f),
                  0.14f to Color.Transparent,
                  0.88f to Color.Transparent,
                  1.0f to accentPrimary.copy(alpha = 0.08f),
                )
            ),
          topLeft = Offset(inset, inset),
          size = androidx.compose.ui.geometry.Size(innerW, innerH),
          cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f)),
          style = Stroke(width = 0.75.dp.toPx()),
        )
      }
    }

/**
 * Draws a whisper-clean single expanding ripple from the assigned screen edge during
 * Water Drop open animation (no murky background blobs).
 */
@Composable
fun WaterDropBloomEffect(
  visible: Boolean,
  isLeft: Boolean,
  verticalFraction: Float,
  accentPrimary: Color,
  accentTertiary: Color,
  isLiquidGlass: Boolean,
  dismissProgress: Float = 0f,
  modifier: Modifier = Modifier,
) {
  val rippleProgress = remember { Animatable(0f) }

  LaunchedEffect(visible) {
    if (visible) {
      rippleProgress.snapTo(0f)
      rippleProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
      )
    } else {
      rippleProgress.snapTo(0f)
    }
  }

  val rp = rippleProgress.value
  val fade = (1f - dismissProgress.coerceIn(0f, 1f))
  if (rp <= 0.01f || rp >= 0.99f || fade <= 0.01f) return

  Canvas(modifier = modifier.fillMaxSize()) {
    val originX = if (isLeft) 0f else size.width
    val originY = size.height * verticalFraction.coerceIn(0.2f, 0.8f)
    val dir = if (isLeft) 1f else -1f

    val radius = 22.dp.toPx() + rp * 180.dp.toPx()
    val alpha = (1f - rp) * (if (isLiquidGlass) 0.28f else 0.22f) * fade
    drawCircle(
      color = (if (isLiquidGlass) Color.White else accentPrimary).copy(alpha = alpha),
      radius = radius,
      center = Offset(originX + dir * (10.dp.toPx() + rp * 18.dp.toPx()), originY),
      style = Stroke(width = (1.8f - rp * 1.1f).coerceAtLeast(0.75f).dp.toPx()),
    )
  }
}

enum class OverlayUiRegion {
  TOP_HEADER,
  SIDEBAR,
  BOTTOM_SLIDERS,
  BOTTOM_DOCK,
}

fun overlayRegionEnterTransition(
  region: OverlayUiRegion,
  animation: SidebarOpenAnimation,
  isLeft: Boolean,
  verticalFraction: Float,
  isCentered: Boolean = false,
): EnterTransition {
  val regionDelay =
    when (region) {
      OverlayUiRegion.TOP_HEADER -> 0
      OverlayUiRegion.SIDEBAR -> 0
      OverlayUiRegion.BOTTOM_SLIDERS -> 8
      OverlayUiRegion.BOTTOM_DOCK -> 16
    }
  val dirSign = if (isLeft) -1 else 1
  val edgeOriginX = if (isLeft) 0f else 1f
  val edgeBiasX = if (isLeft) 0.14f else 0.86f
  val smoothSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
  val smoothOffsetSpring = spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.84f, stiffness = 420f)

  return when (animation) {
    SidebarOpenAnimation.WATER_DROP ->
      when (region) {
        OverlayUiRegion.SIDEBAR ->
          scaleIn(
            initialScale = if (isCentered) 0.84f else 0.76f,
            transformOrigin =
              TransformOrigin(
                if (isCentered) 0.5f else edgeOriginX,
                if (isCentered) 0.5f else verticalFraction,
              ),
            animationSpec = smoothSpring,
          ) + fadeIn(tween(145, easing = FastOutSlowInEasing))
        OverlayUiRegion.TOP_HEADER ->
          scaleIn(
            initialScale = 0.91f,
            transformOrigin = TransformOrigin(edgeBiasX, 0.25f),
            animationSpec = smoothSpring,
          ) +
            slideInHorizontally(
              initialOffsetX = { 14 * dirSign },
              animationSpec = smoothOffsetSpring,
            ) +
            fadeIn(tween(145, easing = FastOutSlowInEasing))
        OverlayUiRegion.BOTTOM_SLIDERS,
        OverlayUiRegion.BOTTOM_DOCK ->
          scaleIn(
            initialScale = 0.91f,
            transformOrigin =
              TransformOrigin(
                edgeBiasX,
                if (region == OverlayUiRegion.BOTTOM_SLIDERS) 0.85f else 1f,
              ),
            animationSpec = smoothSpring,
          ) +
            slideInHorizontally(
              initialOffsetX = { 14 * dirSign },
              animationSpec = smoothOffsetSpring,
            ) +
            fadeIn(tween(145, delayMillis = regionDelay, easing = FastOutSlowInEasing))
      }

    SidebarOpenAnimation.BUBBLE_POP ->
      scaleIn(
        initialScale = if (region == OverlayUiRegion.SIDEBAR) 0.90f else 0.88f,
        transformOrigin = TransformOrigin(0.5f, 0.5f),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 460f),
      ) + fadeIn(tween(135, delayMillis = regionDelay, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.ELASTIC_GLIDE ->
      when (region) {
        OverlayUiRegion.SIDEBAR ->
          slideInHorizontally(
            initialOffsetX = { full ->
              val dist = if (isCentered) full / 5 + 20 else full / 2 + 20
              dist * dirSign
            },
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
          ) + fadeIn(tween(135, easing = FastOutSlowInEasing))
        OverlayUiRegion.TOP_HEADER,
        OverlayUiRegion.BOTTOM_SLIDERS,
        OverlayUiRegion.BOTTOM_DOCK ->
          slideInHorizontally(
            initialOffsetX = { full -> (full / 4).coerceAtLeast(32) * dirSign },
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
          ) + fadeIn(tween(135, delayMillis = regionDelay, easing = FastOutSlowInEasing))
      }

    SidebarOpenAnimation.FAN_BLOOM ->
      when (region) {
        OverlayUiRegion.SIDEBAR ->
          scaleIn(
            initialScale = 0.90f,
            transformOrigin =
              TransformOrigin(
                if (isCentered) 0.5f else edgeOriginX,
                if (isCentered) 0.5f else verticalFraction,
              ),
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
          ) + fadeIn(tween(150, easing = FastOutSlowInEasing))
        OverlayUiRegion.TOP_HEADER ->
          slideInVertically(
            initialOffsetY = { -14 },
            animationSpec = smoothOffsetSpring,
          ) +
            slideInHorizontally(
              initialOffsetX = { 14 * dirSign },
              animationSpec = smoothOffsetSpring,
            ) +
            scaleIn(
              initialScale = 0.93f,
              transformOrigin = TransformOrigin(edgeBiasX, 1f),
              animationSpec = smoothSpring,
            ) +
            fadeIn(tween(150, easing = FastOutSlowInEasing))
        OverlayUiRegion.BOTTOM_SLIDERS,
        OverlayUiRegion.BOTTOM_DOCK ->
          slideInVertically(
            initialOffsetY = { if (region == OverlayUiRegion.BOTTOM_DOCK) 18 else 14 },
            animationSpec = smoothOffsetSpring,
          ) +
            slideInHorizontally(
              initialOffsetX = { 14 * dirSign },
              animationSpec = smoothOffsetSpring,
            ) +
            scaleIn(
              initialScale = 0.93f,
              transformOrigin = TransformOrigin(edgeBiasX, 0f),
              animationSpec = smoothSpring,
            ) +
            fadeIn(tween(150, delayMillis = regionDelay, easing = FastOutSlowInEasing))
      }

    SidebarOpenAnimation.SOFT_FADE ->
      slideInHorizontally(
        initialOffsetX = { 12 * dirSign },
        animationSpec = tween(195, delayMillis = regionDelay, easing = FastOutSlowInEasing),
      ) + fadeIn(tween(195, delayMillis = regionDelay, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.GENTLE_RISE ->
      slideInVertically(
        initialOffsetY = {
          when (region) {
            OverlayUiRegion.TOP_HEADER -> 12
            OverlayUiRegion.SIDEBAR -> 14
            OverlayUiRegion.BOTTOM_SLIDERS -> 16
            OverlayUiRegion.BOTTOM_DOCK -> 18
          }
        },
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 430f),
      ) +
        scaleIn(
          initialScale = 0.96f,
          transformOrigin = TransformOrigin(0.5f, 0.5f),
          animationSpec = spring(dampingRatio = 0.88f, stiffness = 430f),
        ) +
        fadeIn(tween(165, delayMillis = regionDelay, easing = FastOutSlowInEasing))
  }
}

fun overlayRegionExitTransition(
  region: OverlayUiRegion,
  animation: SidebarOpenAnimation,
  isLeft: Boolean,
  verticalFraction: Float,
): ExitTransition {
  val dirSign = if (isLeft) -1 else 1
  val edgeBiasX = if (isLeft) 0.14f else 0.86f
  val exitSpec = tween<Float>(180, easing = FastOutSlowInEasing)

  return when (animation) {
    SidebarOpenAnimation.WATER_DROP ->
      scaleOut(
        targetScale = 0.90f,
        transformOrigin =
          TransformOrigin(
            edgeBiasX,
            when (region) {
              OverlayUiRegion.TOP_HEADER -> 0.25f
              OverlayUiRegion.SIDEBAR -> verticalFraction
              OverlayUiRegion.BOTTOM_SLIDERS -> 0.85f
              OverlayUiRegion.BOTTOM_DOCK -> 1f
            },
          ),
        animationSpec = exitSpec,
      ) +
        slideOutHorizontally(
          targetOffsetX = { 14 * dirSign },
          animationSpec = tween(180, easing = FastOutSlowInEasing),
        ) +
        fadeOut(tween(160, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.BUBBLE_POP ->
      scaleOut(
        targetScale = 0.88f,
        transformOrigin = TransformOrigin(0.5f, 0.5f),
        animationSpec = exitSpec,
      ) + fadeOut(tween(160, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.ELASTIC_GLIDE ->
      slideOutHorizontally(
        targetOffsetX = { full -> (full / 4).coerceAtLeast(32) * dirSign },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
      ) + fadeOut(tween(160, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.FAN_BLOOM ->
      slideOutVertically(
        targetOffsetY = { if (region == OverlayUiRegion.TOP_HEADER) -14 else 16 },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
      ) +
        scaleOut(
          targetScale = 0.93f,
          transformOrigin =
            TransformOrigin(edgeBiasX, if (region == OverlayUiRegion.TOP_HEADER) 1f else 0f),
          animationSpec = exitSpec,
        ) +
        fadeOut(tween(160, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.SOFT_FADE ->
      slideOutHorizontally(
        targetOffsetX = { 12 * dirSign },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
      ) + fadeOut(tween(180, easing = FastOutSlowInEasing))

    SidebarOpenAnimation.GENTLE_RISE ->
      slideOutVertically(
        targetOffsetY = { 16 },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
      ) + fadeOut(tween(160, easing = FastOutSlowInEasing))
  }
}
