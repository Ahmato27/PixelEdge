package com.example.model

import androidx.compose.ui.graphics.ImageBitmap

enum class ShortcutType {
  APP,
  SYSTEM_ACTION,
  WEB_URL,
}

enum class IconSourceType(val label: String) {
  APP_DEFAULT("App Icon"),
  PIXEL_PACK("Pixel Pack"),
  CUSTOM_IMAGE("Photo / Image"),
  MONOGRAM("Monogram"),
}

data class InstalledAppInfo(
  val packageName: String,
  val activityName: String,
  val label: String,
  val iconBitmap: ImageBitmap? = null,
)

data class SystemActionTemplate(
  val actionId: String,
  val label: String,
  val subtitle: String,
  val defaultIconKey: String,
  val defaultBgHex: Long,
  val defaultTintHex: Long,
  val category: String = "System",
)

data class ShortcutItem(
  val id: Long = 0,
  val pageId: Long,
  val orderIndex: Int,
  val label: String,
  val type: ShortcutType,
  val targetPackage: String = "",
  val targetActivity: String = "",
  val targetUri: String = "",
  val iconSource: IconSourceType = IconSourceType.APP_DEFAULT,
  val iconPackKey: String = "apps",
  val customImagePath: String = "",
  val monogramText: String = "",
  val iconBgColor: Long = 0xFF1F2A3D,
  val iconTintColor: Long = 0xFFA8C7FA,
  val openAsBubble: Boolean = false,
)

data class GridPage(
  val id: Long = 0,
  val title: String,
  val iconKey: String = "grid",
  val orderIndex: Int = 0,
)

data class GridPageWithShortcuts(
  val page: GridPage,
  val shortcuts: List<ShortcutItem>,
)
