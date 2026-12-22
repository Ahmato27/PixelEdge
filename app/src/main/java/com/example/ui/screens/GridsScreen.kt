package com.example.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.apps.InstalledAppsRepository
import com.example.model.EdgeLauncherConfig
import com.example.model.GridPage
import com.example.model.GridPageWithShortcuts
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutItem
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarSurfaceStyle
import com.example.model.SystemActionTemplate
import com.example.ui.components.AppPickerSheet
import com.example.ui.components.IconEditorSheet
import com.example.ui.components.OVERLAY_CONTAINER_CORNER
import com.example.ui.components.OVERLAY_CONTAINER_CORNER_DP
import com.example.ui.components.PixelIconCatalog
import com.example.ui.components.QuickTogglesPreviewCard
import com.example.ui.components.ShortcutIconView
import com.example.ui.components.liquidGlassOverlay
import com.example.ui.components.resolveSidebarAccent
import com.example.ui.components.resolveSidebarOnAccent
import com.example.ui.components.sidebarBorderColor
import com.example.ui.components.sidebarContentColor
import com.example.ui.components.sidebarSurfaceBrush

@Composable
fun GridsScreen(
  config: EdgeLauncherConfig,
  pages: List<GridPageWithShortcuts>,
  installedApps: List<InstalledAppInfo>,
  appsRepository: InstalledAppsRepository,
  hasOverlayPermission: Boolean = false,
  onToggleSystemOverlay: (Boolean) -> Unit = {},
  onRequestOverlayPermission: () -> Unit = {},
  onOpenInAppDrawer: () -> Unit = {},
  onAddPage: (String, String) -> Unit,
  onRenamePage: (GridPage, String) -> Unit,
  onDeletePage: (Long) -> Unit,
  onAddAppShortcut: (Long, InstalledAppInfo) -> Unit,
  onAddSystemAction: (Long, SystemActionTemplate) -> Unit,
  onAddWebShortcut: (Long, String, String) -> Unit,
  onUpdateShortcut: (ShortcutItem) -> Unit,
  onDeleteShortcut: (Long) -> Unit,
  onMoveShortcut: (List<ShortcutItem>, Int, Int) -> Unit,
  onUpdateShowQuickTogglesRow: (Boolean) -> Unit = {},
  onOpenQuickTogglesEditor: () -> Unit = {},
  hasBottomPill: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var selectedPageId by remember { mutableLongStateOf(pages.firstOrNull()?.page?.id ?: -1L) }
  LaunchedEffect(pages) {
    if (pages.none { it.page.id == selectedPageId }) {
      selectedPageId = pages.firstOrNull()?.page?.id ?: -1L
    }
  }

  val activePageGroup = pages.firstOrNull { it.page.id == selectedPageId } ?: pages.firstOrNull()
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  val onAccentContainer = resolveSidebarOnAccent(config)
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val surfaceBrush = sidebarSurfaceBrush(config, accentPrimary, accentTertiary, accentContainer)
  val borderColor = sidebarBorderColor(config, accentPrimary)
  val contentColor = sidebarContentColor(config, onAccentContainer)
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

  var showAppPicker by remember { mutableStateOf(false) }
  var editingShortcut by remember { mutableStateOf<ShortcutItem?>(null) }
  var showNewPageDialog by remember { mutableStateOf(false) }
  var showRenamePageDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize().navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = if (isLandscape) 940.dp else 680.dp)
          .padding(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = if (hasBottomPill) 92.dp else 18.dp,
          ),
      verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
    ) {
      if (isLandscape) {
        // Compact single-row header + page chips in landscape to maximize live editor height
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Shortcut Grids",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            itemsIndexed(pages, key = { _, g -> g.page.id }) { _, group ->
              val isSelected = group.page.id == activePageGroup?.page?.id
              FilterChip(
                selected = isSelected,
                onClick = { selectedPageId = group.page.id },
                label = { Text("${group.page.title} (${group.shortcuts.size})") },
                leadingIcon = {
                  Icon(
                    imageVector = PixelIconCatalog.iconForKey(group.page.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            }
          }
          CompactOverlayToolbar(
            config = config,
            hasOverlayPermission = hasOverlayPermission,
            accentPrimary = accentPrimary,
            accentContainer = accentContainer,
            onToggleSystemOverlay = onToggleSystemOverlay,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onOpenInAppDrawer = onOpenInAppDrawer,
          )
          IconButton(
            onClick = { showNewPageDialog = true },
            modifier = Modifier.testTag("new_page_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.new_page))
          }
        }
      } else {
        // Top Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Shortcut Grids",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = "Live mirror of your ${config.sidebarLayoutStyle.label} layout",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { showNewPageDialog = true },
            modifier = Modifier.testTag("new_page_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.new_page))
          }
        }

        // Compact System Overlay toggle + Slide Open preview row (moved from removed Studio tab)
        CompactOverlayToolbar(
          config = config,
          hasOverlayPermission = hasOverlayPermission,
          accentPrimary = accentPrimary,
          accentContainer = accentContainer,
          onToggleSystemOverlay = onToggleSystemOverlay,
          onRequestOverlayPermission = onRequestOverlayPermission,
          onOpenInAppDrawer = onOpenInAppDrawer,
          modifier = Modifier.fillMaxWidth(),
        )

        // Page Chips
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          itemsIndexed(pages, key = { _, g -> g.page.id }) { _, group ->
            val isSelected = group.page.id == activePageGroup?.page?.id
            FilterChip(
              selected = isSelected,
              onClick = { selectedPageId = group.page.id },
              label = { Text("${group.page.title} (${group.shortcuts.size})") },
              leadingIcon = {
                Icon(
                  imageVector = PixelIconCatalog.iconForKey(group.page.iconKey),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
        }
      }

      if (activePageGroup != null) {
        // Live WYSIWYG Center Grid Mockup Frame (fills remaining height cleanly above the bottom pill)
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .clip(RoundedCornerShape(28.dp))
              .background(
                Brush.linearGradient(
                  listOf(
                    MaterialTheme.colorScheme.surfaceContainerLowest,
                    MaterialTheme.colorScheme.surfaceContainerLow,
                  )
                )
              )
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                RoundedCornerShape(28.dp),
              )
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = activePageGroup.page.title,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    "${config.sidebarLayoutStyle.label} · ${activePageGroup.shortcuts.size} pinned · Hold & drag to reorder",
                  style = MaterialTheme.typography.labelSmall,
                  color = accentPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                IconButton(onClick = { showRenamePageDialog = true }) {
                  Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Rename page",
                    modifier = Modifier.size(18.dp),
                  )
                }
                if (pages.size > 1) {
                  IconButton(onClick = { onDeletePage(activePageGroup.page.id) }) {
                    Icon(
                      Icons.Rounded.DeleteOutline,
                      contentDescription = "Delete page",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              if (activePageGroup.shortcuts.isEmpty()) {
                val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
                Surface(
                  onClick = { showAppPicker = true },
                  shape = containerShape,
                  color = Color.Transparent,
                  modifier =
                    Modifier.clip(containerShape)
                      .background(surfaceBrush)
                      .border(1.dp, borderColor, containerShape),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Icon(
                      Icons.Rounded.Apps,
                      contentDescription = null,
                      tint = contentColor.copy(alpha = 0.6f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = "Tap + to add apps",
                      style = MaterialTheme.typography.labelSmall,
                      color = contentColor.copy(alpha = 0.8f),
                    )
                  }
                }
              } else {
                CenteredGridMirrorCard(
                  shortcuts = activePageGroup.shortcuts,
                  config = config,
                  accentPrimary = accentPrimary,
                  borderColor = borderColor,
                  contentColor = contentColor,
                  surfaceBrush = surfaceBrush,
                  isLiquidGlass = isLiquidGlass,
                  appsRepository = appsRepository,
                  onEditShortcut = { editingShortcut = it },
                  onMoveShortcut = onMoveShortcut,
                )
              }
            }

            Button(
              onClick = { showAppPicker = true },
              shape = CircleShape,
              modifier = Modifier.testTag("add_shortcut_fab"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.add_shortcut))
            }
          }
        }
      }

      // Compact customizable bottom quick settings dock row link (opens full-screen editor page)
      QuickTogglesPreviewCard(
        config = config,
        appsRepository = appsRepository,
        accentPrimary = accentPrimary,
        accentContainer = accentContainer,
        onToggleEnabled = onUpdateShowQuickTogglesRow,
        onEditClick = onOpenQuickTogglesEditor,
      )
    }
  }

  if (showAppPicker && activePageGroup != null) {
    AppPickerSheet(
      installedApps = installedApps,
      systemActions = appsRepository.systemActions,
      onPickApp = { app -> onAddAppShortcut(activePageGroup.page.id, app) },
      onPickSystemAction = { action -> onAddSystemAction(activePageGroup.page.id, action) },
      onAddWebLink = { title, url -> onAddWebShortcut(activePageGroup.page.id, title, url) },
      onDismiss = { showAppPicker = false },
    )
  }

  val shortcutToEdit = editingShortcut
  if (shortcutToEdit != null && activePageGroup != null) {
    IconEditorSheet(
      shortcut = shortcutToEdit,
      iconShape = config.iconShape,
      appsRepository = appsRepository,
      onSave = onUpdateShortcut,
      onDelete = {
        onDeleteShortcut(shortcutToEdit.id)
        editingShortcut = null
      },
      onDismiss = { editingShortcut = null },
    )
  }

  if (showNewPageDialog) {
    PageNameDialog(
      title = "Create Grid Page",
      initialName = "",
      onConfirm = { name ->
        onAddPage(name, "star")
        showNewPageDialog = false
      },
      onDismiss = { showNewPageDialog = false },
    )
  }

  if (showRenamePageDialog && activePageGroup != null) {
    PageNameDialog(
      title = "Rename Grid Page",
      initialName = activePageGroup.page.title,
      onConfirm = { name ->
        onRenamePage(activePageGroup.page, name)
        showRenamePageDialog = false
      },
      onDismiss = { showRenamePageDialog = false },
    )
  }
}



@Composable
private fun CompactOverlayToolbar(
  config: EdgeLauncherConfig,
  hasOverlayPermission: Boolean,
  accentPrimary: Color,
  accentContainer: Color,
  onToggleSystemOverlay: (Boolean) -> Unit,
  onRequestOverlayPermission: () -> Unit,
  onOpenInAppDrawer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier =
        Modifier.height(48.dp)
          .border(
            width = 1.dp,
            color =
              if (config.systemOverlayEnabled && hasOverlayPermission) {
                accentPrimary.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
              },
            shape = CircleShape,
          ),
    ) {
      Row(
        modifier = Modifier.padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(CircleShape)
              .background(
                if (config.systemOverlayEnabled && hasOverlayPermission) accentPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
              )
        )
        if (!hasOverlayPermission) {
          TextButton(
            onClick = onRequestOverlayPermission,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.height(48.dp).testTag("grant_overlay_button"),
          ) {
            Icon(
              Icons.Rounded.Security,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.grant_permission),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
            )
          }
        } else {
          Text(
            text = if (config.systemOverlayEnabled) "Overlay On" else "Overlay Off",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
          Switch(
            checked = config.systemOverlayEnabled,
            onCheckedChange = onToggleSystemOverlay,
            modifier = Modifier.testTag("system_overlay_switch"),
          )
        }
      }
    }

    FilledTonalButton(
      onClick = onOpenInAppDrawer,
      shape = CircleShape,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
      modifier = Modifier.height(48.dp).testTag("slide_open_button"),
    ) {
      Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.test_launcher_btn),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun CenteredGridMirrorCard(
  shortcuts: List<ShortcutItem>,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  borderColor: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  isLiquidGlass: Boolean,
  appsRepository: InstalledAppsRepository,
  onEditShortcut: (ShortcutItem) -> Unit,
  onMoveShortcut: (List<ShortcutItem>, Int, Int) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val spacingPx = with(density) { 10.dp.toPx() }
  val gridState = rememberLazyGridState()
  val appBadgeCounts by com.example.ui.components.AppNotificationBadgeStore.badgeCounts.collectAsState()

  var localShortcuts by remember { mutableStateOf(shortcuts) }
  var draggingId by remember { mutableStateOf<Long?>(null) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var initialDragIndex by remember { mutableIntStateOf(-1) }
  var currentDragIndex by remember { mutableIntStateOf(-1) }

  LaunchedEffect(shortcuts, draggingId) {
    if (draggingId == null) {
      localShortcuts = shortcuts
    }
  }

  val latestSourceShortcuts by rememberUpdatedState(shortcuts)
  val latestOnMove by rememberUpdatedState(onMoveShortcut)

  val isBoard = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_BOARD
  val isTiles = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_TILES
  val isAccent = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_ACCENT
  val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)

  val gridModifier =
    if (isBoard) {
      Modifier.widthIn(max = 360.dp)
        .fillMaxWidth()
        .clip(containerShape)
        .background(surfaceBrush)
        .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
        .border(1.dp, borderColor, containerShape)
    } else {
      Modifier.widthIn(max = 360.dp).fillMaxWidth()
    }

  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    state = gridState,
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    contentPadding = PaddingValues(horizontal = if (isBoard) 10.dp else 4.dp, vertical = 10.dp),
    modifier = gridModifier,
  ) {
    gridItemsIndexed(localShortcuts, key = { _, it -> it.id }) { _, item ->
      val isDragging = draggingId == item.id
      val dragScale by
        animateFloatAsState(
          targetValue = if (isDragging) 1.07f else 1f,
          animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
          label = "center_grid_drag_scale",
        )

      val dragModifier =
        Modifier.pointerInput(item.id) {
          detectDragGesturesAfterLongPress(
            onDragStart = {
              val startIdx = localShortcuts.indexOfFirst { it.id == item.id }
              if (startIdx >= 0) {
                draggingId = item.id
                initialDragIndex = startIdx
                currentDragIndex = startIdx
                dragOffsetX = 0f
                dragOffsetY = 0f
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              }
            },
            onDrag = { change, dragAmount ->
              if (draggingId != item.id) return@detectDragGesturesAfterLongPress
              change.consume()
              dragOffsetX += dragAmount.x
              dragOffsetY += dragAmount.y

              val visible = gridState.layoutInfo.visibleItemsInfo
              val curInfo =
                visible.firstOrNull { it.key == item.id } ?: return@detectDragGesturesAfterLongPress
              val dragCenterX = curInfo.offset.x + curInfo.size.width / 2f + dragOffsetX
              val dragCenterY = curInfo.offset.y + curInfo.size.height / 2f + dragOffsetY
              val pad = spacingPx * 0.5f

              val targetInfo =
                visible.firstOrNull { info ->
                  info.key != item.id &&
                    dragCenterX >= info.offset.x - pad &&
                    dragCenterX <= info.offset.x + info.size.width + pad &&
                    dragCenterY >= info.offset.y - pad &&
                    dragCenterY <= info.offset.y + info.size.height + pad
                }
              if (targetInfo != null) {
                val targetIdx = localShortcuts.indexOfFirst { it.id == targetInfo.key }
                val curIdx = currentDragIndex
                if (targetIdx >= 0 && curIdx >= 0 && targetIdx != curIdx) {
                  val mutable = localShortcuts.toMutableList()
                  val moved = mutable.removeAt(curIdx)
                  mutable.add(targetIdx, moved)
                  localShortcuts = mutable
                  dragOffsetX -= (targetInfo.offset.x - curInfo.offset.x)
                  dragOffsetY -= (targetInfo.offset.y - curInfo.offset.y)
                  currentDragIndex = targetIdx
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              }
            },
            onDragEnd = {
              val from = initialDragIndex
              val to = currentDragIndex
              if (from >= 0 && to >= 0 && from != to) {
                latestOnMove(latestSourceShortcuts, from, to)
              }
              draggingId = null
              dragOffsetX = 0f
              dragOffsetY = 0f
              initialDragIndex = -1
              currentDragIndex = -1
            },
            onDragCancel = {
              localShortcuts = latestSourceShortcuts
              draggingId = null
              dragOffsetX = 0f
              dragOffsetY = 0f
              initialDragIndex = -1
              currentDragIndex = -1
            },
          )
        }

      Box(
        modifier =
          (if (isDragging) Modifier else Modifier.animateItem())
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
              translationX = if (isDragging) dragOffsetX else 0f
              translationY = if (isDragging) dragOffsetY else 0f
              scaleX = dragScale
              scaleY = dragScale
            }
            .then(dragModifier)
      ) {
        Surface(
          onClick = {
            if (draggingId == null) onEditShortcut(item)
          },
          shape = containerShape,
          color = Color.Transparent,
          modifier =
            Modifier.fillMaxWidth()
              .let { base ->
                if (isBoard) {
                  base
                    .clip(containerShape)
                    .background(
                      if (isDragging) accentPrimary.copy(alpha = 0.16f)
                      else contentColor.copy(alpha = 0.08f)
                    )
                    .border(
                      width = if (isDragging) 1.5.dp else 0.75.dp,
                      color = if (isDragging) accentPrimary else contentColor.copy(alpha = 0.14f),
                      shape = containerShape,
                    )
                } else {
                  base
                    .shadow(
                      elevation = if (isDragging) 16.dp else 8.dp,
                      shape = containerShape,
                      ambientColor = Color.Black.copy(alpha = 0.22f),
                      spotColor = Color.Black.copy(alpha = 0.30f),
                    )
                    .clip(containerShape)
                    .background(surfaceBrush)
                    .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
                    .border(
                      width = if (isDragging) 2.dp else 1.dp,
                      color = if (isDragging) accentPrimary else borderColor,
                      shape = containerShape,
                    )
                }
              },
        ) {
          val badgeCount =
            if (config.showAppNotificationBadges && item.type == com.example.model.ShortcutType.APP) {
              appBadgeCounts[item.targetPackage] ?: 0
            } else {
              0
            }
          when {
            isTiles -> {
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = if (config.showLabels) 88.dp else 74.dp)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                ShortcutIconView(
                  item = item,
                  iconShape = config.iconShape,
                  appsRepository = appsRepository,
                  size = if (config.showLabels) 38.dp else 42.dp,
                  showNotificationBadge = config.showAppNotificationBadges,
                  badgeCount = badgeCount,
                )
                if (config.showLabels) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = item.label,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }

            isAccent -> {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(12.dp))
                      .background(accentPrimary.copy(alpha = 0.15f))
                      .border(0.75.dp, accentPrimary.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                      .padding(4.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  ShortcutIconView(
                    item = item,
                    iconShape = config.iconShape,
                    appsRepository = appsRepository,
                    size = 28.dp,
                    showNotificationBadge = config.showAppNotificationBadges,
                    badgeCount = badgeCount,
                  )
                }
                if (config.showLabels) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = item.label,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f))
                }
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = null,
                  tint = accentPrimary.copy(alpha = 0.85f),
                  modifier = Modifier.size(12.dp),
                )
              }
            }

            else -> {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                ShortcutIconView(
                  item = item,
                  iconShape = config.iconShape,
                  appsRepository = appsRepository,
                  size = 34.dp,
                  showNotificationBadge = config.showAppNotificationBadges,
                  badgeCount = badgeCount,
                )
                if (config.showLabels) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = item.label,
                    fontSize = 12.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = null,
                  tint = accentPrimary.copy(alpha = 0.85f),
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PageNameDialog(
  title: String,
  initialName: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(initialName) { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Page Name") },
        placeholder = { Text("e.g. Media, Work, Games") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
