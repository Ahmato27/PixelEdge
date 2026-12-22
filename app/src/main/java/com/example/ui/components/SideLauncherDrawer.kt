package com.example.ui.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.apps.InstalledAppsRepository
import com.example.data.search.SearchResultCategory
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.GridPageWithShortcuts
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutItem
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SideLauncherOverlay(
  visible: Boolean,
  config: EdgeLauncherConfig,
  pages: List<GridPageWithShortcuts>,
  appsRepository: InstalledAppsRepository,
  onLaunchShortcut: (ShortcutItem) -> Unit,
  onDismiss: () -> Unit,
  onOpenSidebarSettings: () -> Unit = {},
  openSlidersSignal: Int = 0,
  modifier: Modifier = Modifier,
) {
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
  val activeVerticalPos = config.effectiveVerticalPosition(isLandscape)
  val isLeft = activeEdgeSide == EdgeSide.LEFT
  val density = LocalDensity.current
  val focusManager = LocalFocusManager.current
  val haptic = LocalHapticFeedback.current

  var selectedPageIndex by remember { mutableIntStateOf(0) }
  var swipeDismissOffsetPx by remember { mutableFloatStateOf(0f) }
  var quickSlidersExpanded by remember { mutableStateOf(false) }
  var weekEventsExpanded by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var searchFocused by remember { mutableStateOf(false) }
  var selectedSearchCategory by remember { mutableStateOf(SearchResultCategory.ALL) }
  var cachedInstalledApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
  val isSearchExpanded = config.showOverlaySearchBar && (searchFocused || searchQuery.isNotEmpty())

  LaunchedEffect(openSlidersSignal) {
    if (openSlidersSignal > 0 && config.shouldShowQuickControls) {
      weekEventsExpanded = false
      searchFocused = false
      searchQuery = ""
      quickSlidersExpanded = true
    }
  }
  LaunchedEffect(pages.size) {
    if (selectedPageIndex >= pages.size) {
      selectedPageIndex = (pages.size - 1).coerceAtLeast(0)
    }
  }
  LaunchedEffect(visible) {
    if (!visible) {
      quickSlidersExpanded = false
      weekEventsExpanded = false
      searchQuery = ""
      searchFocused = false
      selectedSearchCategory = SearchResultCategory.ALL
    }
  }
  LaunchedEffect(visible, config.showOverlaySearchBar, config.searchIncludeApps) {
    if (
      visible &&
        config.showOverlaySearchBar &&
        config.searchIncludeApps &&
        cachedInstalledApps.isEmpty()
    ) {
      cachedInstalledApps = appsRepository.getInstalledLaunchableApps()
    }
  }
  LaunchedEffect(config.showOverlaySearchBar) {
    if (!config.showOverlaySearchBar) {
      searchQuery = ""
      searchFocused = false
    }
  }
  LaunchedEffect(config.showQuickSliders) {
    if (!config.shouldShowQuickControls) {
      quickSlidersExpanded = false
    }
  }
  LaunchedEffect(config.statusShowNextEvent, config.statusExpandableWeekEvents, config.showOverlayStatusHeader) {
    if (!config.showOverlayStatusHeader || !config.statusShowNextEvent || !config.statusExpandableWeekEvents) {
      weekEventsExpanded = false
    }
  }
  LaunchedEffect(isSearchExpanded) {
    if (isSearchExpanded) {
      quickSlidersExpanded = false
      weekEventsExpanded = false
    }
  }
  LaunchedEffect(weekEventsExpanded) {
    if (weekEventsExpanded) {
      if (isSearchExpanded) {
        searchQuery = ""
        searchFocused = false
        focusManager.clearFocus(force = true)
      }
      if (quickSlidersExpanded) {
        quickSlidersExpanded = false
      }
    }
  }

  if (LocalOnBackPressedDispatcherOwner.current != null) {
    BackHandler(enabled = visible && isSearchExpanded) {
      searchQuery = ""
      searchFocused = false
      focusManager.clearFocus(force = true)
    }
  }

  val activePage = pages.getOrNull(selectedPageIndex)
  val shortcuts = activePage?.shortcuts.orEmpty()

  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  val onAccentContainer = resolveSidebarOnAccent(config)
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val surfaceBrush = sidebarSurfaceBrush(config, accentPrimary, accentTertiary, accentContainer)
  val borderColor = sidebarBorderColor(config, accentPrimary)
  val contentColor = sidebarContentColor(config, onAccentContainer)
  val isCharging by rememberDeviceChargingState(visible)

  // Persistent full-screen background dimming (including behind status bar and navigation bar)
  val targetDim = if (visible) config.backdropDimIntensity.coerceIn(0f, 0.85f) else 0f
  val scrimAlpha by
    animateFloatAsState(
      targetValue = targetDim,
      animationSpec =
        tween(
          durationMillis = if (visible) 230 else 250,
          easing = FastOutSlowInEasing,
        ),
      label = "overlay_backdrop_dim",
    )

  // Drag-back-to-edge & bottom-gesture-bar swipe-up dismissal state
  var isDismissDragging by remember { mutableStateOf(false) }
  val animatedDismissOffset by
    animateFloatAsState(
      targetValue = swipeDismissOffsetPx,
      animationSpec =
        if (isDismissDragging) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
      label = "sidebar_dismiss_slide",
    )
  var swipeUpDismissPx by remember { mutableFloatStateOf(0f) }
  var isBottomSwipeDragging by remember { mutableStateOf(false) }
  val animatedSwipeUpOffset by
    animateFloatAsState(
      targetValue = swipeUpDismissPx,
      animationSpec =
        if (isBottomSwipeDragging) spring(stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
      label = "sidebar_bottom_swipe_up",
    )
  val dismissThresholdPx = with(density) { 48.dp.toPx() }
  val flickVelocityThresholdPx = with(density) { 420.dp.toPx() }
  val reverseDistancePx = with(density) { 96.dp.toPx() }
  val rawReverseProgress =
    (maxOf(abs(animatedDismissOffset), animatedSwipeUpOffset) / reverseDistancePx).coerceIn(0f, 1f)

  // Unified pill-origin reveal (0f = collapsed at pill, 1f = fully open) + dedicated smooth fade
  val revealAnim = remember { Animatable(0f) }
  val containerFadeAnim = remember { Animatable(0f) }
  val currentReveal =
    if (visible) {
      (revealAnim.value * (1f - rawReverseProgress * 0.34f)).coerceIn(0f, 1f)
    } else {
      revealAnim.value.coerceIn(0f, 1f)
    }
  val currentFade =
    if (visible) {
      (containerFadeAnim.value * (1f - rawReverseProgress * 0.45f)).coerceIn(0f, 1f)
    } else {
      containerFadeAnim.value.coerceIn(0f, 1f)
    }
  var lastLiveReveal by remember { mutableFloatStateOf(0f) }
  var lastLiveFade by remember { mutableFloatStateOf(0f) }

  SideEffect {
    if (visible) {
      lastLiveReveal = currentReveal
      lastLiveFade = currentFade
    }
  }

  LaunchedEffect(visible) {
    if (visible) {
      swipeDismissOffsetPx = 0f
      swipeUpDismissPx = 0f
      isBottomSwipeDragging = false
      val openSpec: AnimationSpec<Float> =
        when (config.sidebarOpenAnimation) {
          SidebarOpenAnimation.WATER_DROP ->
            tween(durationMillis = 270, easing = FastOutSlowInEasing)
          SidebarOpenAnimation.BUBBLE_POP ->
            spring(dampingRatio = 0.82f, stiffness = 410f)
          SidebarOpenAnimation.ELASTIC_GLIDE ->
            spring(dampingRatio = 0.88f, stiffness = 395f)
          SidebarOpenAnimation.FAN_BLOOM ->
            tween(durationMillis = 265, easing = FastOutSlowInEasing)
          SidebarOpenAnimation.SOFT_FADE ->
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
          SidebarOpenAnimation.GENTLE_RISE ->
            tween(durationMillis = 265, easing = FastOutSlowInEasing)
        }
      launch {
        containerFadeAnim.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 225, easing = FastOutSlowInEasing),
        )
      }
      revealAnim.animateTo(1f, openSpec)
    } else {
      val startReveal = lastLiveReveal.coerceIn(0f, 1f)
      val startFade = lastLiveFade.coerceIn(0f, 1f)
      revealAnim.snapTo(startReveal)
      containerFadeAnim.snapTo(startFade)
      val revealDurationMs = (startReveal * 270f).roundToInt().coerceIn(90, 270)
      val fadeDurationMs = (startFade * 245f).roundToInt().coerceIn(90, 245)
      launch {
        containerFadeAnim.animateTo(
          targetValue = 0f,
          animationSpec = tween(durationMillis = fadeDurationMs, easing = FastOutSlowInEasing),
        )
      }
      revealAnim.animateTo(0f, tween(revealDurationMs, easing = FastOutSlowInEasing))
    }
  }

  val dismissProgress = if (visible) rawReverseProgress else (1f - currentReveal).coerceIn(0f, 1f)

  val dragBackToEdgeModifier =
    Modifier.pointerInput(activeEdgeSide, config.hapticFeedback, visible) {
      if (!visible) return@pointerInput
      val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
      detectHorizontalDragGestures(
        onDragStart = {
          velocityTracker.resetTracking()
          isDismissDragging = true
        },
        onHorizontalDrag = { change, dragAmount ->
          change.consume()
          val next = swipeDismissOffsetPx + dragAmount
          swipeDismissOffsetPx = if (isLeft) next.coerceAtMost(0f) else next.coerceAtLeast(0f)
          velocityTracker.addPosition(change.uptimeMillis, Offset(swipeDismissOffsetPx, 0f))
        },
        onDragEnd = {
          isDismissDragging = false
          val vx = velocityTracker.calculateVelocity().x
          val velocityOut = if (isLeft) -vx else vx
          val movedOut = if (isLeft) -swipeDismissOffsetPx else swipeDismissOffsetPx
          val minFlickDist = with(density) { 14.dp.toPx() }
          if (movedOut >= dismissThresholdPx || (velocityOut >= flickVelocityThresholdPx && movedOut >= minFlickDist)) {
            if (config.hapticFeedback) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            quickSlidersExpanded = false
            onDismiss()
          } else {
            swipeDismissOffsetPx = 0f
          }
        },
        onDragCancel = {
          isDismissDragging = false
          swipeDismissOffsetPx = 0f
        },
      )
    }

  val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
  val bottomSwipeZonePx =
    navBarBottomPx + with(density) { (if (isSearchExpanded) 40.dp else 96.dp).toPx() }
  val bottomSwipeUpModifier =
    Modifier.pointerInput(visible, bottomSwipeZonePx, config.hapticFeedback) {
      if (!visible) return@pointerInput
      val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
      val touchSlopPx = viewConfiguration.touchSlop
      val minFlickDistPx = with(density) { 14.dp.toPx() }
      val upwardFlickVelocityPx = with(density) { 360.dp.toPx() }

      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val containerH = size.height.toFloat()
        if (containerH <= 0f || down.position.y < (containerH - bottomSwipeZonePx)) {
          return@awaitEachGesture
        }
        val pointerId = down.id
        val startX = down.position.x
        val startY = down.position.y
        var capturing = false
        var dismissed = false
        velocityTracker.resetTracking()
        velocityTracker.addPosition(down.uptimeMillis, Offset.Zero)

        try {
          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) {
              if (capturing) {
                val vyUp = -velocityTracker.calculateVelocity().y
                val movedUp = swipeUpDismissPx
                if (
                  movedUp >= dismissThresholdPx ||
                    (vyUp >= upwardFlickVelocityPx && movedUp >= minFlickDistPx)
                ) {
                  dismissed = true
                  if (config.hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                  quickSlidersExpanded = false
                  weekEventsExpanded = false
                  onDismiss()
                } else {
                  swipeUpDismissPx = 0f
                }
              }
              break
            }

            val dx = change.position.x - startX
            val upDist = startY - change.position.y
            if (!capturing) {
              if (upDist > touchSlopPx && upDist > abs(dx) * 1.15f) {
                capturing = true
                isBottomSwipeDragging = true
                change.consume()
                swipeUpDismissPx = upDist.coerceAtLeast(0f)
                velocityTracker.addPosition(change.uptimeMillis, Offset(0f, -swipeUpDismissPx))
              } else if (abs(dx) > touchSlopPx && abs(dx) > abs(upDist) * 1.35f) {
                break
              }
            } else {
              change.consume()
              swipeUpDismissPx = upDist.coerceAtLeast(0f)
              velocityTracker.addPosition(change.uptimeMillis, Offset(0f, -swipeUpDismissPx))
            }
          }
        } finally {
          isBottomSwipeDragging = false
          if (!dismissed) {
            swipeUpDismissPx = 0f
          }
        }
      }
    }

  val effectiveScrimAlpha = scrimAlpha * (1f - dismissProgress * 0.85f)
  var sidebarTooTightForControls by remember { mutableStateOf(false) }
  val hideSidebarForOverlayPanel = weekEventsExpanded || isSearchExpanded || sidebarTooTightForControls

  val sidebarCalendarAlpha by
    animateFloatAsState(
      targetValue = if (hideSidebarForOverlayPanel) 0f else 1f,
      animationSpec =
        tween(
          durationMillis = if (hideSidebarForOverlayPanel) 130 else 210,
          delayMillis = if (hideSidebarForOverlayPanel) 0 else 70,
          easing = FastOutSlowInEasing,
        ),
      label = "sidebar_calendar_alpha",
    )
  val sidebarCalendarScale by
    animateFloatAsState(
      targetValue = if (hideSidebarForOverlayPanel) 0.965f else 1f,
      animationSpec =
        tween(
          durationMillis = if (hideSidebarForOverlayPanel) 140 else 210,
          delayMillis = if (hideSidebarForOverlayPanel) 0 else 70,
          easing = FastOutSlowInEasing,
        ),
      label = "sidebar_calendar_scale",
    )

  var rootHeightPx by remember { mutableIntStateOf(0) }
  var baselineRootHeightPx by remember(isLandscape) { mutableIntStateOf(0) }
  val imeBottomPx = WindowInsets.ime.getBottom(density)
  val navBottomPx = WindowInsets.navigationBars.getBottom(density)
  SideEffect {
    if (imeBottomPx == 0 && rootHeightPx > 0) {
      baselineRootHeightPx = rootHeightPx
    }
  }
  val windowShrinkPx =
    if (imeBottomPx > 0 && baselineRootHeightPx > 0) {
      (baselineRootHeightPx - rootHeightPx).coerceAtLeast(0)
    } else {
      0
    }
  val extraImeBottomPx = (imeBottomPx - navBottomPx - windowShrinkPx).coerceAtLeast(0)
  val extraImeBottomDp = with(density) { extraImeBottomPx.toDp() }

  if (visible || revealAnim.value > 0.002f || containerFadeAnim.value > 0.002f || scrimAlpha > 0.002f) {
    val pillPivotX = if (isLeft) 0f else 1f
    val pillPivotY = activeVerticalPos
    val minPillScale =
      when (config.sidebarOpenAnimation) {
        SidebarOpenAnimation.WATER_DROP,
        SidebarOpenAnimation.BUBBLE_POP -> 0.14f
        SidebarOpenAnimation.ELASTIC_GLIDE,
        SidebarOpenAnimation.FAN_BLOOM -> 0.16f
        SidebarOpenAnimation.GENTLE_RISE -> 0.20f
        SidebarOpenAnimation.SOFT_FADE -> 0.28f
      }
    val containerScale = minPillScale + (1f - minPillScale) * currentReveal
    val containerAlpha = currentFade

    Box(
      modifier =
        modifier
          .fillMaxSize()
          .onSizeChanged { rootHeightPx = it.height }
          .testTag("overlay_root_container")
          .then(bottomSwipeUpModifier)
    ) {
      // Full-screen dim scrim covering status bar, navigation bar, and cutout
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = effectiveScrimAlpha))
            .then(dragBackToEdgeModifier)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {
                when {
                  isSearchExpanded -> {
                    searchQuery = ""
                    searchFocused = false
                    focusManager.clearFocus(force = true)
                  }
                  weekEventsExpanded -> weekEventsExpanded = false
                  quickSlidersExpanded -> quickSlidersExpanded = false
                  else -> onDismiss()
                }
              },
            )
      )

      // Subtle droplet meniscus ripple strictly for Water Drop mode
      if (config.sidebarOpenAnimation == SidebarOpenAnimation.WATER_DROP) {
        WaterDropBloomEffect(
          visible = visible,
          isLeft = isLeft,
          verticalFraction = activeVerticalPos,
          accentPrimary = accentPrimary,
          accentTertiary = accentTertiary,
          isLiquidGlass = isLiquidGlass,
          dismissProgress = dismissProgress,
        )
      }

      Box(
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(pillPivotX, pillPivotY)
            scaleX = containerScale
            scaleY = containerScale
            alpha = containerAlpha
          }
      ) {
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
      ) {
        val availableHeight = maxHeight
        val showBottomHorizontalSliders = config.shouldShowQuickControls
        var quickDockHeightPx by remember { mutableIntStateOf(0) }
        var bottomDockContentHeightPx by remember { mutableIntStateOf(0) }
        val quickDockActualDp =
          if (config.showQuickTogglesRow && config.quickToggleActionIds.isNotEmpty()) {
            with(density) { quickDockHeightPx.toDp() }.let { if (it > 0.dp) it else 78.dp }
          } else {
            0.dp
          }
        val collapsedSlidersDp =
          if (showBottomHorizontalSliders) 50.dp + (if (quickDockActualDp > 0.dp) 10.dp else 0.dp)
          else 0.dp
        val searchDockReserve = if (config.showOverlaySearchBar) 60.dp else 0.dp
        val fallbackCollapsedBottomReserve =
          collapsedSlidersDp + quickDockActualDp + searchDockReserve + 14.dp
        val measuredDockForEventsDp =
          if (bottomDockContentHeightPx > 0 && !quickSlidersExpanded && !isSearchExpanded) {
            with(density) { bottomDockContentHeightPx.toDp() }
          } else {
            fallbackCollapsedBottomReserve
          }
        val maxCalendarHeaderAreaHeight =
          (maxHeight - measuredDockForEventsDp - 24.dp).coerceAtLeast(180.dp)

        val topReserve =
          when {
            config.showOverlayStatusHeader && config.statusShowNextEvent -> 78.dp
            config.showOverlayStatusHeader -> 58.dp
            else -> 14.dp
          }
        val targetBottomReserve =
          when {
            showBottomHorizontalSliders && quickSlidersExpanded && config.showQuickTogglesRow -> 288.dp
            showBottomHorizontalSliders && quickSlidersExpanded -> 212.dp
            showBottomHorizontalSliders && config.showQuickTogglesRow -> 166.dp
            showBottomHorizontalSliders -> 86.dp
            config.showQuickTogglesRow -> 112.dp
            else -> 28.dp
          } + searchDockReserve
        val fallbackBottomReserve by
          animateDpAsState(
            targetValue = targetBottomReserve,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "sidebar_bottom_reserve",
          )
        val measuredDockContentDp = with(density) { bottomDockContentHeightPx.toDp() }
        val gridBottomPadding =
          if (bottomDockContentHeightPx > 0) {
            (measuredDockContentDp + 26.dp).coerceAtLeast(20.dp)
          } else {
            (fallbackBottomReserve - 4.dp).coerceAtLeast(20.dp)
          }
        val rawAvailableSidebarHeight = maxHeight - topReserve - gridBottomPadding - 4.dp
        val isTooTight = rawAvailableSidebarHeight < 128.dp
        SideEffect {
          if (sidebarTooTightForControls != isTooTight) {
            sidebarTooTightForControls = isTooTight
          }
        }
        val maxSidebarHeight = rawAvailableSidebarHeight.coerceIn(0.dp, 560.dp)

        val enterAnim =
          overlayRegionEnterTransition(
            region = OverlayUiRegion.SIDEBAR,
            animation = config.sidebarOpenAnimation,
            isLeft = isLeft,
            verticalFraction = activeVerticalPos,
            isCentered = false,
          )

        val exitAnim =
          overlayRegionExitTransition(
            region = OverlayUiRegion.SIDEBAR,
            animation = config.sidebarOpenAnimation,
            isLeft = isLeft,
            verticalFraction = activeVerticalPos,
          )

        AnimatedVisibility(
          visible = visible,
          enter = enterAnim,
          exit = exitAnim,
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .padding(
                start = OVERLAY_HORIZONTAL_PADDING,
                end = OVERLAY_HORIZONTAL_PADDING,
                top = topReserve,
                bottom = gridBottomPadding,
              ),
        ) {
          val sidebarSlideModifier =
            Modifier.graphicsLayer {
                translationX = animatedDismissOffset * 0.22f
                translationY = -animatedSwipeUpOffset * 0.16f
                scaleX = sidebarCalendarScale
                scaleY = sidebarCalendarScale
                alpha = sidebarCalendarAlpha
              }
              .pointerInput(weekEventsExpanded) {
                if (!weekEventsExpanded) return@pointerInput
                awaitPointerEventScope {
                  while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                    if (event.type == PointerEventType.Release) {
                      weekEventsExpanded = false
                    }
                  }
                }
              }
              .then(dragBackToEdgeModifier)

          Box(modifier = sidebarSlideModifier) {
            if (sidebarCalendarAlpha > 0.01f) {
              CenteredGridSidebar(
                config = config,
                maxSidebarHeight = maxSidebarHeight,
                shortcuts = shortcuts,
                pagesCount = pages.size,
                selectedPageIndex = selectedPageIndex,
                onSelectPage = { selectedPageIndex = it },
                surfaceBrush = surfaceBrush,
                borderColor = borderColor,
                contentColor = contentColor,
                accentPrimary = accentPrimary,
                isLiquidGlass = isLiquidGlass,
                dismissProgress = 0f,
                appsRepository = appsRepository,
                onLaunchShortcut = onLaunchShortcut,
              )
            }
          }
        }

        // Top time, optional next calendar event, & live device status bar
        OverlayStatusHeader(
          visible = visible,
          config = config,
          accentPrimary = accentPrimary,
          contentColor = contentColor,
          surfaceBrush = surfaceBrush,
          borderColor = borderColor,
          dismissProgress = 0f,
          weekEventsExpanded = weekEventsExpanded,
          onWeekEventsExpandedChange = { weekEventsExpanded = it },
          maxExpandedAreaHeight = maxCalendarHeaderAreaHeight,
          isLeft = isLeft,
          verticalFraction = activeVerticalPos,
          hiddenForSearch = isSearchExpanded,
          onOpenClock = { if (config.autoCloseOnLaunch) onDismiss() },
          onOpenCalendar = { if (config.autoCloseOnLaunch) onDismiss() },
          modifier =
            Modifier.align(Alignment.TopCenter)
              .padding(horizontal = OVERLAY_HORIZONTAL_PADDING, vertical = 10.dp)
              .zIndex(if (weekEventsExpanded) 18f else 14f),
        )

        // Bottom dock: collapsible sliders + quick settings toggles + bottom universal search bar
        Column(
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .padding(
                start = OVERLAY_HORIZONTAL_PADDING,
                end = OVERLAY_HORIZONTAL_PADDING,
                top = 14.dp,
                bottom = 14.dp + extraImeBottomDp,
              )
              .onSizeChanged {
                if (!isSearchExpanded) {
                  bottomDockContentHeightPx = it.height
                }
              }
              .graphicsLayer { translationY = -animatedSwipeUpOffset * 0.36f }
              .zIndex(15f),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          AnimatedVisibility(
            visible = !isSearchExpanded,
            enter =
              expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
              ) + fadeIn(tween(durationMillis = 190, delayMillis = 65, easing = FastOutSlowInEasing)),
            exit =
              fadeOut(tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
                shrinkVertically(
                  shrinkTowards = Alignment.Bottom,
                  animationSpec = tween(durationMillis = 180, delayMillis = 20, easing = FastOutSlowInEasing),
                ),
          ) {
            Column(
              modifier = Modifier.padding(bottom = if (config.showOverlaySearchBar) 10.dp else 0.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (showBottomHorizontalSliders) {
                CollapsibleHorizontalSlidersCard(
                  overlayVisible = visible,
                  expanded = quickSlidersExpanded,
                  config = config,
                  accentPrimary = accentPrimary,
                  accentTertiary = accentTertiary,
                  accentContainer = accentContainer,
                  contentColor = contentColor,
                  surfaceBrush = surfaceBrush,
                  borderColor = borderColor,
                  dismissProgress = 0f,
                  isLeft = isLeft,
                  verticalFraction = activeVerticalPos,
                  onToggleExpanded = {
                    val next = !quickSlidersExpanded
                    quickSlidersExpanded = next
                    if (next) weekEventsExpanded = false
                  },
                  onPermissionOpened = onDismiss,
                )
              }

              QuickSettingsTogglesDock(
                overlayVisible = visible,
                config = config,
                appsRepository = appsRepository,
                accentPrimary = accentPrimary,
                accentTertiary = accentTertiary,
                contentColor = contentColor,
                surfaceBrush = surfaceBrush,
                borderColor = borderColor,
                dismissProgress = 0f,
                isLeft = isLeft,
                verticalFraction = activeVerticalPos,
                onToggleExecuted = { _, isInstant ->
                  if (!isInstant && config.autoCloseOnLaunch) {
                    onDismiss()
                  }
                },
                modifier = Modifier.onSizeChanged { quickDockHeightPx = it.height },
              )
            }
          }

          OverlaySearchDockSection(
            overlayVisible = visible,
            config = config,
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            searchFocused = searchFocused,
            onSearchFocusedChange = { searchFocused = it },
            selectedCategory = selectedSearchCategory,
            onSelectCategory = { selectedSearchCategory = it },
            installedApps = cachedInstalledApps,
            pages = pages,
            appsRepository = appsRepository,
            accentPrimary = accentPrimary,
            accentTertiary = accentTertiary,
            contentColor = contentColor,
            surfaceBrush = surfaceBrush,
            borderColor = borderColor,
            dismissProgress = 0f,
            isLeft = isLeft,
            verticalFraction = activeVerticalPos,
            maxResultsHeight =
              (availableHeight - extraImeBottomDp - 104.dp).coerceIn(140.dp, 460.dp),
            onDismissOverlay = onDismiss,
            onOpenSidebarSettings = onOpenSidebarSettings,
          )
        }
      }
      }

      // Subtle bottom-center ambient charging flow anchored at the device port
      BottomCenterChargingEffect(
        visible = visible,
        isCharging = isCharging,
        accentPrimary = accentPrimary,
        dismissProgress = dismissProgress,
        modifier = Modifier.align(Alignment.BottomCenter).width(196.dp).height(46.dp).zIndex(12f),
      )
    }
  }
}

@Composable
private fun CenteredGridItem(
  item: ShortcutItem,
  index: Int,
  totalCount: Int,
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  borderColor: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  isLiquidGlass: Boolean,
  dismissProgress: Float,
  appsRepository: InstalledAppsRepository,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dir = 1f
  val scaleAnim = remember { Animatable(1f) }
  val txAnim = remember { Animatable(0f) }
  val tyAnim = remember { Animatable(0f) }
  val rotAnim = remember { Animatable(0f) }
  val alphaAnim = remember { Animatable(0f) }

  LaunchedEffect(item.id, config.sidebarOpenAnimation) {
    val mid = (totalCount - 1) / 2f
    when (config.sidebarOpenAnimation) {
      SidebarOpenAnimation.WATER_DROP -> {
        scaleAnim.snapTo(0.70f)
        txAnim.snapTo(-10f * dir)
        tyAnim.snapTo(0f)
        rotAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay((abs(index - mid) * 14L).toLong())
        launch { alphaAnim.animateTo(1f, tween(135, easing = FastOutSlowInEasing)) }
        launch { txAnim.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 440f)) }
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 440f))
      }
      SidebarOpenAnimation.BUBBLE_POP -> {
        scaleAnim.snapTo(0.74f)
        txAnim.snapTo(0f)
        tyAnim.snapTo(0f)
        rotAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay(index.coerceAtMost(8) * 14L)
        launch { alphaAnim.animateTo(1f, tween(125, easing = FastOutSlowInEasing)) }
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 460f))
      }
      SidebarOpenAnimation.ELASTIC_GLIDE -> {
        scaleAnim.snapTo(1f)
        txAnim.snapTo(-20f * dir)
        tyAnim.snapTo(0f)
        rotAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay(index.coerceAtMost(8) * 9L)
        launch { alphaAnim.animateTo(1f, tween(115, easing = FastOutSlowInEasing)) }
        txAnim.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 470f))
      }
      SidebarOpenAnimation.FAN_BLOOM -> {
        scaleAnim.snapTo(0.92f)
        txAnim.snapTo(-14f * dir)
        tyAnim.snapTo(0f)
        rotAnim.snapTo((index - mid) * -2.4f * dir)
        alphaAnim.snapTo(0f)
        delay(index.coerceAtMost(8) * 12L)
        launch { alphaAnim.animateTo(1f, tween(135, easing = FastOutSlowInEasing)) }
        launch { rotAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f)) }
        launch { txAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f)) }
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 420f))
      }
      SidebarOpenAnimation.SOFT_FADE -> {
        scaleAnim.snapTo(0.98f)
        txAnim.snapTo(-8f * dir)
        tyAnim.snapTo(0f)
        rotAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay(index.coerceAtMost(8) * 8L)
        launch { txAnim.animateTo(0f, tween(190, easing = FastOutSlowInEasing)) }
        launch { scaleAnim.animateTo(1f, tween(190, easing = FastOutSlowInEasing)) }
        alphaAnim.animateTo(1f, tween(190, easing = FastOutSlowInEasing))
      }
      SidebarOpenAnimation.GENTLE_RISE -> {
        scaleAnim.snapTo(0.97f)
        txAnim.snapTo(0f)
        tyAnim.snapTo(12f)
        rotAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay(index.coerceAtMost(8) * 11L)
        launch { alphaAnim.animateTo(1f, tween(155, easing = FastOutSlowInEasing)) }
        launch { tyAnim.animateTo(0f, spring(dampingRatio = 0.88f, stiffness = 440f)) }
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 440f))
      }
    }
  }

  val appBadgeCounts by AppNotificationBadgeStore.badgeCounts.collectAsState()
  val badgeCount =
    if (config.showAppNotificationBadges && item.type == com.example.model.ShortcutType.APP) {
      appBadgeCounts[item.targetPackage] ?: 0
    } else {
      0
    }
  val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
  val isBoard = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_BOARD
  val isTiles = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_TILES
  val isAccent = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_ACCENT

  Surface(
    onClick = onClick,
    shape = containerShape,
    color = Color.Transparent,
    modifier =
      modifier
        .graphicsLayer {
          val mid = (totalCount - 1) / 2f
          val revP =
            itemReverseFraction(
              dismissProgress = dismissProgress,
              index = index,
              totalCount = totalCount,
              animation = config.sidebarOpenAnimation,
            )
          val rev =
            computeReverseTransform(
              animation = config.sidebarOpenAnimation,
              p = revP,
              dir = dir,
              rel = index - mid,
              isCascadePill = true,
            )
          scaleX = scaleAnim.value * rev.scaleX
          scaleY = scaleAnim.value * rev.scaleY
          translationX = txAnim.value + rev.translationX
          translationY = tyAnim.value + rev.translationY
          rotationZ = rotAnim.value + rev.rotationZ
          alpha = alphaAnim.value * rev.alphaFactor
        }
        .clip(containerShape)
        .let { base ->
          if (isBoard) {
            base
              .background(contentColor.copy(alpha = 0.08f))
              .border(
                width = 0.75.dp,
                color = contentColor.copy(alpha = 0.14f),
                shape = containerShape,
              )
          } else {
            base
              .background(surfaceBrush)
              .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
              .border(
                width = 1.dp,
                color = borderColor,
                shape = containerShape,
              )
          }
        },
  ) {
    when {
      isTiles -> {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = if (config.showLabels) 94.dp else 78.dp)
              .padding(horizontal = 12.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          ShortcutIconView(
            item = item,
            iconShape = config.iconShape,
            appsRepository = appsRepository,
            size = if (config.showLabels) 42.dp else 46.dp,
            showNotificationBadge = config.showAppNotificationBadges,
            badgeCount = badgeCount,
          )
          if (config.showLabels) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = item.label,
              fontWeight = FontWeight.Medium,
              fontSize = 13.sp,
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
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 56.dp)
              .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(14.dp))
                .background(accentPrimary.copy(alpha = 0.15f))
                .border(0.75.dp, accentPrimary.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
                .padding(5.dp),
            contentAlignment = Alignment.Center,
          ) {
            ShortcutIconView(
              item = item,
              iconShape = config.iconShape,
              appsRepository = appsRepository,
              size = 30.dp,
              showNotificationBadge = config.showAppNotificationBadges,
              badgeCount = badgeCount,
            )
          }
          if (config.showLabels) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = item.label,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          } else {
            Spacer(modifier = Modifier.weight(1f))
          }
          Box(
            modifier =
              Modifier.padding(end = 4.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(accentPrimary.copy(alpha = 0.55f))
          )
        }
      }

      else -> {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 54.dp)
              .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = if (config.showLabels) Arrangement.Start else Arrangement.Center,
        ) {
          ShortcutIconView(
            item = item,
            iconShape = config.iconShape,
            appsRepository = appsRepository,
            size = 38.dp,
            showNotificationBadge = config.showAppNotificationBadges,
            badgeCount = badgeCount,
          )
          if (config.showLabels) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = item.label,
              fontWeight = FontWeight.Medium,
              fontSize = 13.sp,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CenteredGridSidebar(
  config: EdgeLauncherConfig,
  maxSidebarHeight: Dp,
  shortcuts: List<ShortcutItem>,
  pagesCount: Int,
  selectedPageIndex: Int,
  onSelectPage: (Int) -> Unit,
  surfaceBrush: Brush,
  borderColor: Color,
  contentColor: Color,
  accentPrimary: Color,
  isLiquidGlass: Boolean,
  dismissProgress: Float = 0f,
  appsRepository: InstalledAppsRepository,
  onLaunchShortcut: (ShortcutItem) -> Unit,
) {
  val columns = 2
  val rows = shortcuts.chunked(columns)
  val chromeAlpha = (1f - dismissProgress * 1.35f).coerceIn(0f, 1f)
  val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)
  val isBoard = config.sidebarLayoutStyle == SidebarLayoutStyle.CENTERED_BOARD

  Column(
    modifier =
      Modifier.widthIn(max = OVERLAY_MAX_WIDTH)
        .fillMaxWidth()
        .heightIn(max = maxSidebarHeight)
        .testTag("centered_grid_sidebar"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (pagesCount > 1) {
      Surface(
        shape = CircleShape,
        color = Color.Transparent,
        modifier =
          Modifier.padding(bottom = 8.dp)
            .graphicsLayer { alpha = chromeAlpha }
            .clip(CircleShape)
            .background(surfaceBrush)
            .liquidGlassOverlay(isLiquidGlass, accentPrimary, 20f)
            .border(1.dp, borderColor, CircleShape),
      ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
          PageDotsRow(pagesCount, selectedPageIndex, accentPrimary, contentColor, onSelectPage)
        }
      }
    }

    if (shortcuts.isEmpty()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(containerShape)
            .background(surfaceBrush)
            .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
            .border(1.dp, borderColor, containerShape)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center,
      ) {
        EmptySidebarState(contentColor)
      }
    } else if (isBoard) {
      Box(
        modifier =
          Modifier.weight(1f, fill = false)
            .fillMaxWidth()
            .clip(containerShape)
            .background(surfaceBrush)
            .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
            .border(1.dp, borderColor, containerShape)
      ) {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("centered_grid_list"),
        ) {
          itemsIndexed(rows) { rowIdx, rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              rowItems.forEachIndexed { colIdx, item ->
                val globalIdx = rowIdx * columns + colIdx
                CenteredGridItem(
                  item = item,
                  index = globalIdx,
                  totalCount = shortcuts.size,
                  config = config,
                  accentPrimary = accentPrimary,
                  borderColor = borderColor,
                  contentColor = contentColor,
                  surfaceBrush = surfaceBrush,
                  isLiquidGlass = isLiquidGlass,
                  dismissProgress = dismissProgress,
                  appsRepository = appsRepository,
                  onClick = { onLaunchShortcut(item) },
                  modifier = Modifier.weight(1f),
                )
              }
              repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    } else {
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 2.dp),
        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().testTag("centered_grid_list"),
      ) {
        itemsIndexed(rows) { rowIdx, rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            rowItems.forEachIndexed { colIdx, item ->
              val globalIdx = rowIdx * columns + colIdx
              CenteredGridItem(
                item = item,
                index = globalIdx,
                totalCount = shortcuts.size,
                config = config,
                accentPrimary = accentPrimary,
                borderColor = borderColor,
                contentColor = contentColor,
                surfaceBrush = surfaceBrush,
                isLiquidGlass = isLiquidGlass,
                dismissProgress = dismissProgress,
                appsRepository = appsRepository,
                onClick = { onLaunchShortcut(item) },
                modifier = Modifier.weight(1f),
              )
            }
            repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
          }
        }
      }
    }
  }
}

@Composable
private fun PageDotsRow(
  count: Int,
  selectedIndex: Int,
  accentPrimary: Color,
  contentColor: Color,
  onSelectPage: (Int) -> Unit,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(count) { idx ->
      val selected = idx == selectedIndex
      val w by
        animateDpAsState(
          targetValue = if (selected) 18.dp else 7.dp,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
          label = "page_dot_w",
        )
      Box(
        modifier =
          Modifier.height(7.dp)
            .width(w)
            .clip(CircleShape)
            .background(if (selected) accentPrimary else contentColor.copy(alpha = 0.28f))
            .clickable { onSelectPage(idx) }
      )
    }
  }
}

@Composable
private fun EmptySidebarState(contentColor: Color) {
  Box(modifier = Modifier.padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
    Icon(
      imageVector = Icons.Rounded.Apps,
      contentDescription = null,
      tint = contentColor.copy(alpha = 0.5f),
      modifier = Modifier.size(28.dp),
    )
  }
}

private fun itemReverseFraction(
  dismissProgress: Float,
  index: Int,
  totalCount: Int,
  animation: SidebarOpenAnimation,
): Float {
  if (dismissProgress <= 0f) return 0f
  val count = totalCount.coerceAtLeast(1)
  val maxOrder = (count - 1).coerceAtLeast(1)
  val order =
    when (animation) {
      SidebarOpenAnimation.WATER_DROP -> {
        val mid = (count - 1) / 2f
        val maxDist = mid.coerceAtLeast(1f)
        // Outer droplets retract first toward the middle; center closes last
        (1f - abs(index - mid) / maxDist).coerceIn(0f, 1f)
      }
      SidebarOpenAnimation.BUBBLE_POP,
      SidebarOpenAnimation.ELASTIC_GLIDE,
      SidebarOpenAnimation.FAN_BLOOM,
      SidebarOpenAnimation.SOFT_FADE,
      SidebarOpenAnimation.GENTLE_RISE -> {
        // Bottom items reverse first (exact mirror of top-to-bottom open stagger)
        (maxOrder - index).toFloat() / maxOrder.toFloat()
      }
    }
  val staggerWindow = 0.28f
  val effectiveSpan = 0.62f
  val start = order * staggerWindow
  return ((dismissProgress - start) / effectiveSpan).coerceIn(0f, 1f)
}

private data class ReverseTransform(
  val scaleX: Float = 1f,
  val scaleY: Float = 1f,
  val translationX: Float = 0f,
  val translationY: Float = 0f,
  val rotationZ: Float = 0f,
  val alphaFactor: Float = 1f,
)

private fun computeReverseTransform(
  animation: SidebarOpenAnimation,
  p: Float,
  dir: Float,
  rel: Float,
  isCascadePill: Boolean,
): ReverseTransform {
  if (p <= 0f) return ReverseTransform()
  val eased = FastOutSlowInEasing.transform(p.coerceIn(0f, 1f))
  val fullFade = (1f - eased * 1.15f).coerceIn(0f, 1f)
  return when (animation) {
    SidebarOpenAnimation.WATER_DROP ->
      if (isCascadePill) {
        ReverseTransform(
          scaleX = 1f - 0.58f * eased,
          scaleY = 1f - 0.58f * eased,
          translationX = -22f * dir * eased,
          alphaFactor = fullFade,
        )
      } else {
        ReverseTransform(
          scaleX = 1f - 0.72f * eased,
          scaleY = 1f - 0.55f * eased,
          translationX = -28f * dir * eased,
          translationY = -rel * 16f * eased,
          alphaFactor = fullFade,
        )
      }
    SidebarOpenAnimation.BUBBLE_POP ->
      ReverseTransform(
        scaleX = 1f - 0.52f * eased,
        scaleY = 1f - 0.52f * eased,
        alphaFactor = (1f - eased * 1.18f).coerceIn(0f, 1f),
      )
    SidebarOpenAnimation.ELASTIC_GLIDE ->
      ReverseTransform(
        translationX = -(if (isCascadePill) 54f else 48f) * dir * eased,
        alphaFactor = fullFade,
      )
    SidebarOpenAnimation.FAN_BLOOM ->
      if (isCascadePill) {
        ReverseTransform(
          scaleX = 1f - 0.16f * eased,
          scaleY = 1f - 0.16f * eased,
          translationX = -26f * dir * eased,
          rotationZ = rel * -4f * dir * eased,
          alphaFactor = fullFade,
        )
      } else {
        ReverseTransform(
          scaleX = 1f - 0.20f * eased,
          scaleY = 1f - 0.20f * eased,
          translationX = -24f * dir * eased,
          translationY = -rel * 22f * eased,
          rotationZ = rel * -7.5f * dir * eased,
          alphaFactor = fullFade,
        )
      }
    SidebarOpenAnimation.SOFT_FADE ->
      ReverseTransform(
        translationX = -16f * dir * eased,
        alphaFactor = fullFade,
      )
    SidebarOpenAnimation.GENTLE_RISE ->
      ReverseTransform(
        scaleX = 1f - 0.05f * eased,
        scaleY = 1f - 0.05f * eased,
        translationY = (if (isCascadePill) 16f else 24f) * eased,
        alphaFactor = fullFade,
      )
  }
}
