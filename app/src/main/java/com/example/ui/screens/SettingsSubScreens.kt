package com.example.ui.screens

import android.Manifest
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AppThemeMode
import com.example.model.EdgeLauncherConfig
import com.example.model.EdgeSide
import com.example.model.HandleStyle
import com.example.notifications.NotificationListenerState
import com.example.model.IconShapeStyle
import com.example.model.SidebarAccentPalette
import com.example.model.SidebarLayoutStyle
import com.example.model.SidebarOpenAnimation
import com.example.model.SidebarSurfaceStyle
import com.example.model.StatusHeaderStyle
import com.example.ui.components.applyAdaptiveBrightness
import com.example.ui.components.hasCalendarPermission
import com.example.ui.components.openWriteSettingsPermission
import com.example.ui.components.readAdaptiveBrightnessEnabled
import com.example.ui.components.readSystemBrightnessFraction
import com.example.ui.components.resolveSidebarAccent
import com.example.ui.components.restoreManualBrightness
import com.example.ui.components.saveLastManualBrightness
import kotlin.math.roundToInt

@Composable
fun AppearanceSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateSidebarLayoutStyle: (SidebarLayoutStyle) -> Unit,
  onUpdateSidebarSurfaceStyle: (SidebarSurfaceStyle) -> Unit,
  onUpdateSidebarAccentPalette: (SidebarAccentPalette) -> Unit,
  onUpdateIconShape: (IconShapeStyle) -> Unit,
  onUpdateThemeMode: (AppThemeMode) -> Unit,
  onUpdateShowLabels: (Boolean) -> Unit,
  onUpdateShowQuickToggleLabels: (Boolean) -> Unit,
  onUpdateBackdropDimIntensity: (Float) -> Unit,
  onUpdateBackgroundBlurEnabled: (Boolean) -> Unit,
  onUpdateBackgroundBlurIntensity: (Float) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)

  SettingsSubPageScaffold(
    title = "Appearance",
    subtitle = "Layout, glass material, palette & backdrop",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Center Grid Look",
          description = "Pick a visual style for your 2-column centered app grid.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SidebarLayoutStyle.entries.chunked(2).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { layout ->
                val selected = config.sidebarLayoutStyle == layout
                Surface(
                  onClick = { onUpdateSidebarLayoutStyle(layout) },
                  shape = RoundedCornerShape(18.dp),
                  color =
                    if (selected) accentContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                  modifier =
                    Modifier.weight(1f)
                      .border(
                        width = if (selected) 1.5.dp else 0.75.dp,
                        color =
                          if (selected) accentPrimary
                          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp),
                      )
                      .testTag("layout_${layout.name.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    LayoutSilhouetteIcon(layout, accentPrimary, selected)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = layout.label,
                        style = MaterialTheme.typography.labelLarge,
                        color =
                          if (selected) MaterialTheme.colorScheme.onSurface
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = layout.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
              repeat(2 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "Surface Preset",
          description = "Controls the overlay backdrop material and sheen.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SidebarSurfaceStyle.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { style ->
                val selected = config.sidebarSurfaceStyle == style
                Surface(
                  onClick = { onUpdateSidebarSurfaceStyle(style) },
                  shape = RoundedCornerShape(18.dp),
                  color =
                    if (selected) accentContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                  modifier =
                    Modifier.weight(1f)
                      .border(
                        width = if (selected) 1.5.dp else 0.75.dp,
                        color =
                          if (selected) accentPrimary
                          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp),
                      )
                      .testTag("surface_${style.name.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    SurfaceStyleSwatch(style, accentPrimary, accentTertiary, accentContainer)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
              repeat(2 - pair.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "Accent Palette",
          description = "Highlight tint used for active pills, sliders, and handles.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SidebarAccentPalette.entries.chunked(3).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { palette ->
                val selected = config.sidebarAccentPalette == palette
                Surface(
                  onClick = { onUpdateSidebarAccentPalette(palette) },
                  shape = RoundedCornerShape(18.dp),
                  color =
                    if (selected) accentContainer.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                  modifier =
                    Modifier.weight(1f)
                      .height(52.dp)
                      .border(
                        width = if (selected) 1.5.dp else 0.75.dp,
                        color =
                          if (selected) accentPrimary
                          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(18.dp),
                      ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Box(
                      modifier =
                        Modifier.size(22.dp)
                          .clip(CircleShape)
                          .background(
                            Brush.linearGradient(
                              listOf(Color(palette.primaryHex), Color(palette.tertiaryHex))
                            )
                          )
                          .border(
                            width = if (selected) 1.5.dp else 0.75.dp,
                            color =
                              if (selected) Color.White.copy(alpha = 0.9f)
                              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = CircleShape,
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (selected) {
                        Icon(
                          Icons.Rounded.Check,
                          contentDescription = palette.label,
                          tint = Color(0xFF0D1118),
                          modifier = Modifier.size(13.dp),
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = palette.label,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                      color =
                        if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "Bubble Icon Shape",
          description = "Directly shapes app and shortcut icons without adding an outline mask.",
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconShapeStyle.entries.forEach { shapeStyle ->
            val selected = config.iconShape == shapeStyle
            Surface(
              onClick = { onUpdateIconShape(shapeStyle) },
              shape = RoundedCornerShape(18.dp),
              color =
                if (selected) accentContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
              modifier =
                Modifier.weight(1f)
                  .border(
                    width = if (selected) 1.5.dp else 0.75.dp,
                    color =
                      if (selected) accentPrimary
                      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(18.dp),
                  ),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  modifier =
                    Modifier.size(22.dp)
                      .clip(com.example.ui.theme.iconShapeForStyle(shapeStyle))
                      .background(
                        if (selected) accentPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                      )
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                  text = shapeStyle.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "App Appearance",
          description = "Switches PixelEdge screens between Dynamic, Pixel Dark, or Light.",
        )
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
              .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          AppThemeMode.entries.forEach { mode ->
            val selected = config.themeMode == mode
            Surface(
              onClick = { onUpdateThemeMode(mode) },
              shape = CircleShape,
              color = if (selected) accentContainer else Color.Transparent,
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Show Bubble Labels",
            description = "Display compact app names beneath icons in centered grid views.",
            checked = config.showLabels,
            onCheckedChange = onUpdateShowLabels,
          )
          GroupDivider()
          ExpressiveToggleRow(
            title = "Show Quick Toggle Labels",
            description = "Display compact names under icons in the bottom quick settings bar.",
            checked = config.showQuickToggleLabels,
            onCheckedChange = onUpdateShowQuickToggleLabels,
            testTag = "appearance_quick_toggle_labels_switch",
          )
          GroupDivider()
          ExpressiveSlider(
            label = "Backdrop Dim Intensity",
            description = "Adjusts full-screen dimming while the overlay is open.",
            valueText = "${(config.backdropDimIntensity * 100).roundToInt()}%",
            value = config.backdropDimIntensity,
            valueRange = 0.0f..0.85f,
            accent = accentPrimary,
            onValueChange = onUpdateBackdropDimIntensity,
            testTag = "backdrop_dim_slider",
          )
          GroupDivider()
          ExpressiveToggleRow(
            title = "Blurred Background",
            description =
              "Applies background blur behind the overlay independently across all surface themes.",
            checked = config.backgroundBlurEnabled,
            onCheckedChange = onUpdateBackgroundBlurEnabled,
            testTag = "background_blur_switch",
          )
          AnimatedVisibility(visible = config.backgroundBlurEnabled) {
            Column {
              GroupDivider()
              ExpressiveSlider(
                label = "Blur Intensity",
                description = "Controls background blur strength independently from backdrop dim.",
                valueText = "${(config.backgroundBlurIntensity * 100).roundToInt()}%",
                value = config.backgroundBlurIntensity,
                valueRange = 0.05f..1.0f,
                accent = accentPrimary,
                onValueChange = onUpdateBackgroundBlurIntensity,
                testTag = "background_blur_slider",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun StatusBarSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateShowOverlayStatusHeader: (Boolean) -> Unit,
  onUpdateStatusShowDate: (Boolean) -> Unit,
  onUpdateStatusShowSeconds: (Boolean) -> Unit,
  onUpdateStatusShowNextEvent: (Boolean) -> Unit,
  onUpdateStatusExpandableWeekEvents: (Boolean) -> Unit,
  onUpdateStatusShowNetwork: (Boolean) -> Unit,
  onUpdateStatusNetworkShowLabel: (Boolean) -> Unit,
  onUpdateStatusShowBluetooth: (Boolean) -> Unit,
  onUpdateStatusShowRingerMode: (Boolean) -> Unit,
  onUpdateStatusShowDnd: (Boolean) -> Unit,
  onUpdateStatusShowBattery: (Boolean) -> Unit,
  onUpdateStatusHeaderStyle: (StatusHeaderStyle) -> Unit,
  onUpdateShowQuickSliders: (Boolean) -> Unit,
  onUpdateShowMediaControls: (Boolean) -> Unit,
  onUpdateShowNotificationBadges: (Boolean) -> Unit,
  onUpdateShowNotificationCount: (Boolean) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val (accentPrimary, _, accentContainer) = resolveSidebarAccent(config)

  var hasCalPermission by remember { mutableStateOf(hasCalendarPermission(context)) }
  var hasNotificationAccess by remember {
    mutableStateOf(NotificationListenerState.isNotificationAccessEnabled(context))
  }
  var adaptiveBrightnessEnabled by remember {
    mutableStateOf(readAdaptiveBrightnessEnabled(context))
  }

  val calendarPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCalPermission = granted
      if (granted) {
        onUpdateStatusShowNextEvent(true)
      } else {
        onUpdateStatusShowNextEvent(false)
      }
    }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasCalPermission = hasCalendarPermission(context)
        hasNotificationAccess = NotificationListenerState.isNotificationAccessEnabled(context)
        adaptiveBrightnessEnabled = readAdaptiveBrightnessEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  SettingsSubPageScaffold(
    title = "Status Bar & Controls",
    subtitle = "Top clock, next event, device status & bottom sliders",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Top Time & Status Bar",
            description =
              "Shows the tappable clock on the left and live device status on the right.",
            checked = config.showOverlayStatusHeader,
            onCheckedChange = onUpdateShowOverlayStatusHeader,
            testTag = "status_header_switch",
          )
          AnimatedVisibility(visible = config.showOverlayStatusHeader) {
            Column {
              GroupDivider()
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Header Style",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(CircleShape)
                      .background(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                      )
                      .padding(4.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  StatusHeaderStyle.entries.forEach { style ->
                    val selected = config.statusHeaderStyle == style
                    Surface(
                      onClick = { onUpdateStatusHeaderStyle(style) },
                      shape = CircleShape,
                      color = if (selected) accentContainer else Color.Transparent,
                      modifier =
                        Modifier.weight(1f)
                          .height(48.dp)
                          .testTag("status_header_style_${style.name.lowercase()}"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                          text = style.label,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                          color =
                            if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                        )
                      }
                    }
                  }
                }
              }
              GroupDivider()
              ExpressiveToggleRow(
                title = "Show Date",
                description = "Adds the day and date inline beside the clock.",
                checked = config.statusShowDate,
                onCheckedChange = onUpdateStatusShowDate,
                testTag = "status_show_date_switch",
              )
              GroupDivider()
              ExpressiveToggleRow(
                title = "Show Seconds",
                description = "Adds live ticking seconds beside the time.",
                checked = config.statusShowSeconds,
                onCheckedChange = onUpdateStatusShowSeconds,
                testTag = "status_show_seconds_switch",
              )
              GroupDivider()
              ExpressiveToggleRow(
                title = "Next Calendar Event",
                description = "Shows your next upcoming event right under the clock.",
                checked = config.statusShowNextEvent,
                onCheckedChange = { enabled ->
                  if (enabled && !hasCalendarPermission(context)) {
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                  } else {
                    onUpdateStatusShowNextEvent(enabled)
                  }
                },
                testTag = "status_next_event_switch",
              )
              AnimatedVisibility(visible = config.statusShowNextEvent) {
                Column {
                  GroupDivider()
                  ExpressiveToggleRow(
                    title = "Week Events Expand Button",
                    description =
                      "Adds an expand button on the event row to view upcoming events for the week.",
                    checked = config.statusExpandableWeekEvents,
                    onCheckedChange = onUpdateStatusExpandableWeekEvents,
                    testTag = "status_week_events_expand_switch",
                  )
                }
              }
              AnimatedVisibility(visible = config.statusShowNextEvent && !hasCalPermission) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      Icons.Rounded.Event,
                      contentDescription = null,
                      tint = accentPrimary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "Calendar permission needed to display upcoming events.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  FilledTonalButton(
                    onClick = {
                      calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("grant_calendar_permission_button"),
                  ) {
                    Text("Allow")
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      AnimatedVisibility(visible = config.showOverlayStatusHeader) {
        SubPageSection {
          SettingBlockHeader(
            title = "Right-Side Indicators",
            description = "Choose which live status badges appear inline opposite the clock.",
          )
          SettingGroupCard {
            ExpressiveToggleRow(
              title = "Network Status",
              description = "Shows Wi-Fi, Cellular, Ethernet, Airplane, or Offline status.",
              checked = config.statusShowNetwork,
              onCheckedChange = onUpdateStatusShowNetwork,
              testTag = "status_show_network_switch",
            )
            AnimatedVisibility(visible = config.statusShowNetwork) {
              Column {
                GroupDivider()
                ExpressiveToggleRow(
                  title = "Show Network Label",
                  description = "Display text beside the connectivity icon.",
                  checked = config.statusNetworkShowLabel,
                  onCheckedChange = onUpdateStatusNetworkShowLabel,
                  testTag = "status_network_label_switch",
                )
              }
            }
            GroupDivider()
            ExpressiveToggleRow(
              title = "Bluetooth Status",
              description = "Shows whether Bluetooth radio is currently on or off.",
              checked = config.statusShowBluetooth,
              onCheckedChange = onUpdateStatusShowBluetooth,
              testTag = "status_show_bluetooth_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Ringer Mode",
              description = "Displays Ring, Vibrate, or Silent mode inline.",
              checked = config.statusShowRingerMode,
              onCheckedChange = onUpdateStatusShowRingerMode,
              testTag = "status_show_ringer_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Do Not Disturb Indicator",
              description = "Shows an icon whenever Do Not Disturb is active.",
              checked = config.statusShowDnd,
              onCheckedChange = onUpdateStatusShowDnd,
              testTag = "status_show_dnd_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Battery Level",
              description = "Shows current battery percentage and charging status.",
              checked = config.statusShowBattery,
              onCheckedChange = onUpdateStatusShowBattery,
              testTag = "status_show_battery_switch",
            )
          }
        }
      }
    }

    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Bottom Sliders",
          description = "Collapsible brightness and media volume bar above your quick toggles.",
        )
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Brightness & Volume Bar",
            description = "Shows the collapsible horizontal sliders pill at the bottom.",
            checked = config.showQuickSliders,
            onCheckedChange = onUpdateShowQuickSliders,
            testTag = "quick_sliders_switch",
          )
          GroupDivider()
          ExpressiveToggleRow(
            title = "Adaptive Brightness",
            description = "Lets Android tune screen brightness automatically using ambient light.",
            checked = adaptiveBrightnessEnabled,
            onCheckedChange = { enabled ->
              if (!Settings.System.canWrite(context)) {
                openWriteSettingsPermission(context)
              } else if (enabled) {
                saveLastManualBrightness(context, readSystemBrightnessFraction(context))
                if (applyAdaptiveBrightness(context, true)) {
                  adaptiveBrightnessEnabled = true
                }
              } else {
                if (applyAdaptiveBrightness(context, false)) {
                  adaptiveBrightnessEnabled = false
                  restoreManualBrightness(context)
                }
              }
            },
            testTag = "adaptive_brightness_switch",
          )
        }
      }
    }

    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Notifications & Media",
          description =
            "Uses Android Notification Access for live Now Playing controls and app icon badges.",
        )
        SettingGroupCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint =
                  if (hasNotificationAccess) accentPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Notification Access",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    if (hasNotificationAccess) "Enabled — reading media & unread badges."
                    else "Required to detect playing media and unread app badges.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
              onClick = { NotificationListenerState.openNotificationAccessSettings(context) },
              shape = CircleShape,
              modifier = Modifier.testTag("open_notification_access_button"),
            ) {
              Text(if (hasNotificationAccess) "Manage" else "Allow")
            }
          }
          GroupDivider()
          ExpressiveToggleRow(
            title = "Live Media Controls",
            description =
              "Shows album art, track info, and playback controls when media is active.",
            checked = config.showMediaControls,
            onCheckedChange = onUpdateShowMediaControls,
            testTag = "media_controls_switch",
          )
          GroupDivider()
          ExpressiveToggleRow(
            title = "Icon Notification Indicators",
            description = "Displays an unread indicator on app icons in the sidebar.",
            checked = config.showNotificationBadges,
            onCheckedChange = onUpdateShowNotificationBadges,
            testTag = "notification_badges_switch",
          )
          AnimatedVisibility(visible = config.showNotificationBadges) {
            Column {
              GroupDivider()
              ExpressiveToggleRow(
                title = "Show Unread Count",
                description = "Display the number of unread notifications instead of a dot.",
                checked = config.showNotificationCount,
                onCheckedChange = onUpdateShowNotificationCount,
                testTag = "notification_count_switch",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun MotionSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateSidebarOpenAnimation: (SidebarOpenAnimation) -> Unit,
  onUpdateHapticFeedback: (Boolean) -> Unit,
  onUpdateAutoClose: (Boolean) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  var animationPreviewKey by remember { mutableIntStateOf(0) }

  SettingsSubPageScaffold(
    title = "Motion & Feedback",
    subtitle = "Opening choreography, haptics & auto-close",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Opening Animation",
          description = "Tap any style below to preview its motion before applying.",
        )
        AnimationPreviewStage(
          config = config,
          replayKey = animationPreviewKey,
          accentPrimary = accentPrimary,
          accentTertiary = accentTertiary,
          accentContainer = accentContainer,
          onReplay = { animationPreviewKey++ },
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SidebarOpenAnimation.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { anim ->
                ExpressiveOptionTile(
                  label = anim.label,
                  subtitle = anim.subtitle,
                  selected = config.sidebarOpenAnimation == anim,
                  accentPrimary = accentPrimary,
                  accentContainer = accentContainer,
                  onClick = {
                    onUpdateSidebarOpenAnimation(anim)
                    animationPreviewKey++
                  },
                  modifier = Modifier.weight(1f).testTag("anim_${anim.name.lowercase()}"),
                )
              }
              repeat(2 - pair.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Haptic Feedback",
            description =
              "Subtle vibration tick when the trigger activates and as you glide over bubbles.",
            checked = config.hapticFeedback,
            onCheckedChange = onUpdateHapticFeedback,
          )
          GroupDivider()
          ExpressiveToggleRow(
            title = "Auto-Close After Launch",
            description =
              "Tucks the overlay away automatically after opening an app, clock, or calendar event.",
            checked = config.autoCloseOnLaunch,
            onCheckedChange = onUpdateAutoClose,
            testTag = "auto_close_launch_switch",
          )
        }
      }
    }
  }
}

@Composable
fun HandleGesturesSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateEdgeSide: (EdgeSide) -> Unit,
  onUpdateVerticalPosition: (Float) -> Unit,
  onUpdateHandleHeight: (Int) -> Unit,
  onUpdateHandleOpacity: (Float) -> Unit,
  onUpdateHandleStyle: (HandleStyle) -> Unit,
  onUpdateTriggerSensitivity: (Float) -> Unit,
  onUpdateOverrideBackGesture: (Boolean) -> Unit,
  onUpdateSeparateLandscapePosition: (Boolean) -> Unit,
  onUpdateLandscapeEdgeSide: (EdgeSide) -> Unit,
  onUpdateLandscapeVerticalPosition: (Float) -> Unit,
  onUpdateLandscapeHandleHeight: (Int) -> Unit,
  onUpdateHideInLandscape: (Boolean) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (accentPrimary, _, accentContainer) = resolveSidebarAccent(config)
  val sensitivityLabel =
    when {
      config.triggerSensitivity >= 0.78f -> "High"
      config.triggerSensitivity >= 0.45f -> "Balanced"
      else -> "Low"
    }

  SettingsSubPageScaffold(
    title = "Handle & Gestures",
    subtitle = "Edge side, trigger sensitivity, style & landscape",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Assigned Screen Edge",
          description = "Places the trigger zone and side dock on your preferred side.",
        )
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
              .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          EdgeSide.entries.forEach { side ->
            val selected = config.edgeSide == side
            val bg by
              animateColorAsState(
                targetValue = if (selected) accentContainer else Color.Transparent,
                label = "side_pill_bg",
              )
            Row(
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .clip(CircleShape)
                  .background(bg)
                  .clickable { onUpdateEdgeSide(side) }
                  .testTag("edge_side_${side.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector =
                  if (side == EdgeSide.LEFT) Icons.Rounded.SwipeRight
                  else Icons.Rounded.SwipeLeft,
                contentDescription = null,
                tint =
                  if (selected) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = side.label, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Override Back Gesture",
            description =
              "Excludes the trigger handle from Android's Back swipe (capped to 200 dp per edge).",
            checked = config.overrideBackGesture,
            onCheckedChange = onUpdateOverrideBackGesture,
            testTag = "override_back_gesture_switch",
          )
          GroupDivider()
          ExpressiveSlider(
            label = "Trigger Sensitivity",
            description = "Higher sensitivity opens with a shorter inward swipe.",
            valueText = "$sensitivityLabel · ${config.triggerThresholdDp.roundToInt()} dp",
            value = config.triggerSensitivity,
            valueRange = 0.15f..1.0f,
            accent = accentPrimary,
            onValueChange = onUpdateTriggerSensitivity,
            testTag = "trigger_sensitivity_slider",
          )
          GroupDivider()
          ExpressiveSlider(
            label = "Vertical Position",
            description = "Moves the edge trigger up or down to match your thumb reach.",
            valueText = "${(config.verticalPositionFraction * 100).roundToInt()}%",
            value = config.verticalPositionFraction,
            valueRange = 0.15f..0.85f,
            accent = accentPrimary,
            onValueChange = onUpdateVerticalPosition,
          )
          GroupDivider()
          ExpressiveSlider(
            label = "Handle Height",
            description = "Adjusts the vertical size of the swipe trigger zone.",
            valueText = "${config.handleHeightDp} dp",
            value = config.handleHeightDp.toFloat(),
            valueRange = 88f..230f,
            accent = accentPrimary,
            onValueChange = { onUpdateHandleHeight(it.roundToInt()) },
          )
          GroupDivider()
          ExpressiveSlider(
            label = "Handle Opacity",
            description = "Resting visibility of the edge handle over other apps.",
            valueText = "${(config.handleOpacity * 100).roundToInt()}%",
            value = config.handleOpacity,
            valueRange = 0.1f..1.0f,
            accent = accentPrimary,
            onValueChange = onUpdateHandleOpacity,
          )
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "Landscape Mode",
          description =
            "Hide the trigger handle or use a custom position when rotated horizontally.",
        )
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Hide Sidebar in Landscape",
            description =
              "Temporarily disables the edge trigger handle in landscape games and videos.",
            checked = config.hideInLandscape,
            onCheckedChange = onUpdateHideInLandscape,
            testTag = "hide_in_landscape_switch",
          )
          AnimatedVisibility(
            visible = !config.hideInLandscape,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
          ) {
            Column {
              GroupDivider()
              ExpressiveToggleRow(
                title = "Separate Landscape Position",
                description =
                  "Use an independent trigger edge, height, and vertical placement in landscape.",
                checked = config.separateLandscapePosition,
                onCheckedChange = onUpdateSeparateLandscapePosition,
                testTag = "separate_landscape_position_switch",
              )
              AnimatedVisibility(
                visible = config.separateLandscapePosition,
                enter =
                  expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit =
                  shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
              ) {
                Column {
                  GroupDivider()
                  Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Landscape Screen Edge",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(CircleShape)
                          .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                          )
                          .padding(4.dp),
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      EdgeSide.entries.forEach { side ->
                        val selected = config.landscapeEdgeSide == side
                        val bg by
                          animateColorAsState(
                            targetValue = if (selected) accentContainer else Color.Transparent,
                            label = "landscape_side_pill_bg",
                          )
                        Row(
                          modifier =
                            Modifier.weight(1f)
                              .height(48.dp)
                              .clip(CircleShape)
                              .background(bg)
                              .clickable { onUpdateLandscapeEdgeSide(side) }
                              .testTag("landscape_edge_side_${side.name.lowercase()}"),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.Center,
                        ) {
                          Icon(
                            imageVector =
                              if (side == EdgeSide.LEFT) Icons.Rounded.SwipeRight
                              else Icons.Rounded.SwipeLeft,
                            contentDescription = null,
                            tint =
                              if (selected) accentPrimary
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(text = side.label, style = MaterialTheme.typography.labelLarge)
                        }
                      }
                    }
                  }
                  GroupDivider()
                  ExpressiveSlider(
                    label = "Landscape Vertical Position",
                    description = "Moves the handle up or down along the shorter landscape edge.",
                    valueText = "${(config.landscapeVerticalPositionFraction * 100).roundToInt()}%",
                    value = config.landscapeVerticalPositionFraction,
                    valueRange = 0.15f..0.85f,
                    accent = accentPrimary,
                    onValueChange = onUpdateLandscapeVerticalPosition,
                    testTag = "landscape_vertical_position_slider",
                  )
                  GroupDivider()
                  ExpressiveSlider(
                    label = "Landscape Handle Height",
                    description = "Compact trigger height tailored for horizontal screens.",
                    valueText = "${config.landscapeHandleHeightDp} dp",
                    value = config.landscapeHandleHeightDp.toFloat(),
                    valueRange = 72f..180f,
                    accent = accentPrimary,
                    onValueChange = { onUpdateLandscapeHandleHeight(it.roundToInt()) },
                    testTag = "landscape_handle_height_slider",
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        PanelDivider()
        SettingBlockHeader(
          title = "Handle Style",
          description = "Visual look of the edge trigger bar.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          HandleStyle.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { style ->
                val selected = config.handleStyle == style
                Surface(
                  onClick = { onUpdateHandleStyle(style) },
                  shape = RoundedCornerShape(18.dp),
                  color =
                    if (selected) accentContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                  modifier =
                    Modifier.weight(1f)
                      .height(52.dp)
                      .border(
                        width = if (selected) 1.5.dp else 0.75.dp,
                        color =
                          if (selected) accentPrimary
                          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(18.dp),
                      )
                      .testTag("handle_style_${style.name.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    HandleStylePreview(style = style, accent = accentPrimary, selected = selected)
                    Text(
                      text = style.label,
                      style = MaterialTheme.typography.labelLarge,
                      color =
                        if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                      Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
              repeat(2 - pair.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }
  }
}
