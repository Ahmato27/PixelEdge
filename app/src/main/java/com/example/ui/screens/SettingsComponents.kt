package com.example.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.HandleStyle
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle
import com.example.ui.components.liquidGlassOverlay
import com.example.ui.theme.iconShapeForStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun SettingsSubPageScaffold(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  content: LazyListScope.() -> Unit,
) {
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  val maxPanelWidth = if (isLandscape) 760.dp else 600.dp

  Column(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("settings_subpage_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back to Settings",
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("settings_subpage_list"),
      contentPadding =
        PaddingValues(
          start = 20.dp,
          end = 20.dp,
          top = 16.dp,
          bottom = 32.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Spacer(modifier = Modifier.fillMaxWidth().widthIn(max = maxPanelWidth).height(0.dp))
      }
      content()
    }
  }
}

@Composable
internal fun SubPageSection(content: @Composable () -> Unit) {
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = if (isLandscape) 760.dp else 600.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    content()
  }
}

@Composable
internal fun SettingBlockHeader(title: String, description: String) {
  Column(modifier = Modifier.padding(bottom = 4.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = description,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
internal fun PanelDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    modifier = Modifier.padding(vertical = 8.dp),
  )
}

@Composable
internal fun GroupDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
    modifier = Modifier.padding(vertical = 4.dp),
  )
}

@Composable
internal fun SettingGroupCard(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      Modifier.fillMaxWidth()
        .border(
          width = 0.75.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
          shape = RoundedCornerShape(22.dp),
        ),
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { content() }
  }
}

@Composable
internal fun SurfaceStyleSwatch(
  style: SidebarSurfaceStyle,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
) {
  val brush =
    when (style) {
      SidebarSurfaceStyle.LIQUID_GLASS ->
        Brush.linearGradient(
          listOf(
            Color.White.copy(alpha = 0.55f),
            accentPrimary.copy(alpha = 0.45f),
            accentTertiary.copy(alpha = 0.45f),
          )
        )
      SidebarSurfaceStyle.FROSTED_GLASS ->
        Brush.linearGradient(
          listOf(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
          )
        )
      SidebarSurfaceStyle.MATERIAL_TONAL ->
        Brush.linearGradient(listOf(accentContainer, accentPrimary.copy(alpha = 0.45f)))
      SidebarSurfaceStyle.OBSIDIAN_PILL ->
        Brush.linearGradient(listOf(Color(0xFF0A0D12), Color(0xFF1F2735)))
      SidebarSurfaceStyle.EXPRESSIVE_GRADIENT ->
        Brush.linearGradient(listOf(accentPrimary, accentTertiary))
    }
  Box(
    modifier =
      Modifier.size(28.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(brush)
        .border(
          width = 1.dp,
          color =
            if (style == SidebarSurfaceStyle.LIQUID_GLASS) Color.White.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(10.dp),
        )
  )
}

@Composable
internal fun HandleStylePreview(style: HandleStyle, accent: Color, selected: Boolean) {
  val tint =
    if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
  Box(
    modifier =
      Modifier.size(width = 18.dp, height = 28.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f)),
    contentAlignment = Alignment.Center,
  ) {
    when (style) {
      HandleStyle.PIXEL_PILL ->
        Box(modifier = Modifier.width(5.dp).height(18.dp).clip(CircleShape).background(tint))
      HandleStyle.GLOW_BAR ->
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            brush = Brush.radialGradient(listOf(tint.copy(alpha = 0.9f), tint.copy(alpha = 0f))),
            radius = size.minDimension * 0.68f,
          )
          drawLine(
            color = tint,
            start = Offset(size.width / 2f, size.height * 0.2f),
            end = Offset(size.width / 2f, size.height * 0.8f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      HandleStyle.MINIMAL_LINE ->
        Box(modifier = Modifier.width(2.dp).height(18.dp).clip(CircleShape).background(tint))
      HandleStyle.HYPER_DROP ->
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val cy = h / 2f
          val edgeX = w
          val peakX = w - 8.5.dp.toPx()
          val topY = h * 0.14f
          val botY = h * 0.86f
          val half = (botY - topY) / 2f
          val rim =
            androidx.compose.ui.graphics.Path().apply {
              moveTo(edgeX, topY)
              cubicTo(edgeX, topY + half * 0.42f, peakX, cy - half * 0.34f, peakX, cy)
              cubicTo(peakX, cy + half * 0.34f, edgeX, botY - half * 0.42f, edgeX, botY)
            }
          val body =
            androidx.compose.ui.graphics.Path().apply {
              addPath(rim)
              close()
            }
          drawPath(path = body, color = Color(0xFF07090D))
          drawPath(
            path = rim,
            color = if (selected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.34f),
            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
          )
          drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = 1.3.dp.toPx(),
            center = Offset(edgeX - 4.dp.toPx(), cy),
          )
        }
      HandleStyle.HYPER_DROP_PURE ->
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val cy = h / 2f
          val edgeX = w
          val peakX = w - 8.5.dp.toPx()
          val topY = h * 0.14f
          val botY = h * 0.86f
          val half = (botY - topY) / 2f
          val body =
            androidx.compose.ui.graphics.Path().apply {
              moveTo(edgeX, topY)
              cubicTo(edgeX, topY + half * 0.42f, peakX, cy - half * 0.34f, peakX, cy)
              cubicTo(peakX, cy + half * 0.34f, edgeX, botY - half * 0.42f, edgeX, botY)
              close()
            }
          drawPath(path = body, color = Color.Black)
        }
      HandleStyle.STEALTH ->
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawRoundRect(
            color = tint.copy(alpha = 0.7f),
            topLeft = Offset(size.width * 0.30f, size.height * 0.16f),
            size = Size(size.width * 0.40f, size.height * 0.68f),
            cornerRadius = CornerRadius(6f, 6f),
            style =
              Stroke(
                width = 1.3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
              ),
          )
        }
    }
  }
}

@Composable
internal fun AnimationPreviewStage(
  config: EdgeLauncherConfig,
  replayKey: Int,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
  onReplay: () -> Unit,
) {
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
  val isLeft = activeEdgeSide == EdgeSide.LEFT
  val dir = if (isLeft) 1f else -1f
  val shape = iconShapeForStyle(config.iconShape)
  val itemCount = 4
  val anim = config.sidebarOpenAnimation

  val scaleXAnims = remember { List(itemCount) { Animatable(1f) } }
  val scaleYAnims = remember { List(itemCount) { Animatable(1f) } }
  val txAnims = remember { List(itemCount) { Animatable(0f) } }
  val tyAnims = remember { List(itemCount) { Animatable(0f) } }
  val rotAnims = remember { List(itemCount) { Animatable(0f) } }
  val alphaAnims = remember { List(itemCount) { Animatable(1f) } }
  val rippleProgress = remember { Animatable(0f) }

  LaunchedEffect(anim, replayKey, activeEdgeSide) {
    val mid = (itemCount - 1) / 2f
    rippleProgress.snapTo(0f)
    if (anim == SidebarOpenAnimation.WATER_DROP) {
      launch { rippleProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
    }
    repeat(itemCount) { idx ->
      val rel = idx - mid
      launch {
        when (anim) {
          SidebarOpenAnimation.WATER_DROP -> {
            scaleXAnims[idx].snapTo(0.26f)
            scaleYAnims[idx].snapTo(0.45f)
            txAnims[idx].snapTo(-26f * dir)
            tyAnims[idx].snapTo(-rel * 16f)
            rotAnims[idx].snapTo(0f)
            alphaAnims[idx].snapTo(0f)
            delay((abs(rel) * 48L).toLong())
            launch { alphaAnims[idx].animateTo(1f, tween(160)) }
            launch { txAnims[idx].animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 360f)) }
            launch { tyAnims[idx].animateTo(0f, spring(dampingRatio = 0.74f, stiffness = 340f)) }
            launch { scaleYAnims[idx].animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 340f)) }
            scaleXAnims[idx].animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 360f))
          }
          SidebarOpenAnimation.BUBBLE_POP -> {
            scaleXAnims[idx].snapTo(0.44f)
            scaleYAnims[idx].snapTo(0.44f)
            txAnims[idx].snapTo(0f)
            tyAnims[idx].snapTo(0f)
            rotAnims[idx].snapTo(0f)
            alphaAnims[idx].snapTo(0f)
            delay(idx * 55L)
            launch { alphaAnims[idx].animateTo(1f, tween(130)) }
            launch { scaleYAnims[idx].animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 460f)) }
            scaleXAnims[idx].animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 460f))
          }
          SidebarOpenAnimation.ELASTIC_GLIDE -> {
            scaleXAnims[idx].snapTo(1f)
            scaleYAnims[idx].snapTo(1f)
            txAnims[idx].snapTo(-46f * dir)
            tyAnims[idx].snapTo(0f)
            rotAnims[idx].snapTo(0f)
            alphaAnims[idx].snapTo(1f)
            delay(idx * 24L)
            txAnims[idx].animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 420f))
          }
          SidebarOpenAnimation.FAN_BLOOM -> {
            scaleXAnims[idx].snapTo(0.80f)
            scaleYAnims[idx].snapTo(0.80f)
            txAnims[idx].snapTo(-22f * dir)
            tyAnims[idx].snapTo(-rel * 22f)
            rotAnims[idx].snapTo(rel * -10f * dir)
            alphaAnims[idx].snapTo(0f)
            delay(idx * 34L)
            launch { alphaAnims[idx].animateTo(1f, tween(150)) }
            launch { rotAnims[idx].animateTo(0f, tween(250, easing = FastOutSlowInEasing)) }
            launch { txAnims[idx].animateTo(0f, tween(250, easing = FastOutSlowInEasing)) }
            launch { tyAnims[idx].animateTo(0f, tween(250, easing = FastOutSlowInEasing)) }
            launch { scaleYAnims[idx].animateTo(1f, tween(230, easing = FastOutSlowInEasing)) }
            scaleXAnims[idx].animateTo(1f, tween(230, easing = FastOutSlowInEasing))
          }
          SidebarOpenAnimation.SOFT_FADE -> {
            scaleXAnims[idx].snapTo(1f)
            scaleYAnims[idx].snapTo(1f)
            txAnims[idx].snapTo(-14f * dir)
            tyAnims[idx].snapTo(0f)
            rotAnims[idx].snapTo(0f)
            alphaAnims[idx].snapTo(0f)
            delay(idx * 18L)
            launch { txAnims[idx].animateTo(0f, tween(280, easing = FastOutSlowInEasing)) }
            alphaAnims[idx].animateTo(1f, tween(280, easing = FastOutSlowInEasing))
          }
          SidebarOpenAnimation.GENTLE_RISE -> {
            scaleXAnims[idx].snapTo(0.96f)
            scaleYAnims[idx].snapTo(0.96f)
            txAnims[idx].snapTo(0f)
            tyAnims[idx].snapTo(24f)
            rotAnims[idx].snapTo(0f)
            alphaAnims[idx].snapTo(0f)
            delay(idx * 30L)
            launch { alphaAnims[idx].animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
            launch { scaleXAnims[idx].animateTo(1f, spring(dampingRatio = 0.90f, stiffness = 340f)) }
            launch { scaleYAnims[idx].animateTo(1f, spring(dampingRatio = 0.90f, stiffness = 340f)) }
            tyAnims[idx].animateTo(0f, spring(dampingRatio = 0.90f, stiffness = 320f))
          }
        }
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
    modifier =
      Modifier.fillMaxWidth()
        .height(140.dp)
        .border(1.dp, accentPrimary.copy(alpha = 0.28f), RoundedCornerShape(22.dp)),
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
      if (
        anim == SidebarOpenAnimation.WATER_DROP &&
          rippleProgress.value > 0f &&
          rippleProgress.value < 1f
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val p = rippleProgress.value
          val cx = if (isLeft) 10.dp.toPx() else size.width - 10.dp.toPx()
          val cy = size.height / 2f
          drawCircle(
            color = accentPrimary.copy(alpha = (1f - p) * 0.4f),
            radius = 16.dp.toPx() + p * 84.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }

      Column(
        modifier =
          Modifier.align(if (isLeft) Alignment.CenterEnd else Alignment.CenterStart)
            .widthIn(max = 190.dp),
        horizontalAlignment = if (isLeft) Alignment.End else Alignment.Start,
      ) {
        Text(
          text = anim.label,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = anim.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          onClick = onReplay,
          shape = CircleShape,
          color = accentContainer,
          modifier = Modifier.height(48.dp).testTag("replay_animation_preview"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay,
              contentDescription = "Replay animation preview",
              tint = accentPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Replay",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Column(
        modifier =
          Modifier.align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        repeat(itemCount) { i ->
          val isCenter = i == 1 || i == 2
          Box(
            modifier =
              Modifier.size(22.dp)
                .graphicsLayer {
                  scaleX = scaleXAnims[i].value
                  scaleY = scaleYAnims[i].value
                  translationX = txAnims[i].value
                  translationY = tyAnims[i].value
                  rotationZ = rotAnims[i].value
                  alpha = alphaAnims[i].value
                }
                .clip(shape)
                .background(
                  Brush.linearGradient(
                    listOf(
                      if (isCenter) accentPrimary else accentTertiary.copy(alpha = 0.72f),
                      if (isCenter) accentTertiary else accentPrimary.copy(alpha = 0.55f),
                    )
                  )
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.35f), shape)
          )
        }
      }
    }
  }
}

@Composable
internal fun LayoutSilhouetteIcon(layout: SidebarLayoutStyle, accent: Color, selected: Boolean) {
  val color =
    if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
  Box(
    modifier =
      Modifier.size(42.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f)),
    contentAlignment = Alignment.Center,
  ) {
    when (layout) {
      SidebarLayoutStyle.CENTERED_GRID -> {
        Column(
          verticalArrangement = Arrangement.spacedBy(3.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              repeat(2) {
                Box(
                  modifier =
                    Modifier.width(14.dp)
                      .height(7.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(color)
                )
              }
            }
          }
        }
      }
      SidebarLayoutStyle.CENTERED_TILES -> {
        Column(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              repeat(2) {
                Box(
                  modifier =
                    Modifier.size(12.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(color)
                )
              }
            }
          }
        }
      }
      SidebarLayoutStyle.CENTERED_BOARD -> {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(9.dp))
              .border(1.5.dp, color, RoundedCornerShape(9.dp))
              .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(2) {
              Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(2) {
                  Box(
                    modifier =
                      Modifier.width(10.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color.copy(alpha = 0.72f))
                  )
                }
              }
            }
          }
        }
      }
      SidebarLayoutStyle.CENTERED_ACCENT -> {
        Column(
          verticalArrangement = Arrangement.spacedBy(4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              repeat(2) {
                Row(
                  modifier =
                    Modifier.width(15.dp)
                      .height(10.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .border(1.dp, color, RoundedCornerShape(4.dp))
                      .padding(2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(5.dp).clip(RoundedCornerShape(2.dp)).background(color)
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun LiveBubbleSidebarPreview(
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
  onPreviewSidebar: () -> Unit,
) {
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
  val activeVerticalPos = config.effectiveVerticalPosition(isLandscape)
  val activeHandleHeightDp = config.effectiveHandleHeightDp(isLandscape)
  val isLeft = activeEdgeSide == EdgeSide.LEFT
  val shape = iconShapeForStyle(config.iconShape)
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val isBoard = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_BOARD
  val isTiles = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_TILES
  val isAccent = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_ACCENT

  val previewBrush =
    when (config.sidebarSurfaceStyle) {
      SidebarSurfaceStyle.LIQUID_GLASS ->
        Brush.verticalGradient(
          listOf(
            Color.White.copy(alpha = 0.28f),
            accentPrimary.copy(alpha = 0.16f),
            accentTertiary.copy(alpha = 0.24f),
          )
        )
      SidebarSurfaceStyle.FROSTED_GLASS ->
        Brush.verticalGradient(
          listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f),
          )
        )
      SidebarSurfaceStyle.MATERIAL_TONAL ->
        Brush.verticalGradient(
          listOf(accentContainer.copy(alpha = 0.95f), accentContainer.copy(alpha = 0.8f))
        )
      SidebarSurfaceStyle.OBSIDIAN_PILL ->
        Brush.verticalGradient(listOf(Color(0xFF0E121A), Color(0xFF151B26)))
      SidebarSurfaceStyle.EXPRESSIVE_GRADIENT ->
        Brush.verticalGradient(
          listOf(
            accentContainer.copy(alpha = 0.96f),
            MaterialTheme.colorScheme.surfaceContainerLow,
            accentTertiary.copy(alpha = 0.32f),
          )
        )
    }

  Surface(
    shape = RoundedCornerShape(30.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      Modifier.fillMaxWidth()
        .widthIn(max = if (isLandscape) 760.dp else 600.dp)
        .border(1.dp, accentPrimary.copy(alpha = 0.25f), RoundedCornerShape(30.dp)),
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxWidth()
          .height(if (isLandscape) 160.dp else 172.dp)
          .background(
            Brush.linearGradient(
              listOf(
                MaterialTheme.colorScheme.surfaceContainerLowest,
                MaterialTheme.colorScheme.surfaceContainer,
              )
            )
          )
          .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      Column(
        modifier =
          Modifier.align(Alignment.CenterStart)
            .widthIn(max = if (isLandscape) 340.dp else 210.dp),
        horizontalAlignment = Alignment.Start,
      ) {
        Surface(shape = CircleShape, color = accentContainer.copy(alpha = 0.82f)) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = accentPrimary,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (isLandscape) "LIVE · LANDSCAPE" else "LIVE PREVIEW",
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = config.sidebarLayoutStyle.label,
          fontWeight = FontWeight.SemiBold,
          fontSize = 20.sp,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${config.sidebarSurfaceStyle.label} · ${config.sidebarOpenAnimation.label}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FilledTonalButton(
          onClick = onPreviewSidebar,
          shape = CircleShape,
          modifier = Modifier.height(48.dp).testTag("preview_animation_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Try Live", style = MaterialTheme.typography.labelMedium)
        }
      }

      val itemCorner = RoundedCornerShape(12.dp)
      val rowsCount = if (isTiles) 2 else 3
      val previewGridContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          repeat(rowsCount) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              repeat(2) { c ->
                val highlight = r == 0 && c == 0
                Box(
                  modifier =
                    Modifier.width(if (isTiles) 48.dp else 54.dp)
                      .height(if (isTiles) 34.dp else 22.dp)
                      .clip(itemCorner)
                      .background(
                        if (isBoard) {
                          if (highlight) accentPrimary.copy(alpha = 0.22f)
                          else Color.White.copy(alpha = 0.12f)
                        } else Color.Transparent
                      )
                      .let { b ->
                        if (isBoard) b
                        else b.background(previewBrush).liquidGlassOverlay(isLiquidGlass, accentPrimary, 12f)
                      }
                      .border(
                        width = if (highlight) 1.5.dp else 0.75.dp,
                        color =
                          if (highlight) accentPrimary
                          else Color.White.copy(alpha = if (isLiquidGlass) 0.45f else 0.22f),
                        shape = itemCorner,
                      ),
                  contentAlignment = if (isTiles) Alignment.Center else Alignment.CenterStart,
                ) {
                  if (isAccent) {
                    Box(
                      modifier =
                        Modifier.padding(start = 4.dp)
                          .size(13.dp)
                          .clip(RoundedCornerShape(5.dp))
                          .background(accentPrimary.copy(alpha = 0.24f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Box(
                        modifier =
                          Modifier.size(8.dp)
                            .clip(shape)
                            .background(if (highlight) accentPrimary else accentTertiary)
                      )
                    }
                  } else {
                    Box(
                      modifier =
                        Modifier.padding(start = if (isTiles) 0.dp else 6.dp)
                          .size(if (isTiles) 14.dp else 11.dp)
                          .clip(shape)
                          .background(
                            if (highlight) accentPrimary else accentTertiary.copy(alpha = 0.65f)
                          )
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (isBoard) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .padding(end = 6.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(previewBrush)
              .liquidGlassOverlay(isLiquidGlass, accentPrimary, 16f)
              .border(
                1.dp,
                Color.White.copy(alpha = if (isLiquidGlass) 0.45f else 0.22f),
                RoundedCornerShape(16.dp),
              )
              .padding(7.dp)
        ) {
          previewGridContent()
        }
      } else {
        Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) {
          previewGridContent()
        }
      }

      val pillHeight = (activeHandleHeightDp * 0.30f).dp.coerceIn(24.dp, 64.dp)
      val pillY by
        animateDpAsState(
          targetValue = ((maxHeight - pillHeight) * activeVerticalPos).coerceAtLeast(0.dp),
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "settings_handle_y",
        )
      if (
        config.handleStyle == HandleStyle.HYPER_DROP ||
          config.handleStyle == HandleStyle.HYPER_DROP_PURE
      ) {
        val isPureBlackDrop = config.handleStyle == HandleStyle.HYPER_DROP_PURE
        Canvas(
          modifier =
            Modifier.align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
              .offset(x = if (isLeft) (-16).dp else 16.dp, y = pillY)
              .width(12.dp)
              .height(pillHeight)
        ) {
          val edgeX = if (isLeft) 0f else size.width
          val peakX = if (isLeft) size.width * 0.75f else size.width * 0.25f
          val cy = size.height / 2f
          val half = size.height * 0.46f
          val topY = cy - half
          val botY = cy + half
          val rim =
            androidx.compose.ui.graphics.Path().apply {
              moveTo(edgeX, topY)
              cubicTo(edgeX, topY + half * 0.42f, peakX, cy - half * 0.34f, peakX, cy)
              cubicTo(peakX, cy + half * 0.34f, edgeX, botY - half * 0.42f, edgeX, botY)
            }
          val body =
            androidx.compose.ui.graphics.Path().apply {
              addPath(rim)
              close()
            }
          drawPath(
            path = body,
            color = if (isPureBlackDrop) Color.Black else Color(0xFF05070A),
          )
          if (!isPureBlackDrop) {
            drawPath(
              path = rim,
              color = Color.White.copy(alpha = 0.26f),
              style = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round),
            )
          }
        }
      } else {
        Box(
          modifier =
            Modifier.align(if (isLeft) Alignment.TopStart else Alignment.TopEnd)
              .offset(x = if (isLeft) (-10).dp else 10.dp, y = pillY)
              .width(if (config.handleStyle == HandleStyle.MINIMAL_LINE) 3.dp else 5.dp)
              .height(pillHeight)
              .clip(CircleShape)
              .background(
                if (config.handleStyle == HandleStyle.STEALTH) accentPrimary.copy(alpha = 0.28f)
                else accentPrimary
              )
        )
      }
    }
  }
}

@Composable
internal fun ExpressiveOptionTile(
  label: String,
  subtitle: String,
  selected: Boolean,
  accentPrimary: Color,
  accentContainer: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color =
      if (selected) accentContainer
      else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
    modifier =
      modifier.border(
        width = if (selected) 1.5.dp else 0.75.dp,
        color =
          if (selected) accentPrimary
          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(18.dp),
      ),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (selected) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = accentPrimary,
            modifier = Modifier.size(15.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun ExpressiveSlider(
  label: String,
  description: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  accent: Color,
  onValueChange: (Float) -> Unit,
  testTag: String? = null,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, style = MaterialTheme.typography.titleSmall)
      Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
        Text(
          text = valueText,
          fontSize = 11.sp,
          color = accent,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
      }
    }
    Text(
      text = description,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    )
  }
}

@Composable
internal fun ExpressiveToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    )
  }
}
