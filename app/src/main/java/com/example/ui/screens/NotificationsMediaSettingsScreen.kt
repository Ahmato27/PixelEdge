package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.EdgeLauncherConfig
import com.example.notifications.EdgeMediaSessionBridge
import com.example.ui.components.resolveSidebarAccent

@Composable
fun NotificationsMediaSettingsScreen(
  config: EdgeLauncherConfig,
  onUpdateShowAppNotificationBadges: (Boolean) -> Unit,
  onUpdateStatusShowDnd: (Boolean) -> Unit,
  onUpdateShowMediaControlsBar: (Boolean) -> Unit,
  onUpdateShowMediaAlbumArt: (Boolean) -> Unit,
  onUpdateShowMediaWaveform: (Boolean) -> Unit,
  onOpenQuickTogglesEditor: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val (accentPrimary, _, accentContainer) = resolveSidebarAccent(config)

  var notificationAccessGranted by remember {
    mutableStateOf(EdgeMediaSessionBridge.isNotificationAccessGranted(context))
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        notificationAccessGranted = EdgeMediaSessionBridge.isNotificationAccessGranted(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  SettingsSubPageScaffold(
    title = "Notifications & Media",
    subtitle = "Notification badges, listener access & media bar",
    onBack = onBack,
    modifier = modifier,
  ) {
    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Notification Listener Service",
          description =
            "Powers live track metadata, album art, playback transport, and unread shortcut badges.",
        )
        SettingGroupCard {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 8.dp)
                .testTag("notifications_media_access_status"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                      if (notificationAccessGranted) accentContainer
                      else accentPrimary.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector =
                    if (notificationAccessGranted) Icons.Rounded.Check
                    else Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = accentPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column {
                Text(
                  text =
                    if (notificationAccessGranted) "Notification Access Connected"
                    else "Notification Access Needed",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    if (notificationAccessGranted)
                      "PixelEdge Media & Badges service is active."
                    else "Enable PixelEdge in Android Notification Access settings.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            FilledTonalButton(
              onClick = { EdgeMediaSessionBridge.openNotificationAccessSettings(context) },
              shape = CircleShape,
              modifier = Modifier.testTag("notifications_media_access_button"),
            ) {
              Text(if (notificationAccessGranted) "Settings" else "Allow")
            }
          }
        }
      }
    }

    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Notifications",
          description = "Configure unread app badge counts and focus alerts in the overlay.",
        )
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "App Notification Badges",
            description = "Displays unread notification badge counts on app shortcut icons.",
            checked = config.showAppNotificationBadges,
            onCheckedChange = onUpdateShowAppNotificationBadges,
            testTag = "notifications_badges_switch",
          )
          AnimatedVisibility(visible = config.showAppNotificationBadges && !notificationAccessGranted) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(bottom = 10.dp)
                  .testTag("notification_access_prompt"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = accentPrimary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Grant notification access to display live app badges.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              FilledTonalButton(
                onClick = { EdgeMediaSessionBridge.openNotificationAccessSettings(context) },
                shape = CircleShape,
                modifier = Modifier.testTag("grant_notification_access_button"),
              ) {
                Text("Allow")
              }
            }
          }
          AnimatedVisibility(visible = config.showAppNotificationBadges && notificationAccessGranted) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(bottom = 10.dp)
                  .testTag("notification_access_active_badge"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = accentPrimary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Notification listener enabled — live badges active.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          GroupDivider()
          ExpressiveToggleRow(
            title = "Do Not Disturb Indicator",
            description = "Shows an icon in the overlay status bar whenever Do Not Disturb is active.",
            checked = config.statusShowDnd,
            onCheckedChange = onUpdateStatusShowDnd,
            testTag = "notifications_dnd_switch",
          )
        }
      }
    }

    item {
      SubPageSection {
        SettingBlockHeader(
          title = "Media Controls",
          description = "Customize the now-playing dock bar, artwork, and playback shortcuts.",
        )
        SettingGroupCard {
          ExpressiveToggleRow(
            title = "Now Playing Media Bar",
            description =
              "Shows active track title, artist, and playback buttons above quick toggles.",
            checked = config.showMediaControlsBar,
            onCheckedChange = onUpdateShowMediaControlsBar,
            testTag = "media_controls_bar_switch",
          )
          AnimatedVisibility(visible = config.showMediaControlsBar) {
            Column {
              GroupDivider()
              ExpressiveToggleRow(
                title = "Show Album Artwork",
                description = "Displays cover art from the active media player session.",
                checked = config.showMediaAlbumArt,
                onCheckedChange = onUpdateShowMediaAlbumArt,
                testTag = "media_album_art_switch",
              )
              GroupDivider()
              ExpressiveToggleRow(
                title = "Show Animated Waveform",
                description = "Renders the animated equalizer bars beside track details.",
                checked = config.showMediaWaveform,
                onCheckedChange = onUpdateShowMediaWaveform,
                testTag = "media_waveform_switch",
              )
            }
          }
          GroupDivider()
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
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = accentPrimary,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "Media Quick Toggles",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Pin Play/Pause, Next, Previous, or Media Player tiles to the dock.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
              onClick = onOpenQuickTogglesEditor,
              shape = CircleShape,
              modifier = Modifier.testTag("media_open_quick_toggles_button"),
            ) {
              Icon(
                Icons.Rounded.Tune,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Edit")
            }
          }
        }
      }
    }
  }
}
