package com.example.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EdgeDockGraph
import com.example.model.AppThemeMode
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.GridPage
import com.example.model.GridPageWithShortcuts
import com.example.model.HandleStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutItem
import com.example.model.SidebarAccentPalette
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle
import com.example.model.SystemActionTemplate
import com.example.overlay.EdgeLauncherService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EdgeDockViewModel(application: Application) : AndroidViewModel(application) {
  val repository = EdgeDockGraph.getRepository(application)

  val config: StateFlow<EdgeLauncherConfig> =
    repository.configRepository.configFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = EdgeLauncherConfig(),
    )

  val pages: StateFlow<List<GridPageWithShortcuts>> =
    repository.pagesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _inAppDrawerOpen = MutableStateFlow(false)
  val inAppDrawerOpen: StateFlow<Boolean> = _inAppDrawerOpen.asStateFlow()

  private val _hasOverlayPermission =
    MutableStateFlow(Settings.canDrawOverlays(application))
  val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureSeededIfEmpty()
      _installedApps.value = repository.appsRepository.getInstalledLaunchableApps()
    }
  }

  fun refreshOverlayPermission() {
    val app = getApplication<Application>()
    val granted = Settings.canDrawOverlays(app)
    _hasOverlayPermission.value = granted
    if (granted && config.value.systemOverlayEnabled) {
      EdgeLauncherService.start(app)
    } else if (!granted && config.value.systemOverlayEnabled) {
      setSystemOverlayEnabled(false)
    }
  }

  fun setSystemOverlayEnabled(enabled: Boolean) {
    val app = getApplication<Application>()
    viewModelScope.launch {
      repository.configRepository.updateConfig { it.copy(systemOverlayEnabled = enabled) }
      if (enabled && Settings.canDrawOverlays(app)) {
        EdgeLauncherService.start(app)
      } else {
        EdgeLauncherService.stop(app)
      }
    }
  }

  fun setInAppDrawerOpen(open: Boolean) {
    _inAppDrawerOpen.value = open
  }

  fun launchShortcut(item: ShortcutItem) {
    val isInstant = repository.appsRepository.isInstantSystemAction(item)
    repository.appsRepository.launchShortcut(item)
    if (config.value.autoCloseOnLaunch && !isInstant) {
      _inAppDrawerOpen.value = false
    }
  }

  fun updateEdgeSide(side: EdgeSide) = updateConfig { it.copy(edgeSide = side) }
  fun updateVerticalPosition(fraction: Float) = updateConfig {
    it.copy(verticalPositionFraction = fraction.coerceIn(0.15f, 0.85f))
  }
  fun updateHandleHeight(dp: Int) = updateConfig { it.copy(handleHeightDp = dp.coerceIn(88, 230)) }
  fun updateHandleOpacity(alpha: Float) = updateConfig {
    it.copy(handleOpacity = alpha.coerceIn(0.1f, 1f))
  }
  fun updateHandleStyle(style: HandleStyle) = updateConfig { it.copy(handleStyle = style) }
  fun updateHapticFeedback(enabled: Boolean) = updateConfig { it.copy(hapticFeedback = enabled) }
  fun updateAutoClose(enabled: Boolean) = updateConfig { it.copy(autoCloseOnLaunch = enabled) }
  fun updateIconShape(shape: IconShapeStyle) = updateConfig { it.copy(iconShape = shape) }
  fun updateShowLabels(show: Boolean) = updateConfig { it.copy(showLabels = show) }
  fun updateShowAppNotificationBadges(enabled: Boolean) = updateConfig {
    it.copy(showAppNotificationBadges = enabled)
  }
  fun updateThemeMode(mode: AppThemeMode) = updateConfig { it.copy(themeMode = mode) }
  fun updateSidebarSurfaceStyle(style: SidebarSurfaceStyle) = updateConfig {
    it.copy(sidebarSurfaceStyle = style)
  }
  fun updateSidebarAccentPalette(palette: SidebarAccentPalette) = updateConfig {
    it.copy(sidebarAccentPalette = palette)
  }
  fun updateSidebarOpenAnimation(animation: SidebarOpenAnimation) = updateConfig {
    it.copy(sidebarOpenAnimation = animation)
  }
  fun updateSidebarLayoutStyle(layout: SidebarLayoutStyle) = updateConfig {
    it.copy(sidebarLayoutStyle = layout)
  }
  fun updateShowQuickSliders(enabled: Boolean) = updateConfig {
    it.copy(showQuickSliders = enabled)
  }
  fun updateTriggerSensitivity(sensitivity: Float) = updateConfig {
    it.copy(triggerSensitivity = sensitivity.coerceIn(0.15f, 1.0f))
  }
  fun updateOverrideBackGesture(enabled: Boolean) = updateConfig {
    it.copy(overrideBackGesture = enabled)
  }
  fun updateBackdropDimIntensity(intensity: Float) = updateConfig {
    it.copy(backdropDimIntensity = intensity.coerceIn(0.0f, 0.85f))
  }
  fun updateBackgroundBlurEnabled(enabled: Boolean) = updateConfig {
    it.copy(backgroundBlurEnabled = enabled)
  }
  fun updateBackgroundBlurIntensity(intensity: Float) = updateConfig {
    it.copy(backgroundBlurIntensity = intensity.coerceIn(0.05f, 1.0f))
  }
  fun updateSeparateLandscapePosition(enabled: Boolean) = updateConfig {
    it.copy(
      separateLandscapePosition = enabled,
      landscapeEdgeSide = if (enabled && !it.separateLandscapePosition) it.edgeSide else it.landscapeEdgeSide,
      landscapeVerticalPositionFraction =
        if (enabled && !it.separateLandscapePosition) it.verticalPositionFraction
        else it.landscapeVerticalPositionFraction,
    )
  }
  fun updateLandscapeEdgeSide(side: EdgeSide) = updateConfig {
    it.copy(landscapeEdgeSide = side)
  }
  fun updateLandscapeVerticalPosition(fraction: Float) = updateConfig {
    it.copy(landscapeVerticalPositionFraction = fraction.coerceIn(0.15f, 0.85f))
  }
  fun updateLandscapeHandleHeight(dp: Int) = updateConfig {
    it.copy(landscapeHandleHeightDp = dp.coerceIn(72, 180))
  }
  fun updateHideInLandscape(enabled: Boolean) = updateConfig {
    it.copy(hideInLandscape = enabled)
  }
  fun updateShowQuickTogglesRow(enabled: Boolean) = updateConfig {
    it.copy(showQuickTogglesRow = enabled)
  }
  fun updateShowQuickToggleLabels(enabled: Boolean) = updateConfig {
    it.copy(showQuickToggleLabels = enabled)
  }
  fun updateShowMediaControlsBar(enabled: Boolean) = updateConfig {
    it.copy(showMediaControlsBar = enabled)
  }
  fun updateShowMediaAlbumArt(enabled: Boolean) = updateConfig {
    it.copy(showMediaAlbumArt = enabled)
  }
  fun updateShowMediaWaveform(enabled: Boolean) = updateConfig {
    it.copy(showMediaWaveform = enabled)
  }
  fun updateQuickToggleActionIds(ids: List<String>) = updateConfig {
    it.copy(
      quickToggleActionIds = ids.distinct().take(EdgeLauncherConfig.MAX_QUICK_TOGGLES)
    )
  }
  fun updateShowOverlayStatusHeader(enabled: Boolean) = updateConfig {
    it.copy(showOverlayStatusHeader = enabled)
  }
  fun updateStatusShowDate(enabled: Boolean) = updateConfig {
    it.copy(statusShowDate = enabled)
  }
  fun updateStatusShowNextEvent(enabled: Boolean) = updateConfig {
    it.copy(statusShowNextEvent = enabled)
  }
  fun updateStatusExpandableWeekEvents(enabled: Boolean) = updateConfig {
    it.copy(statusExpandableWeekEvents = enabled)
  }
  fun updateStatusShowNetwork(enabled: Boolean) = updateConfig {
    it.copy(statusShowNetwork = enabled)
  }
  fun updateStatusNetworkShowLabel(enabled: Boolean) = updateConfig {
    it.copy(statusNetworkShowLabel = enabled)
  }
  fun updateStatusShowSeconds(enabled: Boolean) = updateConfig {
    it.copy(statusShowSeconds = enabled)
  }
  fun updateStatusShowBluetooth(enabled: Boolean) = updateConfig {
    it.copy(statusShowBluetooth = enabled)
  }
  fun updateStatusShowRingerMode(enabled: Boolean) = updateConfig {
    it.copy(statusShowRingerMode = enabled)
  }
  fun updateStatusShowDnd(enabled: Boolean) = updateConfig {
    it.copy(statusShowDnd = enabled)
  }
  fun updateStatusShowBattery(enabled: Boolean) = updateConfig {
    it.copy(statusShowBattery = enabled)
  }
  fun updateStatusHeaderStyle(style: com.example.model.StatusHeaderStyle) = updateConfig {
    it.copy(statusHeaderStyle = style)
  }
  fun updateShowOverlaySearchBar(enabled: Boolean) = updateConfig {
    it.copy(showOverlaySearchBar = enabled)
  }
  fun updateShowSearchSettingsShortcut(enabled: Boolean) = updateConfig {
    it.copy(showSearchSettingsShortcut = enabled)
  }
  fun updateSearchIncludeApps(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeApps = enabled)
  }
  fun updateSearchIncludeShortcuts(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeShortcuts = enabled)
  }
  fun updateSearchIncludeSettings(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeSettings = enabled)
  }
  fun updateSearchIncludeContacts(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeContacts = enabled)
  }
  fun updateSearchIncludeWeb(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeWeb = enabled)
  }
  fun updateSearchIncludeCalculator(enabled: Boolean) = updateConfig {
    it.copy(searchIncludeCalculator = enabled)
  }
  fun updateSearchShowCategoryChips(enabled: Boolean) = updateConfig {
    it.copy(searchShowCategoryChips = enabled)
  }
  fun updateSearchAutoFocusOnOpen(enabled: Boolean) = updateConfig {
    it.copy(searchAutoFocusOnOpen = enabled)
  }
  fun updateSearchWebEngine(engine: com.example.model.SearchWebEngine) = updateConfig {
    it.copy(searchWebEngine = engine)
  }

  private fun updateConfig(transform: (EdgeLauncherConfig) -> EdgeLauncherConfig) {
    viewModelScope.launch { repository.configRepository.updateConfig(transform) }
  }

  fun addPage(title: String, iconKey: String) {
    viewModelScope.launch { repository.addPage(title, iconKey, pages.value.size) }
  }

  fun renamePage(page: GridPage, newTitle: String) {
    viewModelScope.launch { repository.renamePage(page, newTitle) }
  }

  fun deletePage(pageId: Long) {
    viewModelScope.launch { repository.deletePage(pageId) }
  }

  fun addAppShortcut(pageId: Long, app: InstalledAppInfo) {
    viewModelScope.launch { repository.addAppShortcut(pageId, app) }
  }

  fun addSystemActionShortcut(pageId: Long, action: SystemActionTemplate) {
    viewModelScope.launch {
      repository.addSystemActionShortcut(
        pageId = pageId,
        actionId = action.actionId,
        label = action.label,
        iconKey = action.defaultIconKey,
        bgHex = action.defaultBgHex,
        tintHex = action.defaultTintHex,
      )
    }
  }

  fun addWebShortcut(pageId: Long, title: String, url: String) {
    viewModelScope.launch { repository.addWebShortcut(pageId, title, url) }
  }

  fun updateShortcut(item: ShortcutItem) {
    viewModelScope.launch { repository.updateShortcut(item) }
  }

  fun deleteShortcut(shortcutId: Long) {
    viewModelScope.launch { repository.deleteShortcut(shortcutId) }
  }

  fun moveShortcut(shortcuts: List<ShortcutItem>, fromIndex: Int, toIndex: Int) {
    viewModelScope.launch { repository.moveShortcut(shortcuts, fromIndex, toIndex) }
  }
}
