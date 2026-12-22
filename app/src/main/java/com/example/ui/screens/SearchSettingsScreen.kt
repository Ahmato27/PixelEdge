package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.search.enabledSearchCategories
import com.example.data.search.hasContactsPermission
import com.example.model.EdgeLauncherConfig
import com.example.model.SearchWebEngine
import com.example.ui.components.OVERLAY_CONTAINER_CORNER
import com.example.ui.components.OVERLAY_CONTAINER_CORNER_DP
import com.example.ui.components.liquidGlassOverlay
import com.example.ui.components.resolveSidebarAccent
import com.example.ui.components.resolveSidebarOnAccent
import com.example.ui.components.sidebarBorderColor
import com.example.ui.components.sidebarContentColor
import com.example.ui.components.sidebarSurfaceBrush

@Composable
fun SearchSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateShowOverlaySearchBar: (Boolean) -> Unit,
  onUpdateShowSearchSettingsShortcut: (Boolean) -> Unit,
  onUpdateSearchIncludeApps: (Boolean) -> Unit,
  onUpdateSearchIncludeShortcuts: (Boolean) -> Unit,
  onUpdateSearchIncludeSettings: (Boolean) -> Unit,
  onUpdateSearchIncludeContacts: (Boolean) -> Unit,
  onUpdateSearchIncludeWeb: (Boolean) -> Unit,
  onUpdateSearchIncludeCalculator: (Boolean) -> Unit,
  onUpdateSearchShowCategoryChips: (Boolean) -> Unit,
  onUpdateSearchAutoFocusOnOpen: (Boolean) -> Unit,
  onUpdateSearchWebEngine: (SearchWebEngine) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  var hasContactsPerm by remember { mutableStateOf(hasContactsPermission(context)) }

  val contactsPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasContactsPerm = granted
      onUpdateSearchIncludeContacts(true)
    }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasContactsPerm = hasContactsPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  SettingsSubPageScaffold(
    title = "Universal Search",
    subtitle = "Bottom overlay search bar, sources & web engine",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SearchBarLivePreviewCard(
          config = config,
          accentPrimary = accentPrimary,
          accentTertiary = accentTertiary,
          accentContainer = accentContainer,
        )
      }
    }

    item {
      SubPageSection {
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Show Bottom Search Bar",
            description =
              "Pins a system-wide search bar at the very bottom under the quick settings bar.",
            checked = config.showOverlaySearchBar,
            onCheckedChange = onUpdateShowOverlaySearchBar,
            testTag = "search_bar_enabled_switch",
          )
        }
      }
    }

    item {
      AnimatedVisibility(
        visible = config.showOverlaySearchBar,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
      ) {
        SubPageSection {
          PanelDivider()
          SettingBlockHeader(
            title = "Search Sources",
            description = "Choose what appears when typing in the overlay search bar.",
          )
          SettingGroupCard {
            ExpressiveToggleRow(
              title = "Installed Apps",
              description = "Find and launch any app installed on your device.",
              checked = config.searchIncludeApps,
              onCheckedChange = onUpdateSearchIncludeApps,
              testTag = "search_source_apps_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Grid Shortcuts & Tools",
              description = "Search your custom web links, page items, and quick shortcuts.",
              checked = config.searchIncludeShortcuts,
              onCheckedChange = onUpdateSearchIncludeShortcuts,
              testTag = "search_source_shortcuts_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "System Settings",
              description = "Jump directly to Wi-Fi, Bluetooth, Display, Battery & Android settings.",
              checked = config.searchIncludeSettings,
              onCheckedChange = onUpdateSearchIncludeSettings,
              testTag = "search_source_settings_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Contacts",
              description = "Search people to view contact cards or dial numbers directly.",
              checked = config.searchIncludeContacts,
              onCheckedChange = { enabled ->
                if (enabled && !hasContactsPermission(context)) {
                  contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                } else {
                  onUpdateSearchIncludeContacts(enabled)
                }
              },
              testTag = "search_source_contacts_switch",
            )
            AnimatedVisibility(visible = config.searchIncludeContacts && !hasContactsPerm) {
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
                    Icons.Rounded.Contacts,
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Contacts permission lets results match names and numbers inline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                  onClick = {
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                  },
                  shape = CircleShape,
                  modifier = Modifier.testTag("grant_contacts_permission_button"),
                ) {
                  Text("Allow")
                }
              }
            }
            GroupDivider()
            ExpressiveToggleRow(
              title = "Web Search & URLs",
              description = "Search the web or open typed website addresses right away.",
              checked = config.searchIncludeWeb,
              onCheckedChange = onUpdateSearchIncludeWeb,
              testTag = "search_source_web_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Quick Math & Phone Dialer",
              description = "Solve math equations inline (tap to copy) and dial typed numbers.",
              checked = config.searchIncludeCalculator,
              onCheckedChange = onUpdateSearchIncludeCalculator,
              testTag = "search_source_calculator_switch",
            )
          }
        }
      }
    }

    item {
      AnimatedVisibility(
        visible = config.showOverlaySearchBar,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
      ) {
        SubPageSection {
          PanelDivider()
          SettingBlockHeader(
            title = "Behavior & Web Engine",
            description = "Customize filter pills, keyboard focus, and browser search provider.",
          )
          SettingGroupCard {
            AnimatedVisibility(visible = config.searchIncludeWeb) {
              Column {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Web Search Engine",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .clip(CircleShape)
                        .background(
                          MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    SearchWebEngine.entries.forEach { engine ->
                      val selected = config.searchWebEngine == engine
                      val bg by
                        animateColorAsState(
                          targetValue = if (selected) accentContainer else Color.Transparent,
                          animationSpec = tween(160, easing = FastOutSlowInEasing),
                          label = "search_engine_pill_bg",
                        )
                      Box(
                        modifier =
                          Modifier.height(48.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { onUpdateSearchWebEngine(engine) }
                            .padding(horizontal = 14.dp)
                            .testTag("search_engine_${engine.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = engine.label,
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
                GroupDivider()
              }
            }
            ExpressiveToggleRow(
              title = "Category Filter Chips",
              description = "Shows quick filter pills (Apps, Settings, Contacts, Web) above results.",
              checked = config.searchShowCategoryChips,
              onCheckedChange = onUpdateSearchShowCategoryChips,
              testTag = "search_filter_chips_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Sidebar Settings Shortcut",
              description =
                "Adds a small circular settings button at the bottom right of the search bar.",
              checked = config.showSearchSettingsShortcut,
              onCheckedChange = onUpdateShowSearchSettingsShortcut,
              testTag = "search_settings_shortcut_switch",
            )
            GroupDivider()
            ExpressiveToggleRow(
              title = "Auto-Focus Keyboard on Open",
              description = "Automatically opens the keyboard as soon as the overlay appears.",
              checked = config.searchAutoFocusOnOpen,
              onCheckedChange = onUpdateSearchAutoFocusOnOpen,
              testTag = "search_auto_focus_switch",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SearchBarLivePreviewCard(
  config: EdgeLauncherConfig,
  accentPrimary: Color,
  accentTertiary: Color,
  accentContainer: Color,
) {
  val onAccentContainer = resolveSidebarOnAccent(config)
  val surfaceBrush = sidebarSurfaceBrush(config, accentPrimary, accentTertiary, accentContainer)
  val borderColor = sidebarBorderColor(config, accentPrimary)
  val contentColor = sidebarContentColor(config, onAccentContainer)
  val isLiquidGlass = config.sidebarSurfaceStyle == com.example.model.SidebarSurfaceStyle.LIQUID_GLASS
  val categories = remember(config) { enabledSearchCategories(config).drop(1) }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(
          Brush.linearGradient(
            listOf(
              Color(0xFF0E131D),
              accentContainer.copy(alpha = 0.42f),
              Color(0xFF141A26),
            )
          )
        )
        .border(
          1.dp,
          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
          RoundedCornerShape(24.dp),
        ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "BOTTOM BAR PREVIEW",
          fontSize = 10.sp,
          color = accentPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = if (config.showOverlaySearchBar) "${categories.size} sources" else "Hidden",
          fontSize = 10.sp,
          color = Color.White.copy(alpha = 0.65f),
        )
      }

      AnimatedVisibility(visible = config.showOverlaySearchBar) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (categories.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              categories.forEach { cat ->
                Box(
                  modifier =
                    Modifier.clip(CircleShape)
                      .background(accentPrimary.copy(alpha = 0.16f))
                      .border(0.75.dp, accentPrimary.copy(alpha = 0.34f), CircleShape)
                      .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = cat.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.92f),
                  )
                }
              }
            }
          }

          val density = LocalDensity.current
          var previewHeightPx by remember { mutableIntStateOf(0) }
          val measuredHeightDp = with(density) { previewHeightPx.toDp() }
          val settingsButtonSize =
            if (previewHeightPx > 0) measuredHeightDp.coerceAtLeast(48.dp) else 48.dp
          val effectiveCornerDp =
            if (previewHeightPx > 0) {
              (measuredHeightDp.value / 2f).coerceAtLeast(OVERLAY_CONTAINER_CORNER_DP)
            } else {
              OVERLAY_CONTAINER_CORNER_DP
            }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = Color.Transparent,
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .onSizeChanged { previewHeightPx = it.height }
                  .clip(CircleShape)
                  .background(surfaceBrush)
                  .liquidGlassOverlay(isLiquidGlass, accentPrimary, effectiveCornerDp)
                  .border(1.dp, borderColor, CircleShape),
            ) {
              Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Search",
                  fontWeight = FontWeight.Medium,
                  fontSize = 14.sp,
                  color = contentColor.copy(alpha = 0.72f),
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                )
              }
            }
            if (config.showSearchSettingsShortcut) {
              Box(
                modifier =
                  Modifier.size(settingsButtonSize)
                    .clip(CircleShape)
                    .background(surfaceBrush)
                    .liquidGlassOverlay(isLiquidGlass, accentPrimary, effectiveCornerDp)
                    .border(1.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Settings,
                  contentDescription = null,
                  tint = contentColor.copy(alpha = 0.85f),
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
