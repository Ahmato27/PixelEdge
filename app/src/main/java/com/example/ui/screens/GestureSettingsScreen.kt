package com.example.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EdgeLauncherConfig
import com.example.notifications.EdgeMediaSessionBridge
import com.example.ui.components.resolveSidebarAccent

@Composable
fun GestureSettingsScreen(
  config: EdgeLauncherConfig,
  onOpenAppearance: () -> Unit,
  onOpenStatusBar: () -> Unit,
  onOpenNotificationsMedia: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenMotion: () -> Unit,
  onOpenGestures: () -> Unit,
  onPreviewSidebar: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
  val activeEdgeSide = config.effectiveEdgeSide(isLandscape)
  val maxPanelWidth = if (isLandscape) 760.dp else 600.dp
  val (accentPrimary, accentTertiary, accentContainer) = resolveSidebarAccent(config)
  val notificationAccessGranted = EdgeMediaSessionBridge.isNotificationAccessGranted(context)

  val statusSummary = buildString {
    append(if (config.showOverlayStatusHeader) config.statusHeaderStyle.label else "Bar off")
    if (config.showOverlayStatusHeader && config.statusShowNextEvent) append(" · Next event")
    append(if (config.showQuickSliders) " · Bottom sliders" else " · Sliders off")
  }

  val searchSummary =
    if (!config.showOverlaySearchBar) {
      "Off · Hidden in overlay"
    } else {
      val sources = buildList {
        if (config.searchIncludeApps) add("Apps")
        if (config.searchIncludeShortcuts) add("Shortcuts")
        if (config.searchIncludeSettings) add("Settings")
        if (config.searchIncludeContacts) add("Contacts")
        if (config.searchIncludeWeb) add(config.searchWebEngine.label)
        if (config.searchIncludeCalculator) add("Math")
      }
      if (sources.isEmpty()) "On · No sources selected"
      else "On · ${sources.take(4).joinToString(", ")}"
    }

  val notificationsMediaSummary = buildString {
    append(if (notificationAccessGranted) "Listener active" else "Access needed")
    append(if (config.showAppNotificationBadges) " · Badges on" else " · Badges off")
    append(if (config.showMediaControlsBar) " · Media bar on" else " · Media bar off")
  }

  val gestureSummary =
    "${activeEdgeSide.label} · ${config.handleStyle.label}" +
      when {
        config.hideInLandscape -> " · Hidden in landscape"
        config.separateLandscapePosition -> " · Custom landscape"
        else -> ""
      }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("settings_hub_list"),
    contentPadding =
      PaddingValues(
        start = 20.dp,
        end = 20.dp,
        top = 12.dp,
        bottom = if (isLandscape) 24.dp else 112.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = maxPanelWidth)) {
        Text(
          text = "Customize",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Organized into focused menus for quick edits",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      LiveBubbleSidebarPreview(
        config = config,
        accentPrimary = accentPrimary,
        accentTertiary = accentTertiary,
        accentContainer = accentContainer,
        onPreviewSidebar = onPreviewSidebar,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.Palette,
        title = "Appearance",
        summary =
          "${config.sidebarLayoutStyle.label} · ${config.sidebarSurfaceStyle.label} · ${config.sidebarAccentPalette.label}",
        accent = accentPrimary,
        onClick = onOpenAppearance,
        testTag = "settings_nav_appearance",
        maxWidth = maxPanelWidth,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.Schedule,
        title = "Status Bar & Controls",
        summary = statusSummary,
        accent = accentTertiary,
        onClick = onOpenStatusBar,
        testTag = "settings_nav_status_bar",
        maxWidth = maxPanelWidth,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.NotificationsActive,
        title = "Notifications & Media",
        summary = notificationsMediaSummary,
        accent = accentPrimary,
        onClick = onOpenNotificationsMedia,
        testTag = "settings_nav_notifications_media",
        maxWidth = maxPanelWidth,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.Search,
        title = "Universal Search",
        summary = searchSummary,
        accent = accentPrimary,
        onClick = onOpenSearch,
        testTag = "settings_nav_search",
        maxWidth = maxPanelWidth,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.WaterDrop,
        title = "Motion & Feedback",
        summary =
          "${config.sidebarOpenAnimation.label} · Haptics ${if (config.hapticFeedback) "on" else "off"}",
        accent = MaterialTheme.colorScheme.tertiary,
        onClick = onOpenMotion,
        testTag = "settings_nav_motion",
        maxWidth = maxPanelWidth,
      )
    }

    item {
      SettingsHubCard(
        icon = Icons.Rounded.Gesture,
        title = "Handle & Gestures",
        summary = gestureSummary,
        accent = MaterialTheme.colorScheme.secondary,
        onClick = onOpenGestures,
        testTag = "settings_nav_gestures",
        maxWidth = maxPanelWidth,
      )
    }
  }
}

@Composable
private fun SettingsHubCard(
  icon: ImageVector,
  title: String,
  summary: String,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
  maxWidth: androidx.compose.ui.unit.Dp,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    tonalElevation = 1.dp,
    modifier =
      Modifier.fillMaxWidth()
        .widthIn(max = maxWidth)
        .border(
          width = 0.75.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
          shape = RoundedCornerShape(22.dp),
        )
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = summary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = "Open $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
