package com.example

import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EdgeDockRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun gridsScreenIsHomeAndOpensOverlayWithBottomSlidersAndClock() {
    composeTestRule.onNodeWithText("Shortcut Grids").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_studio").assertDoesNotExist()
    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithContentDescription("Close side launcher").assertDoesNotExist()
    composeTestRule.onNodeWithTag("overlay_status_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_clock_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("centered_grid_sidebar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sliders_collapse_chip").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Expand sliders", useUnmergedTree = true).assertIsDisplayed()

    val gridBounds = composeTestRule.onNodeWithTag("centered_grid_sidebar").getUnclippedBoundsInRoot()
    val controlsBounds = composeTestRule.onNodeWithTag("sliders_collapse_chip").getUnclippedBoundsInRoot()
    val gapAboveControls = controlsBounds.top.value - gridBounds.bottom.value
    org.junit.Assert.assertTrue(
      "Grid apps should sit near the bottom directly above the controls slider (gap=$gapAboveControls)",
      gapAboveControls in 0f..48f,
    )

    composeTestRule.onNodeWithTag("sliders_collapse_chip").performClick()
    composeTestRule.onNodeWithTag("horizontal_quick_sliders").assertIsDisplayed()
    composeTestRule.onNodeWithTag("horizontal_adaptive_brightness_toggle").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Collapse sliders", useUnmergedTree = true).assertIsDisplayed()

    org.junit.Assert.assertEquals(
      androidx.compose.ui.text.font.FontFamily.Default,
      com.example.ui.theme.EdgeDockTypography.displaySmall.fontFamily,
    )
    org.junit.Assert.assertEquals(
      androidx.compose.ui.text.font.FontFamily.Default,
      com.example.ui.theme.EdgeDockTypography.bodyLarge.fontFamily,
    )
    org.junit.Assert.assertEquals(
      androidx.compose.ui.text.font.FontFamily.Default,
      com.example.ui.theme.EdgeDockTypography.labelSmall.fontFamily,
    )
  }

  @Test
  fun floatingBottomBarSwitchesToSettingsHubAndOpensSubMenus() {
    composeTestRule.onNodeWithTag("nav_grids").assertIsDisplayed()
    composeTestRule.onNodeWithText("Shortcut Grids").assertIsDisplayed()
    composeTestRule.onNodeWithTag("new_page_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_gesture").performClick()
    composeTestRule.onNodeWithText("Customize").assertIsDisplayed()
    composeTestRule.onNodeWithText("LIVE PREVIEW").assertIsDisplayed()
    composeTestRule.onNodeWithTag("preview_animation_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_nav_appearance").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_nav_status_bar").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_motion"))
    composeTestRule.onNodeWithTag("settings_nav_motion").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_gestures"))
    composeTestRule.onNodeWithTag("settings_nav_gestures").assertIsDisplayed()

    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_appearance"))
    composeTestRule.onNodeWithTag("settings_nav_appearance").performClick()
    composeTestRule.onNodeWithTag("layout_centered_grid").assertIsDisplayed()
    composeTestRule.onNodeWithTag("layout_centered_tiles").assertIsDisplayed()
    composeTestRule.onNodeWithTag("layout_centered_board").assertIsDisplayed()
    composeTestRule.onNodeWithTag("layout_centered_accent").assertIsDisplayed()
    composeTestRule.onNodeWithTag("layout_arced_fan").assertDoesNotExist()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("background_blur_slider"))
    composeTestRule.onNodeWithTag("background_blur_switch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("background_blur_slider").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()

    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_motion"))
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_status_bar"))
    composeTestRule.onNodeWithTag("settings_nav_status_bar").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("status_header_switch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("status_24h_switch").assertDoesNotExist()
    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()

    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_gestures"))
    composeTestRule.onNodeWithTag("settings_hub_list").performTouchInput { swipeUp() }
    composeTestRule.onNodeWithTag("settings_nav_gestures").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("sidebar_edge_padding_slider").assertDoesNotExist()
    composeTestRule.onNodeWithTag("trigger_mode_swipe_hold_drag").assertDoesNotExist()
    composeTestRule.onNodeWithTag("trigger_mode_swipe_once").assertDoesNotExist()
    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
  }

  @Test
  fun configMapsSensitivityDimAndQuickControlsWithoutRemovedModes() {
    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertTrue(defaultCfg.triggerThresholdDp in 22f..27f)
    org.junit.Assert.assertTrue(defaultCfg.overrideBackGesture)
    org.junit.Assert.assertTrue(defaultCfg.shouldShowQuickControls)
    org.junit.Assert.assertTrue(defaultCfg.backdropDimIntensity in 0.0f..0.85f)
    org.junit.Assert.assertTrue(defaultCfg.backgroundBlurEnabled)
    org.junit.Assert.assertTrue(defaultCfg.backgroundBlurIntensity in 0.05f..1.0f)
    org.junit.Assert.assertFalse(defaultCfg.statusShowNextEvent)
    org.junit.Assert.assertEquals(
      com.example.model.SidebarLayoutStyle.CENTERED_GRID,
      defaultCfg.sidebarLayoutStyle,
    )
    org.junit.Assert.assertEquals(
      setOf(
        com.example.model.SidebarLayoutStyle.CENTERED_GRID,
        com.example.model.SidebarLayoutStyle.CENTERED_TILES,
        com.example.model.SidebarLayoutStyle.CENTERED_BOARD,
        com.example.model.SidebarLayoutStyle.CENTERED_ACCENT,
      ),
      com.example.model.SidebarLayoutStyle.entries.toSet(),
    )

    val hiddenSliders = defaultCfg.copy(showQuickSliders = false)
    org.junit.Assert.assertFalse(hiddenSliders.shouldShowQuickControls)

    val highSens = defaultCfg.copy(triggerSensitivity = 1.0f)
    val lowSens = defaultCfg.copy(triggerSensitivity = 0.15f)
    org.junit.Assert.assertTrue(highSens.triggerThresholdDp < lowSens.triggerThresholdDp)

    val anims = com.example.model.SidebarOpenAnimation.entries
    org.junit.Assert.assertEquals(6, anims.size)
    org.junit.Assert.assertTrue(anims.contains(com.example.model.SidebarOpenAnimation.SOFT_FADE))
    org.junit.Assert.assertTrue(anims.contains(com.example.model.SidebarOpenAnimation.GENTLE_RISE))
  }

  @Test
  fun systemToolsCatalogIncludesInstantControlsMediaAndQuickSettings() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val repo = com.example.data.apps.InstalledAppsRepository(context)
    val actions = repo.systemActions
    org.junit.Assert.assertTrue(actions.size >= 25)
    val categories = actions.map { it.category }.toSet()
    org.junit.Assert.assertTrue(categories.containsAll(listOf("Controls", "Media", "System")))

    val flashlightItem =
      com.example.model.ShortcutItem(
        pageId = 1,
        orderIndex = 0,
        label = "Flashlight",
        type = com.example.model.ShortcutType.SYSTEM_ACTION,
        targetUri = "action://flashlight",
      )
    val wifiItem =
      com.example.model.ShortcutItem(
        pageId = 1,
        orderIndex = 1,
        label = "Wi-Fi",
        type = com.example.model.ShortcutType.SYSTEM_ACTION,
        targetUri = "action://wifi",
      )
    org.junit.Assert.assertTrue(repo.isInstantSystemAction(flashlightItem))
    org.junit.Assert.assertFalse(repo.isInstantSystemAction(wifiItem))
  }

  @Test
  fun landscapeConfigResolvesEffectiveEdgePositionAndHeight() {
    val shared =
      com.example.model.EdgeLauncherConfig(
        edgeSide = com.example.model.EdgeSide.LEFT,
        verticalPositionFraction = 0.72f,
        handleHeightDp = 210,
        separateLandscapePosition = false,
      )
    org.junit.Assert.assertEquals(
      com.example.model.EdgeSide.LEFT,
      shared.effectiveEdgeSide(isLandscape = false),
    )
    org.junit.Assert.assertEquals(
      com.example.model.EdgeSide.LEFT,
      shared.effectiveEdgeSide(isLandscape = true),
    )
    org.junit.Assert.assertEquals(0.72f, shared.effectiveVerticalPosition(isLandscape = true), 0.001f)
    org.junit.Assert.assertEquals(210, shared.effectiveHandleHeightDp(isLandscape = false))
    // Gently capped when mirroring portrait into shorter landscape screens
    org.junit.Assert.assertEquals(168, shared.effectiveHandleHeightDp(isLandscape = true))

    val custom =
      shared.copy(
        separateLandscapePosition = true,
        landscapeEdgeSide = com.example.model.EdgeSide.RIGHT,
        landscapeVerticalPositionFraction = 0.35f,
        landscapeHandleHeightDp = 104,
      )
    org.junit.Assert.assertEquals(
      com.example.model.EdgeSide.LEFT,
      custom.effectiveEdgeSide(isLandscape = false),
    )
    org.junit.Assert.assertEquals(
      com.example.model.EdgeSide.RIGHT,
      custom.effectiveEdgeSide(isLandscape = true),
    )
    org.junit.Assert.assertEquals(0.72f, custom.effectiveVerticalPosition(isLandscape = false), 0.001f)
    org.junit.Assert.assertEquals(0.35f, custom.effectiveVerticalPosition(isLandscape = true), 0.001f)
    org.junit.Assert.assertEquals(104, custom.effectiveHandleHeightDp(isLandscape = true))
  }

  @Test
  @Config(sdk = [36], qualifiers = "w891dp-h411dp-land")
  fun gridsRendersCleanlyInLandscapeWithNavRail() {
    composeTestRule.onNodeWithText("Shortcut Grids").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_studio").assertDoesNotExist()
    composeTestRule.onNodeWithTag("nav_grids").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_gesture").assertIsDisplayed()
    composeTestRule.onNodeWithTag("slide_open_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_gesture").performClick()
    composeTestRule.onNodeWithText("LIVE · LANDSCAPE").assertIsDisplayed()
  }

  @Test
  fun hideInLandscapeConfigHidesOnlyInLandscape() {
    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertFalse(defaultCfg.hideInLandscape)
    org.junit.Assert.assertFalse(defaultCfg.isSidebarHiddenIn(isLandscape = false))
    org.junit.Assert.assertFalse(defaultCfg.isSidebarHiddenIn(isLandscape = true))

    val hiddenCfg = defaultCfg.copy(hideInLandscape = true)
    org.junit.Assert.assertFalse(hiddenCfg.isSidebarHiddenIn(isLandscape = false))
    org.junit.Assert.assertTrue(hiddenCfg.isSidebarHiddenIn(isLandscape = true))
  }

  @Test
  fun quickTogglesDefaultsValidAndGridsShowsEditorCard() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val repo = com.example.data.apps.InstalledAppsRepository(context)
    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertTrue(defaultCfg.showQuickTogglesRow)
    org.junit.Assert.assertEquals(5, defaultCfg.quickToggleActionIds.size)
    defaultCfg.quickToggleActionIds.forEach { id ->
      org.junit.Assert.assertNotNull(repo.findSystemAction(id))
    }

    composeTestRule.onNodeWithTag("nav_grids").performClick()
    composeTestRule.onNodeWithTag("quick_toggles_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_quick_toggles_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("edit_quick_toggles_button").performClick()
    composeTestRule.onNodeWithTag("quick_toggles_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("reset_quick_toggles_button").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("quick_toggles_editor_list")
      .performScrollToNode(hasTestTag("quick_toggles_search"))
    composeTestRule.onNodeWithTag("quick_toggles_search").assertIsDisplayed()
  }

  @Test
  fun statusHeaderDefaultsNetworkAndCalendarReadAreSafe() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertTrue(defaultCfg.showOverlayStatusHeader)
    org.junit.Assert.assertFalse(defaultCfg.statusShowSeconds)
    org.junit.Assert.assertFalse(defaultCfg.statusShowNextEvent)
    org.junit.Assert.assertTrue(defaultCfg.statusShowBluetooth)
    org.junit.Assert.assertTrue(defaultCfg.statusShowRingerMode)
    org.junit.Assert.assertTrue(defaultCfg.statusShowDnd)
    org.junit.Assert.assertTrue(defaultCfg.statusShowBattery)
    org.junit.Assert.assertEquals(
      com.example.model.StatusHeaderStyle.PILL,
      defaultCfg.statusHeaderStyle,
    )
    org.junit.Assert.assertTrue(defaultCfg.statusExpandableWeekEvents)
    val snapshot = com.example.ui.components.readSystemStatusSnapshot(context)
    org.junit.Assert.assertTrue(com.example.ui.components.NetworkStatusKind.entries.contains(snapshot.network))
    org.junit.Assert.assertTrue(com.example.ui.components.RingerStatusKind.entries.contains(snapshot.ringerMode))
    org.junit.Assert.assertNull(com.example.ui.components.readNextCalendarEvent(context))
    org.junit.Assert.assertTrue(com.example.ui.components.readUpcomingCalendarEvents(context).isEmpty())
  }

  @Test
  fun playPauseQuickToggleUpdatesLabelShowsVisualizerAndDetectsCharging() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val batteryIntent =
      android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).apply {
        putExtra(android.os.BatteryManager.EXTRA_STATUS, android.os.BatteryManager.BATTERY_STATUS_CHARGING)
        putExtra(android.os.BatteryManager.EXTRA_PLUGGED, android.os.BatteryManager.BATTERY_PLUGGED_USB)
        putExtra(android.os.BatteryManager.EXTRA_LEVEL, 64)
        putExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
      }
    context.sendStickyBroadcast(batteryIntent)

    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showQuickToggleLabels = true,
          quickToggleActionIds =
            listOf(
              "action://flashlight",
              "action://play_pause",
              "action://bluetooth",
              "action://sound_mode",
            ),
        )
      }
    }

    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_charging_animation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_toggle_play_pause").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("quick_toggle_label_play_pause", useUnmergedTree = true)
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Play").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").assertDoesNotExist()

    composeTestRule.onNodeWithTag("quick_toggle_play_pause").performClick()
    composeTestRule.onNodeWithText("Pause").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").assertIsDisplayed()

    composeTestRule.onNodeWithTag("quick_toggle_play_pause").performClick()
    composeTestRule.onNodeWithText("Play").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").assertDoesNotExist()

    // Unplugging charger smoothly removes charging animation
    context.sendBroadcast(android.content.Intent(android.content.Intent.ACTION_POWER_DISCONNECTED))
    composeTestRule.onNodeWithTag("overlay_charging_animation").assertDoesNotExist()
  }

  @Test
  fun quickToggleLabelsHideSwipeUpDismissesAndHyperDropHandleSelectable() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showQuickToggleLabels = true,
          quickToggleActionIds = com.example.model.EdgeLauncherConfig.DEFAULT_QUICK_TOGGLES,
        )
      }
    }

    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertTrue(defaultCfg.showQuickToggleLabels)
    org.junit.Assert.assertTrue(
      com.example.model.HandleStyle.entries.contains(com.example.model.HandleStyle.HYPER_DROP)
    )
    org.junit.Assert.assertTrue(
      com.example.model.HandleStyle.entries.contains(com.example.model.HandleStyle.HYPER_DROP_PURE)
    )

    // Hide Quick Toggle Labels in Quick Toggles Editor
    composeTestRule.onNodeWithTag("edit_quick_toggles_button").performClick()
    composeTestRule.onNodeWithTag("quick_toggle_labels_switch").performClick()
    composeTestRule.onNodeWithTag("quick_toggles_back_button").performClick()

    // Open overlay: quick toggle icons stay displayed, labels are hidden
    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_status_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_toggle_flashlight").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("quick_toggle_label_flashlight", useUnmergedTree = true)
      .assertDoesNotExist()

    // Swipe up from bottom gesture bar region dismisses overlay
    composeTestRule.onNodeWithTag("overlay_root_container").performTouchInput {
      swipeUp(startY = bottom - 8f, endY = bottom - 280f, durationMillis = 180)
    }
    composeTestRule.onNodeWithTag("overlay_status_header").assertDoesNotExist()

    // Navigate to Handle & Gestures and select Black Drop & Solid Drop styles
    composeTestRule.onNodeWithTag("nav_gesture").performClick()
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_gestures"))
    composeTestRule.onNodeWithTag("settings_nav_gestures").performClick()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("handle_style_hyper_drop"))
    composeTestRule
      .onNodeWithTag("handle_style_hyper_drop")
      .assertIsDisplayed()
      .performClick()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("handle_style_hyper_drop_pure"))
    composeTestRule
      .onNodeWithTag("handle_style_hyper_drop_pure")
      .assertIsDisplayed()
      .performClick()
  }

  @Test
  fun overlayLifecycleOwnerProvidesBackDispatcherForSidebarOverlay() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    var backInvoked = false
    val owner = com.example.overlay.OverlayLifecycleOwner { backInvoked = true }
    val view = android.widget.FrameLayout(context)
    owner.attachToView(view)
    owner.onCreateAndResume()

    val backOwner = view.findViewTreeOnBackPressedDispatcherOwner()
    org.junit.Assert.assertNotNull(backOwner)
    backOwner!!.onBackPressedDispatcher.onBackPressed()
    org.junit.Assert.assertTrue(backInvoked)

    owner.onDestroy()
  }

  @Test
  fun universalSearchEngineMatchesMathSettingsAppsWebAndRespectsFilters() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val appsRepo = com.example.data.apps.InstalledAppsRepository(context)
    val settingsCatalog = com.example.data.search.buildSearchableSettingsCatalog(appsRepo)

    org.junit.Assert.assertEquals("120", com.example.data.search.evaluateMathExpression("24 * 5"))
    org.junit.Assert.assertEquals("12.5", com.example.data.search.evaluateMathExpression("100 / 8"))
    org.junit.Assert.assertTrue(com.example.data.search.looksLikeUrl("wikipedia.org"))
    org.junit.Assert.assertTrue(com.example.data.search.looksLikePhoneNumber("+1 415-555-0199"))

    val apps =
      listOf(
        com.example.model.InstalledAppInfo(
          packageName = "com.example.photos",
          activityName = "Main",
          label = "Photos",
          iconBitmap = null,
        )
      )
    val fullConfig = com.example.model.EdgeLauncherConfig(showOverlaySearchBar = true)
    val wifiResults =
      com.example.data.search.performUniversalSearch(
        query = "wifi",
        categoryFilter = com.example.data.search.SearchResultCategory.ALL,
        config = fullConfig,
        installedApps = apps,
        pages = emptyList(),
        settingsCatalog = settingsCatalog,
        contacts = emptyList(),
        appsRepository = appsRepo,
        hasContactsPerm = false,
      )
    org.junit.Assert.assertTrue(
      wifiResults.any { it.category == com.example.data.search.SearchResultCategory.SETTINGS && it.title.contains("Wi-Fi") }
    )
    org.junit.Assert.assertTrue(
      wifiResults.any { it.category == com.example.data.search.SearchResultCategory.WEB }
    )

    val noWebNoSettings = fullConfig.copy(searchIncludeSettings = false, searchIncludeWeb = false)
    val filteredResults =
      com.example.data.search.performUniversalSearch(
        query = "wifi",
        categoryFilter = com.example.data.search.SearchResultCategory.ALL,
        config = noWebNoSettings,
        installedApps = apps,
        pages = emptyList(),
        settingsCatalog = settingsCatalog,
        contacts = emptyList(),
        appsRepository = appsRepo,
        hasContactsPerm = false,
      )
    org.junit.Assert.assertTrue(filteredResults.isEmpty())
  }

  @Test
  fun universalSearchSettingsAndBottomOverlaySearchBarWork() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showOverlaySearchBar = true,
          searchIncludeApps = true,
          searchIncludeShortcuts = true,
          searchIncludeSettings = true,
          searchIncludeWeb = true,
          searchIncludeCalculator = true,
          searchWebEngine = com.example.model.SearchWebEngine.GOOGLE,
        )
      }
    }

    // Open Customize -> Universal Search settings menu and switch web engine to DuckDuckGo
    composeTestRule.onNodeWithTag("nav_gesture").performClick()
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_search"))
    composeTestRule.onNodeWithTag("settings_nav_search").performClick()
    composeTestRule.onNodeWithTag("search_bar_enabled_switch").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("search_source_contacts_switch"))
    composeTestRule.onNodeWithTag("search_source_apps_switch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_source_settings_switch").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_source_contacts_switch").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("search_auto_focus_switch"))
    composeTestRule.onNodeWithTag("search_engine_duckduckgo").performClick()
    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
    composeTestRule.onNodeWithTag("nav_grids").performClick()

    // Open overlay and verify clean centered Search bar without engine pill stays bottom-anchored
    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_status_header").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_bar_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Search", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Google", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("DuckDuckGo", useUnmergedTree = true).assertDoesNotExist()
    val boundsBeforeFocus = composeTestRule.onNodeWithTag("overlay_search_bar_card").getUnclippedBoundsInRoot()
    composeTestRule.onNodeWithTag("overlay_search_input").performClick()
    composeTestRule.onNodeWithTag("overlay_search_results_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("overlay_search_input").performTextInput("24*5")
    composeTestRule.onNodeWithTag("overlay_status_header").assertDoesNotExist()
    composeTestRule.onNodeWithTag("overlay_search_results_panel").assertIsDisplayed()
    composeTestRule.onNodeWithText("= 120").assertIsDisplayed()
    val boundsAfterInput = composeTestRule.onNodeWithTag("overlay_search_bar_card").getUnclippedBoundsInRoot()
    org.junit.Assert.assertTrue(
      "Search bar should stay near the bottom rather than jumping far up",
      kotlin.math.abs(boundsAfterInput.bottom.value - boundsBeforeFocus.bottom.value) <= 24f,
    )

    // Broad query matching >3 items must display strictly at most 3 result rows
    composeTestRule.onNodeWithTag("overlay_search_clear_button").performClick()
    composeTestRule.onNodeWithTag("overlay_search_input").performTextInput("s")
    composeTestRule.onNodeWithTag("overlay_search_result_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_result_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_result_2").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_result_3").assertDoesNotExist()

    // Clear and search for a system setting + web search
    composeTestRule.onNodeWithTag("overlay_search_clear_button").performClick()
    composeTestRule.onNodeWithTag("overlay_search_input").performTextInput("wifi")
    composeTestRule.onNodeWithText("Wi-Fi").assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("overlay_search_chip_web")
      .performScrollTo()
      .performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000) {
      composeTestRule
        .onAllNodes(androidx.compose.ui.test.hasText("Web search via DuckDuckGo"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule.onNodeWithText("Web search via DuckDuckGo").assertIsDisplayed()
  }

  @Test
  fun tappingEntireEventsBarExpandsWeekEventsAndClickingEventOpensCalendar() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    org.robolectric.Shadows.shadowOf(context.applicationContext as android.app.Application)
      .grantPermissions(android.Manifest.permission.READ_CALENDAR)

    val now = System.currentTimeMillis()
    val startMs = now + 3_600_000L
    val endMs = startMs + 1_800_000L
    val fakeProvider =
      object : android.content.ContentProvider() {
        override fun onCreate() = true

        override fun query(
          uri: android.net.Uri,
          projection: Array<out String>?,
          selection: String?,
          selectionArgs: Array<out String>?,
          sortOrder: String?,
        ): android.database.Cursor {
          val cols =
            projection
              ?: arrayOf(
                android.provider.CalendarContract.Instances.EVENT_ID,
                android.provider.CalendarContract.Instances.TITLE,
                android.provider.CalendarContract.Instances.BEGIN,
                android.provider.CalendarContract.Instances.END,
                android.provider.CalendarContract.Instances.ALL_DAY,
              )
          return android.database.MatrixCursor(cols).apply {
            addRow(arrayOf<Any>(42L, "Team Sync", startMs, endMs, 0))
          }
        }

        override fun getType(uri: android.net.Uri) = null

        override fun insert(uri: android.net.Uri, values: android.content.ContentValues?) = null

        override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?) = 0

        override fun update(
          uri: android.net.Uri,
          values: android.content.ContentValues?,
          selection: String?,
          selectionArgs: Array<out String>?,
        ) = 0
      }
    fakeProvider.attachInfo(
      context,
      android.content.pm.ProviderInfo().apply {
        authority = android.provider.CalendarContract.AUTHORITY
      },
    )
    org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(
      android.provider.CalendarContract.AUTHORITY,
      fakeProvider,
    )

    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showOverlayStatusHeader = true,
          statusShowNextEvent = true,
          statusExpandableWeekEvents = true,
        )
      }
    }

    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_next_event", useUnmergedTree = true).assertIsDisplayed()

    // Tapping the event label area of the bar (not just the arrow) expands the panel
    composeTestRule.onNodeWithTag("overlay_next_event", useUnmergedTree = true).performClick()
    composeTestRule.onNodeWithTag("overlay_week_events_panel").assertIsDisplayed()
    val eventsBounds =
      composeTestRule.onNodeWithTag("overlay_week_events_panel").getUnclippedBoundsInRoot()
    val slidersChipBounds =
      composeTestRule.onNodeWithTag("sliders_collapse_chip").getUnclippedBoundsInRoot()
    org.junit.Assert.assertTrue(
      "Expanded week events panel (${eventsBounds.bottom}) should not overlap bottom controls (${slidersChipBounds.top})",
      eventsBounds.bottom.value <= slidersChipBounds.top.value + 1f,
    )
    composeTestRule.onNodeWithTag("overlay_week_event_42").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("overlay_status_header").assertDoesNotExist()

    val launched =
      org.robolectric.Shadows.shadowOf(composeTestRule.activity).nextStartedActivity
        ?: org.robolectric.Shadows.shadowOf(context.applicationContext as android.app.Application)
          .nextStartedActivity
    org.junit.Assert.assertNotNull("Expected Calendar intent to be launched", launched)
    org.junit.Assert.assertEquals(android.content.Intent.ACTION_VIEW, launched.action)
    org.junit.Assert.assertEquals(
      android.content.ContentUris.withAppendedId(
        android.provider.CalendarContract.Events.CONTENT_URI,
        42L,
      ),
      launched.data,
    )
    org.junit.Assert.assertEquals(
      startMs,
      launched.getLongExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1L),
    )
  }

  @Test
  fun searchBarSettingsShortcutOpensCustomizeAndCanBeDisabled() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showOverlaySearchBar = true,
          showSearchSettingsShortcut = true,
        )
      }
    }

    // Open overlay and verify the circular settings button sits to the right of the search pill
    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_search_bar_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_settings_button").assertIsDisplayed()
    val searchBounds =
      composeTestRule.onNodeWithTag("overlay_search_bar_card").getUnclippedBoundsInRoot()
    val settingsBtnBounds =
      composeTestRule.onNodeWithTag("overlay_search_settings_button").getUnclippedBoundsInRoot()
    org.junit.Assert.assertTrue(
      "Circular settings button should sit to the right of the search bar",
      settingsBtnBounds.left.value >= searchBounds.right.value - 1f,
    )
    val searchHeight = searchBounds.bottom.value - searchBounds.top.value
    val btnHeight = settingsBtnBounds.bottom.value - settingsBtnBounds.top.value
    val btnWidth = settingsBtnBounds.right.value - settingsBtnBounds.left.value
    org.junit.Assert.assertTrue(
      "Settings button height ($btnHeight) should match search bar height ($searchHeight)",
      kotlin.math.abs(btnHeight - searchHeight) <= 2f,
    )
    org.junit.Assert.assertTrue(
      "Settings button should stay circular ($btnWidth x $btnHeight)",
      kotlin.math.abs(btnWidth - btnHeight) <= 2f,
    )

    // Tapping the circular settings button closes the overlay and opens Sidebar Settings (Customize)
    composeTestRule.onNodeWithTag("overlay_search_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("overlay_search_bar_card").assertDoesNotExist()
    composeTestRule.onNodeWithText("Customize").assertIsDisplayed()

    // Navigate to Universal Search and disable the Sidebar Settings Shortcut toggle
    composeTestRule
      .onNodeWithTag("settings_hub_list")
      .performScrollToNode(hasTestTag("settings_nav_search"))
    composeTestRule.onNodeWithTag("settings_nav_search").performClick()
    composeTestRule
      .onNodeWithTag("settings_subpage_list")
      .performScrollToNode(hasTestTag("search_settings_shortcut_switch"))
    composeTestRule.onNodeWithTag("search_settings_shortcut_switch").performClick()
    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
    composeTestRule.onNodeWithTag("nav_grids").performClick()

    // Open overlay again and verify the settings shortcut button is gone
    composeTestRule.onNodeWithTag("slide_open_button").performClick()
    composeTestRule.onNodeWithTag("overlay_search_bar_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overlay_search_settings_button").assertDoesNotExist()
  }

  @Test
  fun notificationListenerServiceRegisteredAndMediaSessionMetadataRendersOnPlayer() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val pkgInfo =
      context.packageManager.getPackageInfo(
        context.packageName,
        android.content.pm.PackageManager.GET_SERVICES,
      )
    val listenerService =
      pkgInfo.services?.firstOrNull {
        it.name == com.example.notifications.EdgeNotificationListenerService::class.java.name
      }
    org.junit.Assert.assertNotNull("EdgeNotificationListenerService must be declared in manifest", listenerService)
    org.junit.Assert.assertEquals(
      android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE,
      listenerService?.permission,
    )

    val appsRepo = com.example.data.apps.InstalledAppsRepository(context)
    val mediaPlayerAction = appsRepo.findSystemAction("action://media_player")
    org.junit.Assert.assertNotNull(mediaPlayerAction)
    org.junit.Assert.assertEquals("Media", mediaPlayerAction?.category)

    val artBitmap = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888)
    val configRepo = com.example.data.prefs.EdgeConfigRepository(context)
    kotlinx.coroutines.runBlocking {
      configRepo.updateConfig {
        it.copy(
          showQuickTogglesRow = true,
          showQuickToggleLabels = true,
          quickToggleActionIds =
            listOf(
              "action://flashlight",
              "action://play_pause",
              "action://bluetooth",
              "action://sound_mode",
            ),
        )
      }
    }

    try {
      com.example.notifications.EdgeMediaSessionBridge.setStateForTesting(
        com.example.notifications.ActiveMediaSessionState(
          title = "Midnight City",
          artist = "M83",
          albumArt = artBitmap.asImageBitmap(),
          packageName = "com.example.music",
          appLabel = "Pixel Music",
          isPlaying = true,
        )
      )

      composeTestRule.onNodeWithTag("slide_open_button").performClick()
      composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").assertIsDisplayed()
      composeTestRule.onNodeWithTag("quick_media_visualizer_waveform", useUnmergedTree = true).assertIsDisplayed()
      val dockBounds = composeTestRule.onNodeWithTag("quick_toggles_dock").getUnclippedBoundsInRoot()
      val mediaBounds =
        composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").getUnclippedBoundsInRoot()
      val waveformBounds =
        composeTestRule.onNodeWithTag("quick_media_visualizer_waveform", useUnmergedTree = true)
          .getUnclippedBoundsInRoot()
      org.junit.Assert.assertTrue(
        "Media player should sit inside quick toggles dock bounds",
        mediaBounds.top.value >= dockBounds.top.value - 1f &&
          mediaBounds.bottom.value <= dockBounds.bottom.value + 1f,
      )
      org.junit.Assert.assertTrue(
        "Visualizer waveform should span cleanly inside media player",
        waveformBounds.right.value - waveformBounds.left.value >= 120f,
      )
      composeTestRule.onNodeWithTag("quick_media_album_art", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Midnight City", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("M83", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("quick_media_prev_button").assertIsDisplayed()
      composeTestRule.onNodeWithTag("quick_media_play_pause_button").assertIsDisplayed()
      composeTestRule.onNodeWithTag("quick_media_next_button").assertIsDisplayed()

      com.example.notifications.EdgeMediaSessionBridge.setStateForTesting(null)
      composeTestRule.onNodeWithText("Play").assertIsDisplayed()
      composeTestRule.onNodeWithTag("quick_toggles_music_visualizer").assertDoesNotExist()
    } finally {
      com.example.notifications.EdgeMediaSessionBridge.setStateForTesting(null)
    }
  }

  @Test
  fun notificationBadgesOptionRequestsAccessAndDisplaysLiveAppBadgeCounts() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val defaultCfg = com.example.model.EdgeLauncherConfig()
    org.junit.Assert.assertFalse(defaultCfg.showAppNotificationBadges)

    // Verify notification badge counting logic skips ongoing alerts, own package, and summaries
    val ownNotif =
      android.app.Notification.Builder(context, "test")
        .setContentTitle("Own")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .build()
    val msgNotif1 =
      android.app.Notification.Builder(context, "test")
        .setContentTitle("Msg 1")
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setNumber(2)
        .build()
    val ongoingNotif =
      android.app.Notification.Builder(context, "test")
        .setContentTitle("Ongoing")
        .setSmallIcon(android.R.drawable.ic_media_play)
        .setOngoing(true)
        .build()
    val summaryNotif =
      android.app.Notification.Builder(context, "test")
        .setContentTitle("Summary")
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setGroupSummary(true)
        .build()
    val sbns =
      arrayOf(
        android.service.notification.StatusBarNotification(
          context.packageName,
          context.packageName,
          1,
          null,
          0,
          0,
          0,
          ownNotif,
          android.os.Process.myUserHandle(),
          System.currentTimeMillis(),
        ),
        android.service.notification.StatusBarNotification(
          "com.example.chat",
          "com.example.chat",
          2,
          null,
          0,
          0,
          0,
          msgNotif1,
          android.os.Process.myUserHandle(),
          System.currentTimeMillis(),
        ).apply { /* groupKey null -> counted */ },
        android.service.notification.StatusBarNotification(
          "com.example.music",
          "com.example.music",
          3,
          null,
          0,
          0,
          0,
          ongoingNotif,
          android.os.Process.myUserHandle(),
          System.currentTimeMillis(),
        ),
        android.service.notification.StatusBarNotification(
          "com.example.chat",
          "com.example.chat",
          4,
          null,
          0,
          0,
          0,
          summaryNotif,
          android.os.Process.myUserHandle(),
          System.currentTimeMillis(),
        ),
      )
    val computed =
      com.example.notifications.computeNotificationBadgeCounts(sbns, context.packageName)
    org.junit.Assert.assertFalse(computed.containsKey(context.packageName))
    org.junit.Assert.assertFalse(computed.containsKey("com.example.music"))
    org.junit.Assert.assertEquals(3, computed["com.example.chat"])

    try {
      com.example.ui.components.AppNotificationBadgeStore.setBadgeCounts(
        mapOf("com.example.chat" to 4)
      )
      val repo = com.example.data.EdgeDockGraph.getRepository(context)
      kotlinx.coroutines.runBlocking {
        repo.ensureSeededIfEmpty()
        val firstPageId = repo.pagesFlow.first().first().page.id
        repo.addAppShortcut(
          pageId = firstPageId,
          app =
            com.example.model.InstalledAppInfo(
              packageName = "com.example.chat",
              activityName = "MainActivity",
              label = "Chat",
              iconBitmap = null,
            ),
        )
        val updated = repo.pagesFlow.first().first { it.page.id == firstPageId }.shortcuts
        val chatIdx = updated.indexOfFirst { it.targetPackage == "com.example.chat" }
        if (chatIdx > 0) {
          repo.moveShortcut(updated, chatIdx, 0)
        }
      }

      // Verify Notifications & Media settings section, notification badges toggle, and media controls
      composeTestRule.onNodeWithTag("nav_gesture").performClick()
      composeTestRule
        .onNodeWithTag("settings_hub_list")
        .performScrollToNode(hasTestTag("settings_nav_notifications_media"))
      composeTestRule.onNodeWithTag("settings_nav_notifications_media").performClick()

      composeTestRule.onNodeWithTag("notifications_media_access_button").assertIsDisplayed()
      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("notifications_badges_switch"))
      composeTestRule.onNodeWithTag("notifications_badges_switch").assertIsDisplayed()
      composeTestRule.onNodeWithTag("notification_access_prompt").assertDoesNotExist()

      composeTestRule.onNodeWithTag("notifications_badges_switch").performClick()
      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("grant_notification_access_button"))
      composeTestRule.onNodeWithTag("notification_access_prompt").assertIsDisplayed()
      composeTestRule.onNodeWithTag("grant_notification_access_button").assertIsDisplayed()

      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("media_controls_bar_switch"))
      composeTestRule.onNodeWithTag("media_controls_bar_switch").assertIsDisplayed()
      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("media_album_art_switch"))
      composeTestRule.onNodeWithTag("media_album_art_switch").assertIsDisplayed()
      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("media_waveform_switch"))
      composeTestRule.onNodeWithTag("media_waveform_switch").assertIsDisplayed()
      composeTestRule
        .onNodeWithTag("settings_subpage_list")
        .performScrollToNode(hasTestTag("media_open_quick_toggles_button"))
      composeTestRule.onNodeWithTag("media_open_quick_toggles_button").assertIsDisplayed()

      // Return to Grids and confirm live badge renders on the pinned app shortcut in the overlay
      composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
      composeTestRule.onNodeWithTag("nav_grids").performClick()
      composeTestRule.onNodeWithTag("slide_open_button").performClick()
      composeTestRule
        .onNode(
          hasTestTag("app_badge_com.example.chat") and
            hasAnyAncestor(hasTestTag("centered_grid_sidebar")),
          useUnmergedTree = true,
        )
        .assertIsDisplayed()
      composeTestRule
        .onNode(
          hasText("4") and hasAnyAncestor(hasTestTag("centered_grid_sidebar")),
          useUnmergedTree = true,
        )
        .assertIsDisplayed()
    } finally {
      com.example.ui.components.AppNotificationBadgeStore.clear()
    }
  }
}
