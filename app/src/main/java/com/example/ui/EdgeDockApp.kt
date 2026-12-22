package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.EdgeSide
import com.example.model.ShortcutItem
import com.example.ui.components.EdgeTriggerHandle
import com.example.ui.components.SideLauncherOverlay
import com.example.ui.components.resolveSidebarAccent
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.GestureSettingsScreen
import com.example.ui.screens.GridsScreen
import com.example.ui.screens.HandleGesturesSettingsScreen
import com.example.ui.screens.MotionSettingsScreen
import com.example.ui.screens.NotificationsMediaSettingsScreen
import com.example.ui.screens.QuickTogglesEditorScreen
import com.example.ui.screens.SearchSettingsScreen
import com.example.ui.screens.StatusBarSettingsScreen
import com.example.ui.theme.EdgeDockTheme

const val ROUTE_GRIDS = "grids"
const val ROUTE_GESTURE = "gesture"
const val ROUTE_QUICK_TOGGLES = "quick_toggles"
const val ROUTE_SETTINGS_APPEARANCE = "settings_appearance"
const val ROUTE_SETTINGS_STATUS_BAR = "settings_status_bar"
const val ROUTE_SETTINGS_NOTIFICATIONS_MEDIA = "settings_notifications_media"
const val ROUTE_SETTINGS_SEARCH = "settings_search"
const val ROUTE_SETTINGS_MOTION = "settings_motion"
const val ROUTE_SETTINGS_GESTURES = "settings_gestures"

private data class NavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val destinations =
  listOf(
    NavDestination(
      route = ROUTE_GRIDS,
      labelRes = R.string.nav_grids,
      selectedIcon = Icons.Rounded.GridView,
      unselectedIcon = Icons.Outlined.GridView,
      testTag = "nav_grids",
    ),
    NavDestination(
      route = ROUTE_GESTURE,
      labelRes = R.string.nav_gesture,
      selectedIcon = Icons.Rounded.Tune,
      unselectedIcon = Icons.Outlined.Tune,
      testTag = "nav_gesture",
    ),
  )

@Composable
fun EdgeDockApp(
  viewModel: EdgeDockViewModel,
  requestedRoute: String? = null,
  onConsumeRequestedRoute: () -> Unit = {},
) {
  val config by viewModel.config.collectAsStateWithLifecycle()
  val pages by viewModel.pages.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val inAppDrawerOpen by viewModel.inAppDrawerOpen.collectAsStateWithLifecycle()
  val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_GRIDS

  var openSlidersSignal by remember { mutableIntStateOf(0) }

  val overlaySettingsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refreshOverlayPermission()
      if (Settings.canDrawOverlays(context)) {
        viewModel.setSystemOverlayEnabled(true)
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.setSystemOverlayEnabled(true)
    }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshOverlayPermission()
        com.example.notifications.EdgeMediaSessionBridge.syncActiveSessions(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val requestOverlayPermissionAction = {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      )
    overlaySettingsLauncher.launch(intent)
  }

  val toggleSystemOverlayAction: (Boolean) -> Unit = { enabled ->
    if (enabled) {
      if (!Settings.canDrawOverlays(context)) {
        requestOverlayPermissionAction()
      } else if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
      ) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        viewModel.setSystemOverlayEnabled(true)
      }
    } else {
      viewModel.setSystemOverlayEnabled(false)
    }
  }

  val navigateToRoute: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val openSidebarSettingsRoute: () -> Unit = {
    viewModel.setInAppDrawerOpen(false)
    val poppedToExisting = navController.popBackStack(ROUTE_GESTURE, inclusive = false)
    if (!poppedToExisting) {
      navigateToRoute(ROUTE_GESTURE)
    }
  }

  LaunchedEffect(requestedRoute) {
    if (!requestedRoute.isNullOrEmpty()) {
      viewModel.setInAppDrawerOpen(false)
      val poppedToExisting = navController.popBackStack(requestedRoute, inclusive = false)
      if (!poppedToExisting) {
        navigateToRoute(requestedRoute)
      }
      onConsumeRequestedRoute()
    }
  }

  BackHandler(enabled = inAppDrawerOpen) {
    viewModel.setInAppDrawerOpen(false)
  }

  EdgeDockTheme(themeMode = config.themeMode) {
    val (accentPrimary, _, accentContainer) = resolveSidebarAccent(config)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
      val isFullScreenRoute =
        currentRoute == ROUTE_QUICK_TOGGLES ||
          currentRoute == ROUTE_SETTINGS_APPEARANCE ||
          currentRoute == ROUTE_SETTINGS_STATUS_BAR ||
          currentRoute == ROUTE_SETTINGS_NOTIFICATIONS_MEDIA ||
          currentRoute == ROUTE_SETTINGS_SEARCH ||
          currentRoute == ROUTE_SETTINGS_MOTION ||
          currentRoute == ROUTE_SETTINGS_GESTURES
      val useNavRail = (maxWidth >= 600.dp || isLandscape) && !isFullScreenRoute

      val targetBlurDp =
        if (!inAppDrawerOpen || !config.backgroundBlurEnabled) {
          0.dp
        } else {
          (28f * config.backgroundBlurIntensity.coerceIn(0.05f, 1.0f)).dp
        }
      val backdropBlurDp by
        androidx.compose.animation.core.animateDpAsState(
          targetValue = targetBlurDp,
          animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
          label = "in_app_backdrop_blur",
        )
      val blurModifier =
        if (backdropBlurDp > 0.dp && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
          Modifier.blur(radius = backdropBlurDp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        } else {
          Modifier
        }

      Scaffold(
        modifier = blurModifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
      ) { innerPadding ->
        Row(
          modifier =
            Modifier.fillMaxSize()
              .padding(innerPadding)
              .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
        ) {
          if (useNavRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            ) {
              Spacer(modifier = Modifier.weight(1f))
              destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToRoute(dest.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      contentDescription = stringResource(dest.labelRes),
                    )
                  },
                  label = { Text(stringResource(dest.labelRes)) },
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
              Spacer(modifier = Modifier.weight(1f))
            }
          }

          val routeIndex: (String?) -> Int = { r ->
            when (r) {
              ROUTE_GRIDS -> 0
              ROUTE_QUICK_TOGGLES -> 1
              ROUTE_GESTURE -> 2
              ROUTE_SETTINGS_APPEARANCE,
              ROUTE_SETTINGS_STATUS_BAR,
              ROUTE_SETTINGS_NOTIFICATIONS_MEDIA,
              ROUTE_SETTINGS_SEARCH,
              ROUTE_SETTINGS_MOTION,
              ROUTE_SETTINGS_GESTURES -> 3
              else -> 0
            }
          }
          NavHost(
            navController = navController,
            startDestination = ROUTE_GRIDS,
            enterTransition = {
              val forward =
                routeIndex(targetState.destination.route) >=
                  routeIndex(initialState.destination.route)
              slideInHorizontally(
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                initialOffsetX = { w -> if (forward) w / 6 else -w / 6 },
              ) +
                scaleIn(
                  initialScale = 0.985f,
                  animationSpec = tween(260, easing = FastOutSlowInEasing),
                ) +
                fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing))
            },
            exitTransition = {
              val forward =
                routeIndex(targetState.destination.route) >=
                  routeIndex(initialState.destination.route)
              slideOutHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetX = { w -> if (forward) -w / 8 else w / 8 },
              ) + fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
              slideInHorizontally(
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                initialOffsetX = { w -> -w / 6 },
              ) + fadeIn(animationSpec = tween(210, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
              slideOutHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetX = { w -> w / 8 },
              ) + fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))
            },
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(ROUTE_GRIDS) {
              GridsScreen(
                config = config,
                pages = pages,
                installedApps = installedApps,
                appsRepository = viewModel.repository.appsRepository,
                hasOverlayPermission = hasOverlayPermission,
                onToggleSystemOverlay = toggleSystemOverlayAction,
                onRequestOverlayPermission = requestOverlayPermissionAction,
                onOpenInAppDrawer = { viewModel.setInAppDrawerOpen(true) },
                onAddPage = viewModel::addPage,
                onRenamePage = viewModel::renamePage,
                onDeletePage = viewModel::deletePage,
                onAddAppShortcut = viewModel::addAppShortcut,
                onAddSystemAction = viewModel::addSystemActionShortcut,
                onAddWebShortcut = viewModel::addWebShortcut,
                onUpdateShortcut = viewModel::updateShortcut,
                onDeleteShortcut = viewModel::deleteShortcut,
                onMoveShortcut = viewModel::moveShortcut,
                onUpdateShowQuickTogglesRow = viewModel::updateShowQuickTogglesRow,
                onOpenQuickTogglesEditor = { navController.navigate(ROUTE_QUICK_TOGGLES) },
                hasBottomPill = !useNavRail && !isFullScreenRoute,
              )
            }

            composable(ROUTE_QUICK_TOGGLES) {
              QuickTogglesEditorScreen(
                config = config,
                appsRepository = viewModel.repository.appsRepository,
                onToggleEnabled = viewModel::updateShowQuickTogglesRow,
                onToggleLabels = viewModel::updateShowQuickToggleLabels,
                onSaveIds = viewModel::updateQuickToggleActionIds,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_GESTURE) {
              GestureSettingsScreen(
                config = config,
                onOpenAppearance = { navController.navigate(ROUTE_SETTINGS_APPEARANCE) },
                onOpenStatusBar = { navController.navigate(ROUTE_SETTINGS_STATUS_BAR) },
                onOpenNotificationsMedia = {
                  navController.navigate(ROUTE_SETTINGS_NOTIFICATIONS_MEDIA)
                },
                onOpenSearch = { navController.navigate(ROUTE_SETTINGS_SEARCH) },
                onOpenMotion = { navController.navigate(ROUTE_SETTINGS_MOTION) },
                onOpenGestures = { navController.navigate(ROUTE_SETTINGS_GESTURES) },
                onPreviewSidebar = { viewModel.setInAppDrawerOpen(true) },
              )
            }

            composable(ROUTE_SETTINGS_APPEARANCE) {
              AppearanceSettingsScreen(
                config = config,
                onUpdateSidebarLayoutStyle = viewModel::updateSidebarLayoutStyle,
                onUpdateSidebarSurfaceStyle = viewModel::updateSidebarSurfaceStyle,
                onUpdateSidebarAccentPalette = viewModel::updateSidebarAccentPalette,
                onUpdateIconShape = viewModel::updateIconShape,
                onUpdateThemeMode = viewModel::updateThemeMode,
                onUpdateShowLabels = viewModel::updateShowLabels,
                onUpdateShowQuickToggleLabels = viewModel::updateShowQuickToggleLabels,
                onUpdateBackdropDimIntensity = viewModel::updateBackdropDimIntensity,
                onUpdateBackgroundBlurEnabled = viewModel::updateBackgroundBlurEnabled,
                onUpdateBackgroundBlurIntensity = viewModel::updateBackgroundBlurIntensity,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_SETTINGS_NOTIFICATIONS_MEDIA) {
              NotificationsMediaSettingsScreen(
                config = config,
                onUpdateShowAppNotificationBadges = viewModel::updateShowAppNotificationBadges,
                onUpdateStatusShowDnd = viewModel::updateStatusShowDnd,
                onUpdateShowMediaControlsBar = viewModel::updateShowMediaControlsBar,
                onUpdateShowMediaAlbumArt = viewModel::updateShowMediaAlbumArt,
                onUpdateShowMediaWaveform = viewModel::updateShowMediaWaveform,
                onOpenQuickTogglesEditor = { navController.navigate(ROUTE_QUICK_TOGGLES) },
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_SETTINGS_STATUS_BAR) {
              StatusBarSettingsScreen(
                config = config,
                onUpdateShowOverlayStatusHeader = viewModel::updateShowOverlayStatusHeader,
                onUpdateStatusShowDate = viewModel::updateStatusShowDate,
                onUpdateStatusShowSeconds = viewModel::updateStatusShowSeconds,
                onUpdateStatusShowNextEvent = viewModel::updateStatusShowNextEvent,
                onUpdateStatusExpandableWeekEvents = viewModel::updateStatusExpandableWeekEvents,
                onUpdateStatusShowNetwork = viewModel::updateStatusShowNetwork,
                onUpdateStatusNetworkShowLabel = viewModel::updateStatusNetworkShowLabel,
                onUpdateStatusShowBluetooth = viewModel::updateStatusShowBluetooth,
                onUpdateStatusShowRingerMode = viewModel::updateStatusShowRingerMode,
                onUpdateStatusShowDnd = viewModel::updateStatusShowDnd,
                onUpdateStatusShowBattery = viewModel::updateStatusShowBattery,
                onUpdateStatusHeaderStyle = viewModel::updateStatusHeaderStyle,
                onUpdateShowQuickSliders = viewModel::updateShowQuickSliders,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_SETTINGS_SEARCH) {
              SearchSettingsScreen(
                config = config,
                onUpdateShowOverlaySearchBar = viewModel::updateShowOverlaySearchBar,
                onUpdateShowSearchSettingsShortcut = viewModel::updateShowSearchSettingsShortcut,
                onUpdateSearchIncludeApps = viewModel::updateSearchIncludeApps,
                onUpdateSearchIncludeShortcuts = viewModel::updateSearchIncludeShortcuts,
                onUpdateSearchIncludeSettings = viewModel::updateSearchIncludeSettings,
                onUpdateSearchIncludeContacts = viewModel::updateSearchIncludeContacts,
                onUpdateSearchIncludeWeb = viewModel::updateSearchIncludeWeb,
                onUpdateSearchIncludeCalculator = viewModel::updateSearchIncludeCalculator,
                onUpdateSearchShowCategoryChips = viewModel::updateSearchShowCategoryChips,
                onUpdateSearchAutoFocusOnOpen = viewModel::updateSearchAutoFocusOnOpen,
                onUpdateSearchWebEngine = viewModel::updateSearchWebEngine,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_SETTINGS_MOTION) {
              MotionSettingsScreen(
                config = config,
                onUpdateSidebarOpenAnimation = viewModel::updateSidebarOpenAnimation,
                onUpdateHapticFeedback = viewModel::updateHapticFeedback,
                onUpdateAutoClose = viewModel::updateAutoClose,
                onBack = { navController.popBackStack() },
              )
            }

            composable(ROUTE_SETTINGS_GESTURES) {
              HandleGesturesSettingsScreen(
                config = config,
                onUpdateEdgeSide = viewModel::updateEdgeSide,
                onUpdateVerticalPosition = viewModel::updateVerticalPosition,
                onUpdateHandleHeight = viewModel::updateHandleHeight,
                onUpdateHandleOpacity = viewModel::updateHandleOpacity,
                onUpdateHandleStyle = viewModel::updateHandleStyle,
                onUpdateTriggerSensitivity = viewModel::updateTriggerSensitivity,
                onUpdateOverrideBackGesture = viewModel::updateOverrideBackGesture,
                onUpdateSeparateLandscapePosition = viewModel::updateSeparateLandscapePosition,
                onUpdateLandscapeEdgeSide = viewModel::updateLandscapeEdgeSide,
                onUpdateLandscapeVerticalPosition = viewModel::updateLandscapeVerticalPosition,
                onUpdateLandscapeHandleHeight = viewModel::updateLandscapeHandleHeight,
                onUpdateHideInLandscape = viewModel::updateHideInLandscape,
                onBack = { navController.popBackStack() },
              )
            }
          }
        }
      }

      // Material 3 Expressive Floating Bottom Bar
      if (!useNavRail && !isFullScreenRoute) {
        ExpressiveFloatingBottomBar(
          currentRoute = currentRoute,
          accentPrimary = accentPrimary,
          accentContainer = accentContainer,
          onSelectRoute = navigateToRoute,
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .then(blurModifier)
              .navigationBarsPadding()
              .padding(bottom = 14.dp, start = 20.dp, end = 20.dp),
        )
      }

      // Live In-App Pixel Single-Column Bubble Sidebar
      SideLauncherOverlay(
        visible = inAppDrawerOpen,
        config = config,
        pages = pages,
        appsRepository = viewModel.repository.appsRepository,
        onLaunchShortcut = { item -> viewModel.launchShortcut(item) },
        onDismiss = { viewModel.setInAppDrawerOpen(false) },
        onOpenSidebarSettings = openSidebarSettingsRoute,
        openSlidersSignal = openSlidersSignal,
      )

      val hiddenInLandscape = config.isSidebarHiddenIn(isLandscape)
      LaunchedEffect(hiddenInLandscape) {
        if (hiddenInLandscape && inAppDrawerOpen) {
          viewModel.setInAppDrawerOpen(false)
        }
      }

      val showHandle = !inAppDrawerOpen && !hiddenInLandscape
      if (showHandle) {
        val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
        val activeVerticalPos = config.effectiveVerticalPosition(isLandscape)
        val handleHeight = config.effectiveHandleHeightDp(isLandscape).dp
        val glowPad = if (config.handleStyle == com.example.model.HandleStyle.GLOW_BAR) 18.dp else 0.dp
        val availableHeight = (maxHeight - handleHeight).coerceAtLeast(0.dp)
        val rawYOffset = availableHeight * activeVerticalPos - glowPad
        val maxAllowedYOffset = (maxHeight - handleHeight - glowPad * 2).coerceAtLeast(0.dp)
        val yOffset = rawYOffset.coerceIn(0.dp, maxAllowedYOffset)
        val handleAlign =
          if (activeEdgeSide == EdgeSide.LEFT) Alignment.TopStart else Alignment.TopEnd

        Box(modifier = Modifier.align(handleAlign).offset(y = yOffset)) {
          EdgeTriggerHandle(
            config = config,
            onTriggerOnce = { viewModel.setInAppDrawerOpen(true) },
            accessibilityLabel = stringResource(R.string.cd_edge_handle),
            modifier = Modifier.testTag("in_app_edge_handle"),
          )
        }
      }
    }
  }
}

@Composable
private fun ExpressiveFloatingBottomBar(
  currentRoute: String,
  accentPrimary: Color,
  accentContainer: Color,
  onSelectRoute: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
    tonalElevation = 10.dp,
    shadowElevation = 16.dp,
    modifier =
      modifier
        .height(64.dp)
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
          shape = CircleShape,
        ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      destinations.forEach { dest ->
        val selected = currentRoute == dest.route
        val pillBg by
          animateColorAsState(
            targetValue = if (selected) accentContainer else Color.Transparent,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "floating_nav_bg",
          )
        val tintColor by
          animateColorAsState(
            targetValue =
              if (selected) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            label = "floating_nav_tint",
          )

        val iconScale by
          animateFloatAsState(
            targetValue = if (selected) 1.08f else 0.96f,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
            label = "floating_nav_icon_scale",
          )

        Box(
          modifier =
            Modifier.height(52.dp)
              .clip(CircleShape)
              .background(pillBg)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onSelectRoute(dest.route) },
              )
              .padding(horizontal = 18.dp)
              .testTag(dest.testTag),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = stringResource(dest.labelRes),
              tint = tintColor,
              modifier =
                Modifier.size(22.dp).graphicsLayer {
                  scaleX = iconScale
                  scaleY = iconScale
                },
            )
            AnimatedVisibility(
              visible = selected,
              enter =
                expandHorizontally(
                  animationSpec = tween(220, easing = FastOutSlowInEasing),
                  expandFrom = Alignment.Start,
                ) + fadeIn(tween(180)),
              exit =
                shrinkHorizontally(
                  animationSpec = tween(180, easing = FastOutSlowInEasing),
                  shrinkTowards = Alignment.Start,
                ) + fadeOut(tween(120)),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = stringResource(dest.labelRes),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}
