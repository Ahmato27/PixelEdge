package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.apps.InstalledAppsRepository
import com.example.model.IconShapeStyle
import com.example.model.IconSourceType
import com.example.model.ShortcutItem
import com.example.model.ShortcutType
import com.example.ui.theme.iconShapeForStyle
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds live per-package notification badge counts published by [EdgeNotificationListenerService].
 */
object AppNotificationBadgeStore {
  private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
  val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

  fun setBadgeCounts(counts: Map<String, Int>) {
    _badgeCounts.value = counts.filterValues { it > 0 }
  }

  fun clear() {
    _badgeCounts.value = emptyMap()
  }
}

@Composable
fun ShortcutIconView(
  item: ShortcutItem,
  iconShape: IconShapeStyle,
  appsRepository: InstalledAppsRepository,
  size: Dp = 54.dp,
  showNotificationBadge: Boolean = false,
  badgeCount: Int = 0,
  badgeColor: Color = MaterialTheme.colorScheme.error,
  badgeContentColor: Color = MaterialTheme.colorScheme.onError,
  modifier: Modifier = Modifier,
) {
  val shape = iconShapeForStyle(iconShape)
  val context = LocalContext.current

  val appBitmap by
    produceState<ImageBitmap?>(
      initialValue = null,
      key1 = item.targetPackage,
      key2 = item.targetActivity,
      key3 = item.iconSource,
    ) {
      value =
        if (item.iconSource == IconSourceType.APP_DEFAULT && item.type == ShortcutType.APP) {
          appsRepository.getIconForApp(item.targetPackage, item.targetActivity)
        } else {
          null
        }
    }

  val hasVisibleBadge = showNotificationBadge && item.type == ShortcutType.APP && badgeCount > 0

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier.fillMaxSize().clip(shape),
      contentAlignment = Alignment.Center,
    ) {
      when {
        item.iconSource == IconSourceType.CUSTOM_IMAGE && item.customImagePath.isNotEmpty() -> {
          AsyncImage(
            model =
              ImageRequest.Builder(context)
                .data(File(item.customImagePath))
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.cd_shortcut_icon, item.label),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        item.iconSource == IconSourceType.APP_DEFAULT &&
          item.type == ShortcutType.APP &&
          appBitmap != null -> {
          Image(
            bitmap = appBitmap!!,
            contentDescription = stringResource(R.string.cd_shortcut_icon, item.label),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        item.iconSource == IconSourceType.MONOGRAM -> {
          val bg = Color(item.iconBgColor)
          val fg = Color(item.iconTintColor)
          val text =
            item.monogramText.ifBlank { item.label.take(2).uppercase() }.take(2)
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.linearGradient(
                    colors = listOf(bg, bg.copy(alpha = 0.78f))
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = text,
              fontWeight = FontWeight.Bold,
              fontSize = (size.value * 0.36f).sp,
              color = fg,
              maxLines = 1,
            )
          }
        }

        else -> {
          val bg = Color(item.iconBgColor)
          val fg = Color(item.iconTintColor)
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.linearGradient(
                    colors = listOf(bg, bg.copy(alpha = 0.82f))
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = PixelIconCatalog.iconForKey(item.iconPackKey),
              contentDescription = stringResource(R.string.cd_shortcut_icon, item.label),
              tint = fg,
              modifier = Modifier.size(size * 0.50f),
            )
          }
        }
      }
    }

    if (hasVisibleBadge) {
      val badgeLabel = if (badgeCount > 99) "99+" else badgeCount.toString()
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .clip(CircleShape)
            .background(badgeColor)
            .border(1.25.dp, MaterialTheme.colorScheme.surface, CircleShape)
            .height(16.dp)
            .widthIn(min = 16.dp)
            .padding(horizontal = if (badgeCount > 9) 4.dp else 0.dp)
            .testTag("app_badge_${item.targetPackage}"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = badgeLabel,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          color = badgeContentColor,
          maxLines = 1,
        )
      }
    }
  }
}
