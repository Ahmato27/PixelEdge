package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.apps.InstalledAppsRepository
import com.example.model.EdgeLauncherConfig
import com.example.model.SidebarSurfaceStyle
import com.example.model.SystemActionTemplate
import com.example.ui.components.PixelIconCatalog
import com.example.ui.components.compactQuickToggleLabel
import com.example.ui.components.liquidGlassOverlay
import com.example.ui.components.resolveSidebarAccent
import com.example.ui.components.resolveSidebarOnAccent
import com.example.ui.components.sidebarBorderColor
import com.example.ui.components.sidebarContentColor
import com.example.ui.components.sidebarSurfaceBrush
import kotlin.math.roundToInt

/**
 * Full-screen editor for the bottom overlay Quick Settings toggles row:
 * live overlay-styled interactive preview bar (hold & drag left/right or tap to move/remove)
 * paired with a searchable categorized catalog.
 */
@Composable
fun QuickTogglesEditorScreen(
  config: EdgeLauncherConfig,
  appsRepository: InstalledAppsRepository,
  onToggleEnabled: (Boolean) -> Unit,
  onToggleLabels: (Boolean) -> Unit,
  onSaveIds: (List<String>) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  val onAccentContainer = resolveSidebarOnAccent(config)
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val surfaceBrush = sidebarSurfaceBrush(config, accentPrimary, accentTertiary, accentContainer)
  val borderColor = sidebarBorderColor(config, accentPrimary)
  val contentColor = sidebarContentColor(config, onAccentContainer)

  val maxSlots = EdgeLauncherConfig.MAX_QUICK_TOGGLES
  val selectedIds = config.quickToggleActionIds
  val systemActions = appsRepository.systemActions

  var searchQuery by remember { mutableStateOf("") }
  var localIds by remember { mutableStateOf(selectedIds) }
  var draggingId by remember { mutableStateOf<String?>(null) }
  var selectedSlotId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(selectedIds) {
    if (draggingId == null) {
      localIds = selectedIds
    }
    if (selectedSlotId != null && selectedSlotId !in selectedIds) {
      selectedSlotId = null
    }
  }

  val isFull = localIds.size >= maxSlots
  val selectedTemplates =
    remember(localIds, systemActions) {
      localIds.mapNotNull { id -> systemActions.firstOrNull { it.actionId == id } }
    }
  val filteredCategories =
    remember(systemActions, searchQuery) {
      val q = searchQuery.trim().lowercase()
      systemActions
        .filter {
          q.isEmpty() ||
            it.label.lowercase().contains(q) ||
            it.subtitle.lowercase().contains(q) ||
            it.category.lowercase().contains(q)
        }
        .groupBy { it.category }
    }

  val selectedTemplate = selectedTemplates.firstOrNull { it.actionId == selectedSlotId }

  Box(
    modifier = modifier.fillMaxSize().navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 880.dp)
          .padding(horizontal = 16.dp),
    ) {
      // Top Navigation Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("quick_toggles_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Quick Toggles",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          Text(
            text =
              if (isFull) "Row full (${localIds.size}/$maxSlots) · arrange directly in bar"
              else "Pick up to $maxSlots toggles (${localIds.size}/$maxSlots)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TextButton(
          onClick = {
            selectedSlotId = null
            onSaveIds(EdgeLauncherConfig.DEFAULT_QUICK_TOGGLES)
          },
          modifier = Modifier.testTag("reset_quick_toggles_button"),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reset")
        }
      }

      BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
        val useSideBySide = maxWidth >= 600.dp || maxHeight < 520.dp

        if (useSideBySide) {
          Row(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            InteractiveQuickBarPreviewCard(
              config = config,
              appsRepository = appsRepository,
              templates = selectedTemplates,
              localIds = localIds,
              draggingId = draggingId,
              selectedSlotId = selectedSlotId,
              selectedTemplate = selectedTemplate,
              accentPrimary = accentPrimary,
              accentTertiary = accentTertiary,
              accentContainer = accentContainer,
              surfaceBrush = surfaceBrush,
              borderColor = borderColor,
              contentColor = contentColor,
              isLiquidGlass = isLiquidGlass,
              onToggleEnabled = onToggleEnabled,
              onToggleLabels = onToggleLabels,
              onLocalIdsChanged = { localIds = it },
              onCommitIds = onSaveIds,
              onDraggingChanged = { draggingId = it },
              onSelectSlot = { id -> selectedSlotId = if (selectedSlotId == id) null else id },
              modifier = Modifier.weight(0.47f).padding(bottom = 16.dp),
            )

            QuickTogglesCatalogList(
              filteredCategories = filteredCategories,
              selectedIds = localIds,
              isFull = isFull,
              searchQuery = searchQuery,
              accentPrimary = accentPrimary,
              accentContainer = accentContainer,
              userScrollEnabled = draggingId == null,
              onSearchChange = { searchQuery = it },
              onToggleItem = { actionId ->
                if (actionId in localIds) {
                  val next = localIds.filterNot { it == actionId }
                  localIds = next
                  onSaveIds(next)
                } else if (!isFull) {
                  val next = localIds + actionId
                  localIds = next
                  onSaveIds(next)
                }
              },
              modifier = Modifier.weight(0.53f).fillMaxHeight(),
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Fixed outside the scrollable list so horizontal dragging never fights screen scroll
            InteractiveQuickBarPreviewCard(
              config = config,
              appsRepository = appsRepository,
              templates = selectedTemplates,
              localIds = localIds,
              draggingId = draggingId,
              selectedSlotId = selectedSlotId,
              selectedTemplate = selectedTemplate,
              accentPrimary = accentPrimary,
              accentTertiary = accentTertiary,
              accentContainer = accentContainer,
              surfaceBrush = surfaceBrush,
              borderColor = borderColor,
              contentColor = contentColor,
              isLiquidGlass = isLiquidGlass,
              onToggleEnabled = onToggleEnabled,
              onToggleLabels = onToggleLabels,
              onLocalIdsChanged = { localIds = it },
              onCommitIds = onSaveIds,
              onDraggingChanged = { draggingId = it },
              onSelectSlot = { id -> selectedSlotId = if (selectedSlotId == id) null else id },
              modifier = Modifier.fillMaxWidth(),
            )

            QuickTogglesCatalogList(
              filteredCategories = filteredCategories,
              selectedIds = localIds,
              isFull = isFull,
              searchQuery = searchQuery,
              accentPrimary = accentPrimary,
              accentContainer = accentContainer,
              userScrollEnabled = draggingId == null,
              onSearchChange = { searchQuery = it },
              onToggleItem = { actionId ->
                if (actionId in localIds) {
                  val next = localIds.filterNot { it == actionId }
                  localIds = next
                  onSaveIds(next)
                } else if (!isFull) {
                  val next = localIds + actionId
                  localIds = next
                  onSaveIds(next)
                }
              },
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InteractiveQuickBarPreviewCard(
  config: EdgeLauncherConfig,
  appsRepository: InstalledAppsRepository,
  templates: List<SystemActionTemplate>,
  localIds: List<String>,
  draggingId: String?,
  selectedSlotId: String?,
  selectedTemplate: SystemActionTemplate?,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  contentColor: Color,
  isLiquidGlass: Boolean,
  onToggleEnabled: (Boolean) -> Unit,
  onToggleLabels: (Boolean) -> Unit,
  onLocalIdsChanged: (List<String>) -> Unit,
  onCommitIds: (List<String>) -> Unit,
  onDraggingChanged: (String?) -> Unit,
  onSelectSlot: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val latestLocalIds by rememberUpdatedState(localIds)

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      modifier.border(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        RoundedCornerShape(24.dp),
      ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = "Show Quick Toggles Bar",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Hold & drag horizontally, or tap any tile to move",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = config.showQuickTogglesRow,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("quick_toggles_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = "Show Toggle Labels",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Display compact names under quick toggle icons",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = config.showQuickToggleLabels,
          onCheckedChange = onToggleLabels,
          modifier = Modifier.testTag("quick_toggle_labels_switch"),
        )
      }

      // Authentic Overlay Backdrop Stage + Interactive Quick Settings Dock Mirror
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
              Brush.linearGradient(
                listOf(
                  Color(0xFF0E1420),
                  accentPrimary.copy(alpha = 0.16f),
                  accentTertiary.copy(alpha = 0.14f),
                )
              )
            )
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
      ) {
        val dockShape = RoundedCornerShape(28.dp)
        Surface(
          shape = dockShape,
          color = Color.Transparent,
          modifier =
            Modifier.widthIn(max = 392.dp)
              .fillMaxWidth()
              .alpha(if (config.showQuickTogglesRow) 1f else 0.48f)
              .clip(dockShape)
              .background(surfaceBrush)
              .liquidGlassOverlay(isLiquidGlass, accentPrimary, 28f)
              .border(1.dp, borderColor, dockShape)
              .testTag("quick_toggles_interactive_preview"),
        ) {
          if (templates.isEmpty()) {
            Box(
              modifier = Modifier.fillMaxWidth().height(78.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Dock empty — tap toggles below to add",
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.72f),
              )
            }
          } else {
            BoxWithConstraints(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
              val count = templates.size.coerceAtLeast(1)
              val gapDp = 6.dp
              val gapPx = with(density) { gapDp.toPx() }
              val totalWidthPx = with(density) { maxWidth.toPx() }
              val slotWidthPx =
                ((totalWidthPx - gapPx * (count - 1).coerceAtLeast(0)) / count).coerceAtLeast(1f)
              val slotWidthDp = with(density) { slotWidthPx.toDp() }
              val slotStridePx = slotWidthPx + gapPx
              val maxDragX = ((count - 1) * slotStridePx).coerceAtLeast(0f)

              var dragX by remember { mutableFloatStateOf(0f) }
              val barHeight = if (config.showQuickToggleLabels) 68.dp else 50.dp

              Box(modifier = Modifier.fillMaxWidth().height(barHeight)) {
                templates.forEachIndexed { index, action ->
                  key(action.actionId) {
                    val isDragging = draggingId == action.actionId
                    val isSelected = selectedSlotId == action.actionId
                    val isActive =
                      remember(action.actionId) {
                        appsRepository.readQuickToggleActiveState(action.actionId)
                      }

                    val targetSlotX = index * slotStridePx
                    val animatedSlotX by
                      animateFloatAsState(
                        targetValue = targetSlotX,
                        animationSpec =
                          spring(dampingRatio = 0.78f, stiffness = 460f),
                        label = "dock_slot_x_${action.actionId}",
                      )
                    val displayX = if (isDragging) dragX else animatedSlotX

                    val liftScale by
                      animateFloatAsState(
                        targetValue = if (isDragging) 1.08f else if (isSelected) 1.03f else 1f,
                        animationSpec =
                          spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
                        label = "dock_tile_scale_${action.actionId}",
                      )
                    val tileBg by
                      animateColorAsState(
                        targetValue =
                          if (isActive) accentPrimary else contentColor.copy(alpha = 0.09f),
                        animationSpec = tween(160, easing = FastOutSlowInEasing),
                        label = "dock_preview_bg_${action.actionId}",
                      )
                    val iconTint by
                      animateColorAsState(
                        targetValue =
                          if (isActive) Color(0xFF0A1424) else contentColor.copy(alpha = 0.94f),
                        animationSpec = tween(160, easing = FastOutSlowInEasing),
                        label = "dock_preview_tint_${action.actionId}",
                      )

                    Column(
                      modifier =
                        Modifier.width(slotWidthDp)
                          .zIndex(if (isDragging) 10f else if (isSelected) 4f else 0f)
                          .offset { IntOffset(x = displayX.roundToInt(), y = 0) }
                          .graphicsLayer {
                            scaleX = liftScale
                            scaleY = liftScale
                          }
                          .clip(RoundedCornerShape(20.dp))
                          .clickable(enabled = draggingId == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectSlot(action.actionId)
                          }
                          .pointerInput(action.actionId, slotStridePx, maxDragX) {
                            detectDragGesturesAfterLongPress(
                              onDragStart = {
                                val startIdx = latestLocalIds.indexOf(action.actionId).coerceAtLeast(0)
                                dragX = (startIdx * slotStridePx).coerceIn(0f, maxDragX)
                                onDraggingChanged(action.actionId)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                              },
                              onDrag = { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x).coerceIn(0f, maxDragX)
                                val list = latestLocalIds
                                val curIdx = list.indexOf(action.actionId)
                                val targetIdx =
                                  (dragX / slotStridePx).roundToInt().coerceIn(0, list.lastIndex)
                                if (curIdx != -1 && targetIdx != curIdx) {
                                  val mutable = list.toMutableList()
                                  val moved = mutable.removeAt(curIdx)
                                  mutable.add(targetIdx, moved)
                                  onLocalIdsChanged(mutable)
                                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                              },
                              onDragEnd = {
                                onDraggingChanged(null)
                                onCommitIds(latestLocalIds)
                              },
                              onDragCancel = {
                                onDraggingChanged(null)
                                onLocalIdsChanged(latestLocalIds)
                              },
                            )
                          }
                          .semantics { contentDescription = action.label }
                          .testTag("active_toggle_row_${action.actionId.substringAfter("://")}"),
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
                              width =
                                when {
                                  isDragging || isSelected -> 2.dp
                                  isActive -> 0.dp
                                  else -> 0.75.dp
                                },
                              color =
                                when {
                                  isDragging || isSelected -> Color.White
                                  isActive -> Color.Transparent
                                  else -> Color.White.copy(alpha = 0.14f)
                                },
                              shape = RoundedCornerShape(18.dp),
                            ),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = PixelIconCatalog.iconForKey(action.defaultIconKey),
                          contentDescription = null,
                          tint = iconTint,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                      if (config.showQuickToggleLabels) {
                        Text(
                          text = compactQuickToggleLabel(action.label),
                          fontWeight =
                            if (isActive || isSelected || isDragging) FontWeight.SemiBold
                            else FontWeight.Normal,
                          fontSize = 9.5.sp,
                          color =
                            if (isSelected || isDragging) Color.White
                            else if (isActive) accentPrimary
                            else contentColor.copy(alpha = 0.80f),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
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

      // Contextual Quick Arrange Pill Bar when a tile is tapped, or subtle gesture hint
      AnimatedContent(
        targetState = selectedTemplate,
        transitionSpec = {
          fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(120, easing = FastOutSlowInEasing))
        },
        label = "quick_toggle_arrange_bar",
      ) { sel ->
        if (sel != null) {
          val curIdx = localIds.indexOf(sel.actionId)
          val canMoveLeft = curIdx > 0
          val canMoveRight = curIdx in 0 until localIds.lastIndex
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  1.dp,
                  accentPrimary.copy(alpha = 0.35f),
                  CircleShape,
                ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                enabled = canMoveLeft,
                onClick = {
                  if (canMoveLeft) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val mutable = localIds.toMutableList()
                    val moved = mutable.removeAt(curIdx)
                    mutable.add(curIdx - 1, moved)
                    onLocalIdsChanged(mutable)
                    onCommitIds(mutable)
                  }
                },
                modifier = Modifier.testTag("quick_toggle_move_left"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                  contentDescription = "Move ${sel.label} left",
                  tint =
                    if (canMoveLeft) accentPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
                )
              }

              Text(
                text = sel.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )

              IconButton(
                enabled = canMoveRight,
                onClick = {
                  if (canMoveRight) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val mutable = localIds.toMutableList()
                    val moved = mutable.removeAt(curIdx)
                    mutable.add(curIdx + 1, moved)
                    onLocalIdsChanged(mutable)
                    onCommitIds(mutable)
                  }
                },
                modifier = Modifier.testTag("quick_toggle_move_right"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = "Move ${sel.label} right",
                  tint =
                    if (canMoveRight) accentPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
                )
              }

              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val next = localIds.filterNot { it == sel.actionId }
                  onLocalIdsChanged(next)
                  onCommitIds(next)
                },
                modifier = Modifier.testTag("quick_toggle_remove_selected"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Remove ${sel.label}",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        } else {
          Box(
            modifier = Modifier.fillMaxWidth().height(40.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text =
                if (templates.size > 1) "Tip: Hold & drag tiles in the bar, or tap one to shift left/right"
                else "Tap items below to add more quick toggles",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickTogglesCatalogList(
  filteredCategories: Map<String, List<SystemActionTemplate>>,
  selectedIds: List<String>,
  isFull: Boolean,
  searchQuery: String,
  accentPrimary: Color,
  accentContainer: Color,
  userScrollEnabled: Boolean,
  onSearchChange: (String) -> Unit,
  onToggleItem: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.testTag("quick_toggles_editor_list"),
    userScrollEnabled = userScrollEnabled,
    contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Search Bar
    item(key = "search_bar") {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search toggles & controls…") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().testTag("quick_toggles_search"),
      )
    }

    // Categorized Catalog
    filteredCategories.forEach { (category, actions) ->
      item(key = "cat_$category") {
        Text(
          text = category.uppercase(),
          fontSize = 10.5.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        )
      }
      items(actions, key = { it.actionId }) { action ->
        val isSelected = action.actionId in selectedIds
        val canAdd = isSelected || !isFull
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (isSelected) accentContainer.copy(alpha = 0.48f)
                else MaterialTheme.colorScheme.surfaceContainerLow
              )
              .border(
                width = if (isSelected) 1.dp else 0.75.dp,
                color =
                  if (isSelected) accentPrimary.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp),
              )
              .clickable(enabled = canAdd) { onToggleItem(action.actionId) }
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (isSelected) accentPrimary.copy(alpha = 0.16f)
                  else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center,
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
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = action.label,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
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
