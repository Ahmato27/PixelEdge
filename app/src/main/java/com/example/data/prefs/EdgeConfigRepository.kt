package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.HandleStyle
import com.example.model.IconShapeStyle
import com.example.model.SearchWebEngine
import com.example.model.SidebarAccentPalette
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle
import com.example.model.StatusHeaderStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.edgeConfigDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "edge_launcher_config")

class EdgeConfigRepository(private val context: Context) {

  private object Keys {
    val SYSTEM_OVERLAY_ENABLED = booleanPreferencesKey("system_overlay_enabled")
    val EDGE_SIDE = stringPreferencesKey("edge_side")
    val VERTICAL_POSITION = floatPreferencesKey("vertical_position")
    val HANDLE_HEIGHT_DP = intPreferencesKey("handle_height_dp")
    val HANDLE_OPACITY = floatPreferencesKey("handle_opacity")
    val HANDLE_STYLE = stringPreferencesKey("handle_style")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val AUTO_CLOSE_ON_LAUNCH = booleanPreferencesKey("auto_close_on_launch")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val SHOW_LABELS = booleanPreferencesKey("show_labels")
    val SHOW_APP_NOTIFICATION_BADGES = booleanPreferencesKey("show_app_notification_badges")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val SIDEBAR_SURFACE_STYLE = stringPreferencesKey("sidebar_surface_style")
    val SIDEBAR_ACCENT_PALETTE = stringPreferencesKey("sidebar_accent_palette")
    val SIDEBAR_OPEN_ANIMATION = stringPreferencesKey("sidebar_open_animation")
    val SIDEBAR_LAYOUT_STYLE = stringPreferencesKey("sidebar_layout_style")
    val SHOW_QUICK_SLIDERS = booleanPreferencesKey("show_quick_sliders")
    val TRIGGER_SENSITIVITY = floatPreferencesKey("trigger_sensitivity")
    val OVERRIDE_BACK_GESTURE = booleanPreferencesKey("override_back_gesture")
    val BACKDROP_DIM_INTENSITY = floatPreferencesKey("backdrop_dim_intensity")
    val BACKGROUND_BLUR_ENABLED = booleanPreferencesKey("background_blur_enabled")
    val BACKGROUND_BLUR_INTENSITY = floatPreferencesKey("background_blur_intensity")
    val SEPARATE_LANDSCAPE_POSITION = booleanPreferencesKey("separate_landscape_position")
    val LANDSCAPE_EDGE_SIDE = stringPreferencesKey("landscape_edge_side")
    val LANDSCAPE_VERTICAL_POSITION = floatPreferencesKey("landscape_vertical_position")
    val LANDSCAPE_HANDLE_HEIGHT_DP = intPreferencesKey("landscape_handle_height_dp")
    val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
    val SHOW_QUICK_TOGGLES_ROW = booleanPreferencesKey("show_quick_toggles_row")
    val SHOW_QUICK_TOGGLE_LABELS = booleanPreferencesKey("show_quick_toggle_labels")
    val SHOW_MEDIA_CONTROLS_BAR = booleanPreferencesKey("show_media_controls_bar")
    val SHOW_MEDIA_ALBUM_ART = booleanPreferencesKey("show_media_album_art")
    val SHOW_MEDIA_WAVEFORM = booleanPreferencesKey("show_media_waveform")
    val QUICK_TOGGLE_ACTION_IDS = stringPreferencesKey("quick_toggle_action_ids")
    val SHOW_OVERLAY_STATUS_HEADER = booleanPreferencesKey("show_overlay_status_header")
    val STATUS_SHOW_DATE = booleanPreferencesKey("status_show_date")
    val STATUS_SHOW_NETWORK = booleanPreferencesKey("status_show_network")
    val STATUS_NETWORK_SHOW_LABEL = booleanPreferencesKey("status_network_show_label")
    val STATUS_SHOW_SECONDS = booleanPreferencesKey("status_show_seconds")
    val STATUS_SHOW_NEXT_EVENT = booleanPreferencesKey("status_show_next_event")
    val STATUS_EXPANDABLE_WEEK_EVENTS = booleanPreferencesKey("status_expandable_week_events")
    val STATUS_SHOW_BLUETOOTH = booleanPreferencesKey("status_show_bluetooth")
    val STATUS_SHOW_RINGER_MODE = booleanPreferencesKey("status_show_ringer_mode")
    val STATUS_SHOW_DND = booleanPreferencesKey("status_show_dnd")
    val STATUS_SHOW_BATTERY = booleanPreferencesKey("status_show_battery")
    val STATUS_HEADER_STYLE = stringPreferencesKey("status_header_style")
    val SHOW_OVERLAY_SEARCH_BAR = booleanPreferencesKey("show_overlay_search_bar")
    val SHOW_SEARCH_SETTINGS_SHORTCUT = booleanPreferencesKey("show_search_settings_shortcut")
    val SEARCH_INCLUDE_APPS = booleanPreferencesKey("search_include_apps")
    val SEARCH_INCLUDE_SHORTCUTS = booleanPreferencesKey("search_include_shortcuts")
    val SEARCH_INCLUDE_SETTINGS = booleanPreferencesKey("search_include_settings")
    val SEARCH_INCLUDE_CONTACTS = booleanPreferencesKey("search_include_contacts")
    val SEARCH_INCLUDE_WEB = booleanPreferencesKey("search_include_web")
    val SEARCH_INCLUDE_CALCULATOR = booleanPreferencesKey("search_include_calculator")
    val SEARCH_SHOW_CATEGORY_CHIPS = booleanPreferencesKey("search_show_category_chips")
    val SEARCH_AUTO_FOCUS_ON_OPEN = booleanPreferencesKey("search_auto_focus_on_open")
    val SEARCH_WEB_ENGINE = stringPreferencesKey("search_web_engine")
  }

  private fun readConfig(prefs: Preferences): EdgeLauncherConfig {
    return EdgeLauncherConfig(
      systemOverlayEnabled = prefs[Keys.SYSTEM_OVERLAY_ENABLED] ?: false,
      edgeSide =
        prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() }
          ?: EdgeSide.RIGHT,
      verticalPositionFraction = (prefs[Keys.VERTICAL_POSITION] ?: 0.50f).coerceIn(0.15f, 0.85f),
      handleHeightDp = (prefs[Keys.HANDLE_HEIGHT_DP] ?: 148).coerceIn(88, 230),
      handleOpacity = (prefs[Keys.HANDLE_OPACITY] ?: 0.85f).coerceIn(0.1f, 1f),
      handleStyle =
        prefs[Keys.HANDLE_STYLE]?.let { runCatching { HandleStyle.valueOf(it) }.getOrNull() }
          ?: HandleStyle.PIXEL_PILL,
      hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
      autoCloseOnLaunch = prefs[Keys.AUTO_CLOSE_ON_LAUNCH] ?: true,
      iconShape =
        prefs[Keys.ICON_SHAPE]?.let { runCatching { IconShapeStyle.valueOf(it) }.getOrNull() }
          ?: IconShapeStyle.CIRCLE,
      showLabels = prefs[Keys.SHOW_LABELS] ?: true,
      showAppNotificationBadges = prefs[Keys.SHOW_APP_NOTIFICATION_BADGES] ?: false,
      themeMode =
        prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
          ?: AppThemeMode.PIXEL_DARK,
      sidebarSurfaceStyle =
        prefs[Keys.SIDEBAR_SURFACE_STYLE]?.let {
          runCatching { SidebarSurfaceStyle.valueOf(it) }.getOrNull()
        } ?: SidebarSurfaceStyle.LIQUID_GLASS,
      sidebarAccentPalette =
        prefs[Keys.SIDEBAR_ACCENT_PALETTE]?.let {
          runCatching { SidebarAccentPalette.valueOf(it) }.getOrNull()
        } ?: SidebarAccentPalette.PIXEL_BLUE,
      sidebarOpenAnimation =
        prefs[Keys.SIDEBAR_OPEN_ANIMATION]?.let {
          runCatching { SidebarOpenAnimation.valueOf(it) }.getOrNull()
        } ?: SidebarOpenAnimation.WATER_DROP,
      sidebarLayoutStyle =
        prefs[Keys.SIDEBAR_LAYOUT_STYLE]?.let {
          runCatching { SidebarLayoutStyle.valueOf(it) }.getOrNull()
        } ?: SidebarLayoutStyle.CENTERED_GRID,
      showQuickSliders = prefs[Keys.SHOW_QUICK_SLIDERS] ?: true,
      triggerSensitivity = (prefs[Keys.TRIGGER_SENSITIVITY] ?: 0.65f).coerceIn(0.15f, 1.0f),
      overrideBackGesture = prefs[Keys.OVERRIDE_BACK_GESTURE] ?: true,
      backdropDimIntensity = (prefs[Keys.BACKDROP_DIM_INTENSITY] ?: 0.48f).coerceIn(0.0f, 0.85f),
      backgroundBlurEnabled = prefs[Keys.BACKGROUND_BLUR_ENABLED] ?: true,
      backgroundBlurIntensity =
        (prefs[Keys.BACKGROUND_BLUR_INTENSITY] ?: 0.65f).coerceIn(0.05f, 1.0f),
      separateLandscapePosition = prefs[Keys.SEPARATE_LANDSCAPE_POSITION] ?: false,
      landscapeEdgeSide =
        prefs[Keys.LANDSCAPE_EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() }
          ?: (prefs[Keys.EDGE_SIDE]?.let { runCatching { EdgeSide.valueOf(it) }.getOrNull() }
            ?: EdgeSide.RIGHT),
      landscapeVerticalPositionFraction =
        (prefs[Keys.LANDSCAPE_VERTICAL_POSITION] ?: 0.50f).coerceIn(0.15f, 0.85f),
      landscapeHandleHeightDp = (prefs[Keys.LANDSCAPE_HANDLE_HEIGHT_DP] ?: 112).coerceIn(72, 180),
      hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: false,
      showQuickTogglesRow = prefs[Keys.SHOW_QUICK_TOGGLES_ROW] ?: true,
      showQuickToggleLabels = prefs[Keys.SHOW_QUICK_TOGGLE_LABELS] ?: true,
      showMediaControlsBar = prefs[Keys.SHOW_MEDIA_CONTROLS_BAR] ?: true,
      showMediaAlbumArt = prefs[Keys.SHOW_MEDIA_ALBUM_ART] ?: true,
      showMediaWaveform = prefs[Keys.SHOW_MEDIA_WAVEFORM] ?: true,
      quickToggleActionIds =
        prefs[Keys.QUICK_TOGGLE_ACTION_IDS]
          ?.split(",")
          ?.map { it.trim() }
          ?.filter { it.isNotEmpty() }
          ?.distinct()
          ?.take(EdgeLauncherConfig.MAX_QUICK_TOGGLES)
          ?: EdgeLauncherConfig.DEFAULT_QUICK_TOGGLES,
      showOverlayStatusHeader = prefs[Keys.SHOW_OVERLAY_STATUS_HEADER] ?: true,
      statusShowDate = prefs[Keys.STATUS_SHOW_DATE] ?: false,
      statusShowNetwork = prefs[Keys.STATUS_SHOW_NETWORK] ?: true,
      statusNetworkShowLabel = prefs[Keys.STATUS_NETWORK_SHOW_LABEL] ?: true,
      statusShowSeconds = prefs[Keys.STATUS_SHOW_SECONDS] ?: false,
      statusShowNextEvent = prefs[Keys.STATUS_SHOW_NEXT_EVENT] ?: false,
      statusExpandableWeekEvents = prefs[Keys.STATUS_EXPANDABLE_WEEK_EVENTS] ?: true,
      statusShowBluetooth = prefs[Keys.STATUS_SHOW_BLUETOOTH] ?: true,
      statusShowRingerMode = prefs[Keys.STATUS_SHOW_RINGER_MODE] ?: true,
      statusShowDnd = prefs[Keys.STATUS_SHOW_DND] ?: true,
      statusShowBattery = prefs[Keys.STATUS_SHOW_BATTERY] ?: true,
      statusHeaderStyle =
        prefs[Keys.STATUS_HEADER_STYLE]?.let {
          runCatching { StatusHeaderStyle.valueOf(it) }.getOrNull()
        } ?: StatusHeaderStyle.PILL,
      showOverlaySearchBar = prefs[Keys.SHOW_OVERLAY_SEARCH_BAR] ?: true,
      showSearchSettingsShortcut = prefs[Keys.SHOW_SEARCH_SETTINGS_SHORTCUT] ?: true,
      searchIncludeApps = prefs[Keys.SEARCH_INCLUDE_APPS] ?: true,
      searchIncludeShortcuts = prefs[Keys.SEARCH_INCLUDE_SHORTCUTS] ?: true,
      searchIncludeSettings = prefs[Keys.SEARCH_INCLUDE_SETTINGS] ?: true,
      searchIncludeContacts = prefs[Keys.SEARCH_INCLUDE_CONTACTS] ?: false,
      searchIncludeWeb = prefs[Keys.SEARCH_INCLUDE_WEB] ?: true,
      searchIncludeCalculator = prefs[Keys.SEARCH_INCLUDE_CALCULATOR] ?: true,
      searchShowCategoryChips = prefs[Keys.SEARCH_SHOW_CATEGORY_CHIPS] ?: true,
      searchAutoFocusOnOpen = prefs[Keys.SEARCH_AUTO_FOCUS_ON_OPEN] ?: false,
      searchWebEngine =
        prefs[Keys.SEARCH_WEB_ENGINE]?.let {
          runCatching { SearchWebEngine.valueOf(it) }.getOrNull()
        } ?: SearchWebEngine.GOOGLE,
    )
  }

  val configFlow: Flow<EdgeLauncherConfig> =
    context.edgeConfigDataStore.data.map { prefs -> readConfig(prefs) }

  suspend fun updateConfig(transform: (EdgeLauncherConfig) -> EdgeLauncherConfig) {
    context.edgeConfigDataStore.edit { prefs ->
      val updated = transform(readConfig(prefs))
      prefs[Keys.SYSTEM_OVERLAY_ENABLED] = updated.systemOverlayEnabled
      prefs[Keys.EDGE_SIDE] = updated.edgeSide.name
      prefs[Keys.VERTICAL_POSITION] = updated.verticalPositionFraction
      prefs[Keys.HANDLE_HEIGHT_DP] = updated.handleHeightDp
      prefs[Keys.HANDLE_OPACITY] = updated.handleOpacity
      prefs[Keys.HANDLE_STYLE] = updated.handleStyle.name
      prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedback
      prefs[Keys.AUTO_CLOSE_ON_LAUNCH] = updated.autoCloseOnLaunch
      prefs[Keys.ICON_SHAPE] = updated.iconShape.name
      prefs[Keys.SHOW_LABELS] = updated.showLabels
      prefs[Keys.SHOW_APP_NOTIFICATION_BADGES] = updated.showAppNotificationBadges
      prefs[Keys.THEME_MODE] = updated.themeMode.name
      prefs[Keys.SIDEBAR_SURFACE_STYLE] = updated.sidebarSurfaceStyle.name
      prefs[Keys.SIDEBAR_ACCENT_PALETTE] = updated.sidebarAccentPalette.name
      prefs[Keys.SIDEBAR_OPEN_ANIMATION] = updated.sidebarOpenAnimation.name
      prefs[Keys.SIDEBAR_LAYOUT_STYLE] = updated.sidebarLayoutStyle.name
      prefs[Keys.SHOW_QUICK_SLIDERS] = updated.showQuickSliders
      prefs[Keys.TRIGGER_SENSITIVITY] = updated.triggerSensitivity
      prefs[Keys.OVERRIDE_BACK_GESTURE] = updated.overrideBackGesture
      prefs[Keys.BACKDROP_DIM_INTENSITY] = updated.backdropDimIntensity
      prefs[Keys.BACKGROUND_BLUR_ENABLED] = updated.backgroundBlurEnabled
      prefs[Keys.BACKGROUND_BLUR_INTENSITY] = updated.backgroundBlurIntensity
      prefs[Keys.SEPARATE_LANDSCAPE_POSITION] = updated.separateLandscapePosition
      prefs[Keys.LANDSCAPE_EDGE_SIDE] = updated.landscapeEdgeSide.name
      prefs[Keys.LANDSCAPE_VERTICAL_POSITION] = updated.landscapeVerticalPositionFraction
      prefs[Keys.LANDSCAPE_HANDLE_HEIGHT_DP] = updated.landscapeHandleHeightDp
      prefs[Keys.HIDE_IN_LANDSCAPE] = updated.hideInLandscape
      prefs[Keys.SHOW_QUICK_TOGGLES_ROW] = updated.showQuickTogglesRow
      prefs[Keys.SHOW_QUICK_TOGGLE_LABELS] = updated.showQuickToggleLabels
      prefs[Keys.SHOW_MEDIA_CONTROLS_BAR] = updated.showMediaControlsBar
      prefs[Keys.SHOW_MEDIA_ALBUM_ART] = updated.showMediaAlbumArt
      prefs[Keys.SHOW_MEDIA_WAVEFORM] = updated.showMediaWaveform
      prefs[Keys.QUICK_TOGGLE_ACTION_IDS] =
        updated.quickToggleActionIds
          .distinct()
          .take(EdgeLauncherConfig.MAX_QUICK_TOGGLES)
          .joinToString(",")
      prefs[Keys.SHOW_OVERLAY_STATUS_HEADER] = updated.showOverlayStatusHeader
      prefs[Keys.STATUS_SHOW_DATE] = updated.statusShowDate
      prefs[Keys.STATUS_SHOW_NETWORK] = updated.statusShowNetwork
      prefs[Keys.STATUS_NETWORK_SHOW_LABEL] = updated.statusNetworkShowLabel
      prefs[Keys.STATUS_SHOW_SECONDS] = updated.statusShowSeconds
      prefs[Keys.STATUS_SHOW_NEXT_EVENT] = updated.statusShowNextEvent
      prefs[Keys.STATUS_EXPANDABLE_WEEK_EVENTS] = updated.statusExpandableWeekEvents
      prefs[Keys.STATUS_SHOW_BLUETOOTH] = updated.statusShowBluetooth
      prefs[Keys.STATUS_SHOW_RINGER_MODE] = updated.statusShowRingerMode
      prefs[Keys.STATUS_SHOW_DND] = updated.statusShowDnd
      prefs[Keys.STATUS_SHOW_BATTERY] = updated.statusShowBattery
      prefs[Keys.STATUS_HEADER_STYLE] = updated.statusHeaderStyle.name
      prefs[Keys.SHOW_OVERLAY_SEARCH_BAR] = updated.showOverlaySearchBar
      prefs[Keys.SHOW_SEARCH_SETTINGS_SHORTCUT] = updated.showSearchSettingsShortcut
      prefs[Keys.SEARCH_INCLUDE_APPS] = updated.searchIncludeApps
      prefs[Keys.SEARCH_INCLUDE_SHORTCUTS] = updated.searchIncludeShortcuts
      prefs[Keys.SEARCH_INCLUDE_SETTINGS] = updated.searchIncludeSettings
      prefs[Keys.SEARCH_INCLUDE_CONTACTS] = updated.searchIncludeContacts
      prefs[Keys.SEARCH_INCLUDE_WEB] = updated.searchIncludeWeb
      prefs[Keys.SEARCH_INCLUDE_CALCULATOR] = updated.searchIncludeCalculator
      prefs[Keys.SEARCH_SHOW_CATEGORY_CHIPS] = updated.searchShowCategoryChips
      prefs[Keys.SEARCH_AUTO_FOCUS_ON_OPEN] = updated.searchAutoFocusOnOpen
      prefs[Keys.SEARCH_WEB_ENGINE] = updated.searchWebEngine.name
    }
  }
}
