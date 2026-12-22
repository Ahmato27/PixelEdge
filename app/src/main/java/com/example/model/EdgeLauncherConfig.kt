package com.example.model

enum class EdgeSide(val label: String) {
  LEFT("Left Edge"),
  RIGHT("Right Edge"),
}

enum class HandleStyle(val label: String) {
  PIXEL_PILL("Pixel Pill"),
  GLOW_BAR("Glow Bar"),
  MINIMAL_LINE("Minimal Line"),
  HYPER_DROP("Black Drop"),
  HYPER_DROP_PURE("Solid Drop"),
  STEALTH("Invisible"),
}

enum class IconShapeStyle(val label: String) {
  CIRCLE("Circle"),
  SQUIRCLE("Squircle"),
  ROUNDED_SQUARE("Rounded"),
  TEARDROP("Leaf"),
}

enum class AppThemeMode(val label: String) {
  DYNAMIC("Dynamic"),
  PIXEL_DARK("Pixel Dark"),
  PIXEL_LIGHT("Pixel Light"),
}

enum class SidebarSurfaceStyle(val label: String, val subtitle: String) {
  LIQUID_GLASS("Liquid Glass", "Specular crystal refraction"),
  FROSTED_GLASS("Frosted", "Translucent glass capsule"),
  MATERIAL_TONAL("Tonal", "Material You soft tint"),
  OBSIDIAN_PILL("Obsidian", "Deep matte Pixel dark"),
  EXPRESSIVE_GRADIENT("Expressive", "Layered Pixel aura glow"),
}

enum class SidebarOpenAnimation(val label: String, val subtitle: String) {
  WATER_DROP("Water Drop", "Liquid droplet bloom & ripple"),
  BUBBLE_POP("Bubble Pop", "Buoyant staggered pop-in"),
  ELASTIC_GLIDE("Elastic Glide", "Silky Pixel spring slide"),
  FAN_BLOOM("Fan Bloom", "Sweep outward from thumb"),
  SOFT_FADE("Soft Fade", "Calm cross-fade with drift"),
  GENTLE_RISE("Gentle Rise", "Subtle upward settle in place"),
}

enum class SidebarLayoutStyle(val label: String, val subtitle: String) {
  CENTERED_GRID("Floating Rows", "2-column floating glass rows"),
  CENTERED_TILES("App Tiles", "Centered icons over labels"),
  CENTERED_BOARD("Framed Panel", "Unified glass board with cells"),
  CENTERED_ACCENT("Tinted Cards", "2-column cards with icon badge"),
}

enum class SidebarAccentPalette(
  val label: String,
  val primaryHex: Long,
  val tertiaryHex: Long,
  val containerHex: Long,
  val onContainerHex: Long,
) {
  DYNAMIC("Dynamic", 0xFFA8C7FA, 0xFFD7BAFB, 0xFF0842A0, 0xFFD3E3FD),
  PIXEL_BLUE("Pixel Blue", 0xFFA8C7FA, 0xFF7FD9C7, 0xFF173D7A, 0xFFD6E6FF),
  BAY_BLUE("Bay", 0xFF7FD9EE, 0xFF9EC5FF, 0xFF0F4455, 0xFFCBF3FF),
  HAZEL_SAGE("Hazel", 0xFF9BD9A8, 0xFF7FD9C7, 0xFF1C462A, 0xFFD2F5DA),
  PORCELAIN_ROSE("Rose", 0xFFFFB5C2, 0xFFD7BAFB, 0xFF5C2636, 0xFFFFD9E0),
  IRIS_VIOLET("Iris", 0xFFD0BCFF, 0xFFA8C7FA, 0xFF422C75, 0xFFEADDFF),
}

enum class StatusHeaderStyle(val label: String) {
  PILL("Pills"),
  BAR("Glass Bar"),
  MINIMAL("Minimal"),
}

enum class SearchWebEngine(val label: String, val queryUrlPrefix: String) {
  GOOGLE("Google", "https://www.google.com/search?q="),
  DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
  BRAVE("Brave", "https://search.brave.com/search?q="),
  PERPLEXITY("Perplexity", "https://www.perplexity.ai/search?q="),
  BING("Bing", "https://www.bing.com/search?q="),
}

data class EdgeLauncherConfig(
  val systemOverlayEnabled: Boolean = false,
  val edgeSide: EdgeSide = EdgeSide.RIGHT,
  val verticalPositionFraction: Float = 0.50f, // 0.15f..0.85f
  val handleHeightDp: Int = 148, // 88..230
  val handleOpacity: Float = 0.85f, // 0.1f..1.0f
  val handleStyle: HandleStyle = HandleStyle.PIXEL_PILL,
  val hapticFeedback: Boolean = true,
  val autoCloseOnLaunch: Boolean = true,
  val iconShape: IconShapeStyle = IconShapeStyle.CIRCLE,
  val showLabels: Boolean = true,
  val showAppNotificationBadges: Boolean = false,
  val themeMode: AppThemeMode = AppThemeMode.PIXEL_DARK,
  val sidebarSurfaceStyle: SidebarSurfaceStyle = SidebarSurfaceStyle.LIQUID_GLASS,
  val sidebarAccentPalette: SidebarAccentPalette = SidebarAccentPalette.PIXEL_BLUE,
  val sidebarOpenAnimation: SidebarOpenAnimation = SidebarOpenAnimation.WATER_DROP,
  val sidebarLayoutStyle: SidebarLayoutStyle = SidebarLayoutStyle.CENTERED_GRID,
  val showQuickSliders: Boolean = true,
  val triggerSensitivity: Float = 0.65f, // 0.15f (low/far swipe)..1.0f (high/short swipe)
  val overrideBackGesture: Boolean = true,
  val backdropDimIntensity: Float = 0.48f, // 0.0f..0.85f full-screen dim behind sidebar
  val backgroundBlurEnabled: Boolean = true,
  val backgroundBlurIntensity: Float = 0.65f, // 0.05f..1.0f independent background blur
  val separateLandscapePosition: Boolean = false,
  val landscapeEdgeSide: EdgeSide = EdgeSide.RIGHT,
  val landscapeVerticalPositionFraction: Float = 0.50f, // 0.15f..0.85f
  val landscapeHandleHeightDp: Int = 112, // 72..180 dp compact safe range for landscape
  val hideInLandscape: Boolean = false,
  val showQuickTogglesRow: Boolean = true,
  val showQuickToggleLabels: Boolean = true,
  val showMediaControlsBar: Boolean = true,
  val showMediaAlbumArt: Boolean = true,
  val showMediaWaveform: Boolean = true,
  val quickToggleActionIds: List<String> = DEFAULT_QUICK_TOGGLES,
  val showOverlayStatusHeader: Boolean = true,
  val statusShowDate: Boolean = false,
  val statusShowSeconds: Boolean = false,
  val statusShowNextEvent: Boolean = false,
  val statusExpandableWeekEvents: Boolean = true,
  val statusShowNetwork: Boolean = true,
  val statusNetworkShowLabel: Boolean = true,
  val statusShowBluetooth: Boolean = true,
  val statusShowRingerMode: Boolean = true,
  val statusShowDnd: Boolean = true,
  val statusShowBattery: Boolean = true,
  val statusHeaderStyle: StatusHeaderStyle = StatusHeaderStyle.PILL,
  val showOverlaySearchBar: Boolean = true,
  val showSearchSettingsShortcut: Boolean = true,
  val searchIncludeApps: Boolean = true,
  val searchIncludeShortcuts: Boolean = true,
  val searchIncludeSettings: Boolean = true,
  val searchIncludeContacts: Boolean = false,
  val searchIncludeWeb: Boolean = true,
  val searchIncludeCalculator: Boolean = true,
  val searchShowCategoryChips: Boolean = true,
  val searchAutoFocusOnOpen: Boolean = false,
  val searchWebEngine: SearchWebEngine = SearchWebEngine.GOOGLE,
) {
  companion object {
    const val MAX_QUICK_TOGGLES = 5
    val DEFAULT_QUICK_TOGGLES: List<String> =
      listOf(
        "action://flashlight",
        "action://internet_panel",
        "action://bluetooth",
        "action://sound_mode",
        "action://auto_rotate",
      )
  }

  /** Maps [triggerSensitivity] to the inward swipe distance in dp needed to trigger. */
  val triggerThresholdDp: Float
    get() = (52f - triggerSensitivity.coerceIn(0.15f, 1.0f) * 42f).coerceIn(10f, 46f)

  /** True when the collapsible brightness & volume controls bar should render in the overlay. */
  val shouldShowQuickControls: Boolean
    get() = showQuickSliders

  /** True when the sidebar trigger handle should be hidden for the current orientation. */
  fun isSidebarHiddenIn(isLandscape: Boolean): Boolean = isLandscape && hideInLandscape

  /** Screen edge active for the current orientation. */
  fun effectiveEdgeSide(isLandscape: Boolean): EdgeSide =
    if (isLandscape && separateLandscapePosition) landscapeEdgeSide else edgeSide

  /** Vertical center fraction (0.15..0.85) active for the current orientation. */
  fun effectiveVerticalPosition(isLandscape: Boolean): Float =
    (if (isLandscape && separateLandscapePosition) landscapeVerticalPositionFraction
      else verticalPositionFraction)
      .coerceIn(0.15f, 0.85f)

  /** Trigger height in dp active for the current orientation (gently capped in landscape). */
  fun effectiveHandleHeightDp(isLandscape: Boolean): Int =
    if (isLandscape && separateLandscapePosition) landscapeHandleHeightDp.coerceIn(72, 180)
    else if (isLandscape) handleHeightDp.coerceIn(72, 168)
    else handleHeightDp.coerceIn(88, 230)
}
