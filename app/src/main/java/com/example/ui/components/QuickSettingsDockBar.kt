package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.apps.InstalledAppsRepository
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarSurfaceStyle
import com.example.model.SystemActionTemplate

fun compactQuickToggleLabel(label: String): String =
  when (label) {
    "Network Panel", "Internet Panel" -> "Network"
    "Volume Panel" -> "Volume"
    "NFC Panel" -> "NFC"
    "Auto-Rotate" -> "Rotate"
    "Auto Bright" -> "Auto"
    "Ringer Mode" -> "Ringer"
    "Play / Pause" -> "Play"
    "Next Track" -> "Next"
    "Prev Track" -> "Prev"
    "Media Player" -> "Player"
    "Cast Screen" -> "Cast"
    "Airplane Mode" -> "Airplane"
    "Do Not Disturb" -> "DND"
    "Battery Saver" -> "Saver"
    "Dev Options" -> "Dev"
    else -> label.substringBefore(' ')
  }

/**
 * Single sleek horizontal row of 4–5 customizable quick settings toggles pinned at the bottom
 * of the sidebar overlay. Dynamic music controls stack smoothly right on top of this bar.
 */
@Composable
fun QuickSettingsTogglesDock(
  overlayVisible: Boolean,
  config: EdgeLauncherConfig,
  appsRepository: InstalledAppsRepository,
  accentPrimary: Color,
  accentTertiary: Color = accentPrimary,
  contentColor: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  dismissProgress: Float = 0f,
  isLeft: Boolean = true,
  verticalFraction: Float = 0.5f,
  onToggleExecuted: (actionId: String, isInstant: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val templates =
    remember(config.quickToggleActionIds, appsRepository) {
      config.quickToggleActionIds
        .mapNotNull { appsRepository.findSystemAction(it) }
        .take(EdgeLauncherConfig.MAX_QUICK_TOGGLES)
    }
  val showTogglesRow = config.showQuickTogglesRow && templates.isNotEmpty()
  if (!showTogglesRow && !config.showMediaControlsBar) return

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  var stateRevision by remember { mutableIntStateOf(0) }
  val systemMusicPlaying by rememberSystemMusicPlaying(overlayVisible)
  val mediaSession by com.example.notifications.EdgeMediaSessionBridge.mediaState.collectAsState()
  var isMusicPlaying by remember { mutableStateOf(systemMusicPlaying) }
  var lastObservedSystemPlaying by remember { mutableStateOf<Boolean?>(null) }
  var lastPlayToggleUptimeMs by remember { mutableLongStateOf(0L) }

  LaunchedEffect(overlayVisible) {
    if (overlayVisible) {
      com.example.notifications.EdgeMediaSessionBridge.syncActiveSessions(context)
    }
  }

  LaunchedEffect(overlayVisible, systemMusicPlaying) {
    val nowUptime = android.os.SystemClock.uptimeMillis()
    if (!overlayVisible) {
      if (!systemMusicPlaying) {
        isMusicPlaying = false
      }
      lastObservedSystemPlaying = null
      return@LaunchedEffect
    }
    stateRevision++
    val prevSystem = lastObservedSystemPlaying
    if (prevSystem == null) {
      isMusicPlaying = systemMusicPlaying
    } else if (systemMusicPlaying != prevSystem) {
      if (systemMusicPlaying == isMusicPlaying || (nowUptime - lastPlayToggleUptimeMs) > 900L) {
        isMusicPlaying = systemMusicPlaying
      }
    }
    lastObservedSystemPlaying = systemMusicPlaying
  }

  val effectiveMediaPlaying = mediaSession?.isPlaying ?: isMusicPlaying
  val showMediaPlayerBar =
    config.showMediaControlsBar && (effectiveMediaPlaying || mediaSession != null)
  if (!showTogglesRow && !showMediaPlayerBar) return

  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))

  AnimatedVisibility(
    visible = overlayVisible,
    enter =
      overlayRegionEnterTransition(
        region = OverlayUiRegion.BOTTOM_DOCK,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    exit =
      overlayRegionExitTransition(
        region = OverlayUiRegion.BOTTOM_DOCK,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    modifier =
      modifier.graphicsLayer {
        translationY = easedDismiss * 48f
        scaleX = 1f - 0.08f * easedDismiss
        scaleY = 1f - 0.08f * easedDismiss
        alpha = (1f - easedDismiss * 1.25f).coerceIn(0f, 1f)
      },
  ) {
    val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
    Surface(
      shape = containerShape,
      color = Color.Transparent,
      modifier =
        Modifier.widthIn(max = OVERLAY_MAX_WIDTH)
          .fillMaxWidth()
          .clip(containerShape)
          .background(surfaceBrush)
          .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
          .border(1.dp, borderColor, containerShape)
          .testTag("quick_toggles_dock"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        val defaultPlayerLabel =
          remember(appsRepository) { appsRepository.resolveDefaultMediaPlayerLabel() }
        AnimatedVisibility(
          visible = showMediaPlayerBar,
          enter =
            expandVertically(
              expandFrom = Alignment.Bottom,
              animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            ) + fadeIn(tween(durationMillis = 190, delayMillis = 45, easing = FastOutSlowInEasing)),
          exit =
            fadeOut(tween(durationMillis = 130, easing = FastOutSlowInEasing)) +
              shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = tween(durationMillis = 200, delayMillis = 25, easing = FastOutSlowInEasing),
              ),
        ) {
          QuickSettingsMusicVisualizer(
            accentPrimary = accentPrimary,
            accentTertiary = accentTertiary,
            contentColor = contentColor,
            isPlaying = effectiveMediaPlaying,
            playerLabel = mediaSession?.appLabel ?: defaultPlayerLabel,
            trackTitle = mediaSession?.title,
            trackArtist = mediaSession?.artist,
            albumArt = if (config.showMediaAlbumArt) mediaSession?.albumArt else null,
            showWaveform = config.showMediaWaveform,
            showBottomDivider = showTogglesRow,
            onPreviousTrack = {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              com.example.notifications.EdgeMediaSessionBridge.skipToPrevious(appsRepository)
            },
            onPlayPause = {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              lastPlayToggleUptimeMs = android.os.SystemClock.uptimeMillis()
              if (mediaSession == null) {
                isMusicPlaying = !isMusicPlaying
              }
              com.example.notifications.EdgeMediaSessionBridge.togglePlayPause(appsRepository)
              stateRevision++
            },
            onNextTrack = {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              com.example.notifications.EdgeMediaSessionBridge.skipToNext(appsRepository)
            },
            onOpenMediaPlayer = {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              com.example.notifications.EdgeMediaSessionBridge.openPlayer(context, appsRepository)
              onToggleExecuted("action://media_player", false)
            },
            modifier = Modifier.testTag("quick_toggles_music_visualizer"),
          )
        }

        if (showTogglesRow) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          templates.forEach { action ->
            val isPlayPauseAction = action.actionId == "action://play_pause"
            val isActive =
              if (isPlayPauseAction) {
                effectiveMediaPlaying
              } else {
                remember(action.actionId, stateRevision) {
                  appsRepository.readQuickToggleActiveState(action.actionId)
                }
              }
            val isInstant = appsRepository.isInstantSystemActionId(action.actionId)
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val pressScale by
              animateFloatAsState(
                targetValue = if (pressed) 0.88f else 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                label = "quick_toggle_scale",
              )
            val tileBg by
              animateColorAsState(
                targetValue =
                  if (isActive) accentPrimary else contentColor.copy(alpha = 0.09f),
                animationSpec = tween(160),
                label = "quick_toggle_bg",
              )
            val iconTint by
              animateColorAsState(
                targetValue = if (isActive) Color(0xFF0A1424) else contentColor.copy(alpha = 0.94f),
                animationSpec = tween(160),
                label = "quick_toggle_tint",
              )
            val displayLabel =
              if (isPlayPauseAction) {
                if (effectiveMediaPlaying) "Pause" else "Play"
              } else {
                compactQuickToggleLabel(action.label)
              }
            val semanticLabel =
              if (isPlayPauseAction) {
                if (effectiveMediaPlaying) "Pause" else "Play"
              } else {
                action.label
              }

            Column(
              modifier =
                Modifier.weight(1f)
                  .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                  }
                  .clip(RoundedCornerShape(20.dp))
                  .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                      if (config.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      }
                      if (isPlayPauseAction) {
                        lastPlayToggleUptimeMs = android.os.SystemClock.uptimeMillis()
                        if (mediaSession == null) {
                          isMusicPlaying = !isMusicPlaying
                        }
                        com.example.notifications.EdgeMediaSessionBridge.togglePlayPause(appsRepository)
                      } else {
                        appsRepository.executeSystemActionById(action.actionId)
                      }
                      stateRevision++
                      onToggleExecuted(action.actionId, isInstant)
                    },
                  )
                  .semantics { contentDescription = semanticLabel }
                  .testTag("quick_toggle_${action.actionId.substringAfter("://")}"),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement =
                Arrangement.spacedBy(if (config.showQuickToggleLabels) 3.dp else 0.dp),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(tileBg)
                    .border(
                      width = if (isActive) 0.dp else 0.75.dp,
                      color = if (isActive) Color.Transparent else Color.White.copy(alpha = 0.14f),
                      shape = RoundedCornerShape(18.dp),
                    ),
                contentAlignment = Alignment.Center,
              ) {
                if (isPlayPauseAction) {
                  AnimatedContent(
                    targetState = effectiveMediaPlaying,
                    transitionSpec = {
                      (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f, animationSpec = tween(160))) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.78f, animationSpec = tween(120)))
                    },
                    label = "play_pause_icon_transition",
                  ) { playing ->
                    Icon(
                      imageVector = if (playing) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                      contentDescription = null,
                      tint = iconTint,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                } else {
                  Icon(
                    imageVector = PixelIconCatalog.iconForKey(action.defaultIconKey),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              if (config.showQuickToggleLabels) {
                Text(
                  text = displayLabel,
                  fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                  fontSize = 9.5.sp,
                  color = if (isActive) accentPrimary else contentColor.copy(alpha = 0.78f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier =
                    Modifier.testTag(
                      "quick_toggle_label_${action.actionId.substringAfter("://")}"
                    ),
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

/**
 * Compact customization card displayed inside the Grids tab so users can toggle, preview,
 * and edit their bottom quick settings row without crowding the live sidebar editor.
 */
@Composable
fun QuickTogglesPreviewCard(
  config: EdgeLauncherConfig,
  appsRepository: InstalledAppsRepository,
  accentPrimary: Color,
  accentContainer: Color,
  onToggleEnabled: (Boolean) -> Unit,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val templates =
    remember(config.quickToggleActionIds, appsRepository) {
      config.quickToggleActionIds
        .mapNotNull { appsRepository.findSystemAction(it) }
        .take(EdgeLauncherConfig.MAX_QUICK_TOGGLES)
    }

  Surface(
    onClick = onEditClick,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      modifier
        .fillMaxWidth()
        .border(
          1.dp,
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
          CircleShape,
        )
        .testTag("quick_toggles_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Tune,
        contentDescription = null,
        tint = accentPrimary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Quick Toggles",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Surface(shape = CircleShape, color = accentContainer.copy(alpha = 0.65f)) {
        Text(
          text = "${templates.size}/${EdgeLauncherConfig.MAX_QUICK_TOGGLES}",
          fontSize = 10.sp,
          color = accentPrimary,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
      Spacer(modifier = Modifier.weight(1f))
      TextButton(
        onClick = onEditClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.testTag("edit_quick_toggles_button"),
      ) {
        Text("Edit", style = MaterialTheme.typography.labelLarge, color = accentPrimary)
      }
      Switch(
        checked = config.showQuickTogglesRow,
        onCheckedChange = onToggleEnabled,
        modifier = Modifier.testTag("quick_toggles_switch"),
      )
    }
  }
}

/**
 * Modal bottom sheet for customizing the 4–5 quick settings toggles pinned at the bottom of
 * the overlay: add/remove from the categorized system tools catalog, reorder, or reset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTogglesEditorSheet(
  selectedIds: List<String>,
  systemActions: List<SystemActionTemplate>,
  accentPrimary: Color,
  accentContainer: Color,
  onSaveIds: (List<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val maxSlots = EdgeLauncherConfig.MAX_QUICK_TOGGLES
  val selectedTemplates =
    remember(selectedIds, systemActions) {
      selectedIds.mapNotNull { id -> systemActions.firstOrNull { it.actionId == id } }
    }
  val categories = remember(systemActions) { systemActions.groupBy { it.category } }
  val isFull = selectedIds.size >= maxSlots

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Customize Quick Toggles",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (isFull) "Row full ($maxSlots/$maxSlots). Remove one to swap."
              else "Pick up to $maxSlots toggles for the bottom overlay row.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        TextButton(
          onClick = { onSaveIds(EdgeLauncherConfig.DEFAULT_QUICK_TOGGLES) },
          modifier = Modifier.testTag("reset_quick_toggles_button"),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reset")
        }
      }

      // Active Row with smooth hold-and-drag reorder + remove
      val haptic = LocalHapticFeedback.current
      val density = LocalDensity.current
      val rowStepPx = with(density) { 60.dp.toPx() }
      val currentIds by rememberUpdatedState(selectedIds)
      var draggingId by remember { mutableStateOf<String?>(null) }
      var dragAccumY by remember { mutableFloatStateOf(0f) }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "ACTIVE ROW (${selectedTemplates.size}/$maxSlots)",
              fontSize = 10.sp,
              color = accentPrimary,
            )
            if (selectedTemplates.size > 1) {
              Text(
                text = "Hold & drag to reorder",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (selectedTemplates.isEmpty()) {
            Text(
              text = "No toggles selected yet — tap items below to add.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            selectedTemplates.forEach { action ->
              val isDragging = draggingId == action.actionId
              val dragScale by
                animateFloatAsState(
                  targetValue = if (isDragging) 1.03f else 1f,
                  animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                  label = "quick_toggle_drag_scale",
                )
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                      translationY = if (isDragging) dragAccumY else 0f
                      scaleX = dragScale
                      scaleY = dragScale
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (isDragging) accentContainer.copy(alpha = 0.85f)
                      else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .border(
                      width = if (isDragging) 1.5.dp else 0.dp,
                      color = if (isDragging) accentPrimary else Color.Transparent,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .pointerInput(action.actionId) {
                      detectDragGesturesAfterLongPress(
                        onDragStart = {
                          draggingId = action.actionId
                          dragAccumY = 0f
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          dragAccumY += dragAmount.y
                          val list = currentIds
                          val curIndex = list.indexOf(action.actionId)
                          if (curIndex != -1) {
                            if (dragAccumY >= rowStepPx * 0.65f && curIndex < list.lastIndex) {
                              val mutable = list.toMutableList()
                              val moved = mutable.removeAt(curIndex)
                              mutable.add(curIndex + 1, moved)
                              onSaveIds(mutable)
                              dragAccumY -= rowStepPx
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (dragAccumY <= -rowStepPx * 0.65f && curIndex > 0) {
                              val mutable = list.toMutableList()
                              val moved = mutable.removeAt(curIndex)
                              mutable.add(curIndex - 1, moved)
                              onSaveIds(mutable)
                              dragAccumY += rowStepPx
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                          }
                        },
                        onDragEnd = {
                          draggingId = null
                          dragAccumY = 0f
                        },
                        onDragCancel = {
                          draggingId = null
                          dragAccumY = 0f
                        },
                      )
                    }
                    .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("active_toggle_row_${action.actionId.substringAfter("://")}"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.DragHandle,
                  contentDescription = "Hold and drag to reorder ${action.label}",
                  tint =
                    if (isDragging) accentPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(accentContainer.copy(alpha = 0.7f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = PixelIconCatalog.iconForKey(action.defaultIconKey),
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = action.label,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = { onSaveIds(selectedIds.filterNot { it == action.actionId }) },
                ) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Remove ${action.label}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Full Categorized Catalog Picker
      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        categories.forEach { (category, actions) ->
          item(key = "cat_$category") {
            Text(
              text = category.uppercase(),
              fontSize = 10.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
            )
          }
          items(actions, key = { it.actionId }) { action ->
            val isSelected = action.actionId in selectedIds
            val canAdd = isSelected || !isFull
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    if (isSelected) accentContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainer
                  )
                  .clickable(enabled = canAdd) {
                    if (isSelected) {
                      onSaveIds(selectedIds.filterNot { it == action.actionId })
                    } else if (!isFull) {
                      onSaveIds(selectedIds + action.actionId)
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = PixelIconCatalog.iconForKey(action.defaultIconKey),
                contentDescription = null,
                tint =
                  if (isSelected) accentPrimary
                  else if (canAdd) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = action.label,
                  style = MaterialTheme.typography.bodyMedium,
                  color =
                    if (canAdd) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.40f),
                  maxLines = 1,
                )
                Text(
                  text = action.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (canAdd) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (isSelected) {
                Icon(
                  Icons.Rounded.Check,
                  contentDescription = "Selected",
                  tint = accentPrimary,
                  modifier = Modifier.size(20.dp),
                )
              } else if (canAdd) {
                Icon(
                  Icons.Rounded.Add,
                  contentDescription = "Add",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
