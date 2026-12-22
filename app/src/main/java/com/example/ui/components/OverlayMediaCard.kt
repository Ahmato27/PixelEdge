package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarSurfaceStyle
import com.example.notifications.ActiveMediaInfo
import com.example.notifications.NotificationListenerState

/**
 * Compact frosted/liquid-glass Now Playing card displayed above the bottom quick controls bar
 * when an active media session is detected by [com.example.notifications.EdgeNotificationListenerService].
 */
@Composable
fun OverlayMediaCard(
  overlayVisible: Boolean,
  media: ActiveMediaInfo?,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  dismissProgress: Float = 0f,
  onAppOpened: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val cardCorner = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))
  val showCard = overlayVisible && config.showMediaControls && media != null

  AnimatedVisibility(
    visible = showCard,
    enter =
      expandVertically(
        expandFrom = Alignment.Bottom,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      ) + fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
    exit =
      fadeOut(tween(durationMillis = 140, easing = FastOutSlowInEasing)) +
        shrinkVertically(
          shrinkTowards = Alignment.Bottom,
          animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        ),
    modifier =
      modifier.graphicsLayer {
        translationY = easedDismiss * 36f
        alpha = (1f - easedDismiss * 1.25f).coerceIn(0f, 1f)
      },
  ) {
    val active = media ?: return@AnimatedVisibility
    val artBitmap = remember(active.albumArt) { active.albumArt?.asImageBitmap() }

    Row(
      modifier =
        Modifier.widthIn(max = OVERLAY_MAX_WIDTH)
          .fillMaxWidth()
          .clip(cardCorner)
          .background(surfaceBrush)
          .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
          .border(1.dp, borderColor, cardCorner)
          .padding(horizontal = 10.dp, vertical = 8.dp)
          .testTag("overlay_media_card"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Album art + track info (tapping opens the active player app)
      Row(
        modifier =
          Modifier.weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              if (NotificationListenerState.openActiveMediaApp(context)) {
                onAppOpened()
              }
            }
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(accentPrimary.copy(alpha = 0.22f))
              .border(0.75.dp, borderColor, RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          if (artBitmap != null) {
            Image(
              bitmap = artBitmap,
              contentDescription = active.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = accentPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          Text(
            text = active.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = active.artist,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.5.sp,
            color = contentColor.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Direct MediaSession transport controls
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        IconButton(
          onClick = {
            if (config.hapticFeedback) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            NotificationListenerState.skipPrevious()
          },
          enabled = active.canSkipPrevious,
          modifier = Modifier.size(34.dp).testTag("media_prev_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous track",
            tint = contentColor.copy(alpha = if (active.canSkipPrevious) 0.90f else 0.35f),
            modifier = Modifier.size(20.dp),
          )
        }

        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(accentPrimary)
              .clickable(enabled = active.canPlayPause) {
                if (config.hapticFeedback) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                NotificationListenerState.togglePlayPause()
              }
              .testTag("media_play_pause_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (active.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (active.isPlaying) "Pause" else "Play",
            tint = Color(0xFF0A1424),
            modifier = Modifier.size(21.dp),
          )
        }

        IconButton(
          onClick = {
            if (config.hapticFeedback) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            NotificationListenerState.skipNext()
          },
          enabled = active.canSkipNext,
          modifier = Modifier.size(34.dp).testTag("media_next_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            tint = contentColor.copy(alpha = if (active.canSkipNext) 0.90f else 0.35f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
