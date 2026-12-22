package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class PixelIconOption(val key: String, val label: String, val icon: ImageVector)

data class PixelColorPair(val name: String, val bgHex: Long, val tintHex: Long)

object PixelIconCatalog {
  val icons: List<PixelIconOption> =
    listOf(
      PixelIconOption("apps", "Apps", Icons.Rounded.Apps),
      PixelIconOption("bolt", "Quick", Icons.Rounded.Bolt),
      PixelIconOption("flashlight", "Flashlight", Icons.Rounded.FlashlightOn),
      PixelIconOption("volume", "Volume", Icons.AutoMirrored.Rounded.VolumeUp),
      PixelIconOption("sound_mode", "Ringer", Icons.Rounded.Vibration),
      PixelIconOption("dnd", "DND", Icons.Rounded.DoNotDisturbOn),
      PixelIconOption("play_pause", "Play/Pause", Icons.Rounded.PlayCircle),
      PixelIconOption("skip_next", "Next", Icons.Rounded.SkipNext),
      PixelIconOption("skip_prev", "Previous", Icons.Rounded.SkipPrevious),
      PixelIconOption("internet", "Internet", Icons.Rounded.Public),
      PixelIconOption("wifi", "Wi-Fi", Icons.Rounded.Wifi),
      PixelIconOption("bluetooth", "Bluetooth", Icons.Rounded.Bluetooth),
      PixelIconOption("hotspot", "Hotspot", Icons.Rounded.WifiTethering),
      PixelIconOption("nfc", "NFC", Icons.Rounded.Nfc),
      PixelIconOption("airplane", "Airplane", Icons.Rounded.AirplanemodeActive),
      PixelIconOption("location", "Location", Icons.Rounded.LocationOn),
      PixelIconOption("brightness", "Display", Icons.Rounded.BrightnessHigh),
      PixelIconOption("auto_brightness", "Auto Bright", Icons.Rounded.BrightnessAuto),
      PixelIconOption("auto_rotate", "Rotate", Icons.Rounded.ScreenRotation),
      PixelIconOption("battery", "Battery", Icons.Rounded.BatteryChargingFull),
      PixelIconOption("battery_saver", "Saver", Icons.Rounded.BatterySaver),
      PixelIconOption("notifications", "Alerts", Icons.Rounded.Notifications),
      PixelIconOption("storage", "Storage", Icons.Rounded.Storage),
      PixelIconOption("accessibility", "Access", Icons.Rounded.AccessibilityNew),
      PixelIconOption("developer", "Dev Tools", Icons.Rounded.DeveloperMode),
      PixelIconOption("timer", "Timer", Icons.Rounded.Timer),
      PixelIconOption("terminal", "Terminal", Icons.Rounded.Terminal),
      PixelIconOption("code", "Code", Icons.Rounded.Code),
      PixelIconOption("globe", "Browser", Icons.Rounded.Language),
      PixelIconOption("explore", "Explore", Icons.Rounded.Explore),
      PixelIconOption("camera", "Camera", Icons.Rounded.CameraAlt),
      PixelIconOption("photo", "Photos", Icons.Rounded.PhotoLibrary),
      PixelIconOption("music", "Music", Icons.Rounded.MusicNote),
      PixelIconOption("play", "Media", Icons.Rounded.PlayArrow),
      PixelIconOption("gamepad", "Games", Icons.Rounded.SportsEsports),
      PixelIconOption("phone", "Phone", Icons.Rounded.Phone),
      PixelIconOption("message", "Messages", Icons.Rounded.Sms),
      PixelIconOption("mail", "Mail", Icons.Rounded.Mail),
      PixelIconOption("calendar", "Calendar", Icons.Rounded.CalendarMonth),
      PixelIconOption("clock", "Clock", Icons.Rounded.Schedule),
      PixelIconOption("settings", "Settings", Icons.Rounded.Settings),
      PixelIconOption("tune", "Controls", Icons.Rounded.Tune),
      PixelIconOption("folder", "Files", Icons.Rounded.Folder),
      PixelIconOption("book", "Notes", Icons.Rounded.Book),
      PixelIconOption("map", "Maps", Icons.Rounded.Map),
      PixelIconOption("wallet", "Wallet", Icons.Rounded.Wallet),
      PixelIconOption("shield", "Security", Icons.Rounded.Shield),
      PixelIconOption("cloud", "Cloud", Icons.Rounded.Cloud),
      PixelIconOption("cast", "Cast", Icons.Rounded.Cast),
      PixelIconOption("search", "Search", Icons.Rounded.Search),
      PixelIconOption("mic", "Voice", Icons.Rounded.Mic),
      PixelIconOption("work", "Work", Icons.Rounded.Work),
      PixelIconOption("home", "Home", Icons.Rounded.Home),
      PixelIconOption("star", "Favorites", Icons.Rounded.Star),
      PixelIconOption("heart", "Health", Icons.Rounded.Favorite),
      PixelIconOption("palette", "Design", Icons.Rounded.Palette),
      PixelIconOption("rocket", "Launch", Icons.Rounded.RocketLaunch),
      PixelIconOption("compass", "Tools", Icons.Rounded.CompassCalibration),
    )

  val colorPairs: List<PixelColorPair> =
    listOf(
      PixelColorPair("Pixel Sky", 0xFF1A2A47, 0xFFA8C7FA),
      PixelColorPair("Mint Glass", 0xFF13332C, 0xFF7FD9C7),
      PixelColorPair("Lavender", 0xFF2E2147, 0xFFD7BAFB),
      PixelColorPair("Coral Dusk", 0xFF3F1F24, 0xFFFFB4AB),
      PixelColorPair("Amber Glow", 0xFF362814, 0xFFFFCC80),
      PixelColorPair("Sage Leaf", 0xFF1C3222, 0xFF9CD8A5),
      PixelColorPair("Obsidian", 0xFF1F2430, 0xFFE3E7F0),
      PixelColorPair("Cobalt Pop", 0xFF0A47A9, 0xFFE8F0FE),
    )

  fun iconForKey(key: String): ImageVector =
    icons.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Apps
}
