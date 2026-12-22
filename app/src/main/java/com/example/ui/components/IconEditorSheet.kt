package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.apps.InstalledAppsRepository
import com.example.model.IconShapeStyle
import com.example.model.IconSourceType
import com.example.model.ShortcutItem
import com.example.model.ShortcutType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconEditorSheet(
  shortcut: ShortcutItem,
  iconShape: IconShapeStyle,
  appsRepository: InstalledAppsRepository,
  onSave: (ShortcutItem) -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()

  var label by remember(shortcut.id) { mutableStateOf(shortcut.label) }
  var iconSource by remember(shortcut.id) { mutableStateOf(shortcut.iconSource) }
  var iconPackKey by remember(shortcut.id) { mutableStateOf(shortcut.iconPackKey) }
  var customImagePath by remember(shortcut.id) { mutableStateOf(shortcut.customImagePath) }
  var monogramText by
    remember(shortcut.id) {
      mutableStateOf(shortcut.monogramText.ifBlank { shortcut.label.take(2).uppercase() })
    }
  var bgColor by remember(shortcut.id) { mutableLongStateOf(shortcut.iconBgColor) }
  var tintColor by remember(shortcut.id) { mutableLongStateOf(shortcut.iconTintColor) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri: Uri? ->
        if (uri != null) {
          scope.launch {
            val savedPath = appsRepository.copyCustomIconToInternalStorage(uri)
            if (savedPath != null) {
              customImagePath = savedPath
              iconSource = IconSourceType.CUSTOM_IMAGE
            }
          }
        }
      },
    )

  val previewItem =
    shortcut.copy(
      label = label.ifBlank { shortcut.label },
      iconSource = iconSource,
      iconPackKey = iconPackKey,
      customImagePath = customImagePath,
      monogramText = monogramText,
      iconBgColor = bgColor,
      iconTintColor = tintColor,
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
    ) {
      // Header + Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.edit_shortcut),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_shortcut_button")) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = "Delete shortcut",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Live Preview + Label Field
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ShortcutIconView(
            item = previewItem,
            iconShape = iconShape,
            appsRepository = appsRepository,
            size = 64.dp,
          )
          Spacer(modifier = Modifier.width(16.dp))
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Shortcut Label") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).testTag("shortcut_label_input"),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Icon Source Selector Chips
      Text(
        text = "Icon Source",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))

      val availableSources =
        if (shortcut.type == ShortcutType.APP) {
          IconSourceType.entries
        } else {
          IconSourceType.entries.filter { it != IconSourceType.APP_DEFAULT }
        }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(availableSources) { source ->
          FilterChip(
            selected = iconSource == source,
            onClick = { iconSource = source },
            label = { Text(source.label) },
            leadingIcon =
              if (iconSource == source) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Mode-specific customization controls
      when (iconSource) {
        IconSourceType.APP_DEFAULT -> {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Uses the app's native adaptive icon. Switch to Pixel Pack, Photo / Image, or Monogram to apply a custom icon.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        IconSourceType.CUSTOM_IMAGE -> {
          FilledTonalButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_custom_icon_button"),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (customImagePath.isEmpty()) "Choose Image from Gallery"
              else "Replace Custom Icon Image"
            )
          }
        }

        IconSourceType.MONOGRAM -> {
          OutlinedTextField(
            value = monogramText,
            onValueChange = { monogramText = it.take(2).uppercase() },
            label = { Text("Monogram (1–2 characters)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(12.dp))
          PixelPalettePicker(
            selectedBg = bgColor,
            onSelectPair = { pair ->
              bgColor = pair.bgHex
              tintColor = pair.tintHex
            },
          )
        }

        IconSourceType.PIXEL_PACK -> {
          PixelPalettePicker(
            selectedBg = bgColor,
            onSelectPair = { pair ->
              bgColor = pair.bgHex
              tintColor = pair.tintHex
            },
          )
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "Pixel Vector Glyphs",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().height(210.dp),
          ) {
            items(PixelIconCatalog.icons, key = { it.key }) { option ->
              val selected = iconPackKey == option.key
              Box(
                modifier =
                  Modifier.size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (selected) Color(bgColor)
                      else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .border(
                      width = if (selected) 2.dp else 0.5.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { iconPackKey = option.key },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = option.icon,
                  contentDescription = option.label,
                  tint =
                    if (selected) Color(tintColor)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onSave(previewItem)
            onDismiss()
          },
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("save_shortcut_button"),
        ) {
          Text("Apply")
        }
      }
    }
  }
}

@Composable
private fun PixelPalettePicker(
  selectedBg: Long,
  onSelectPair: (PixelColorPair) -> Unit,
) {
  Column {
    Text(
      text = "Pixel Color Tone",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(PixelIconCatalog.colorPairs) { pair ->
        val selected = selectedBg == pair.bgHex
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(Color(pair.bgHex))
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
              )
              .clickable { onSelectPair(pair) },
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(18.dp).clip(CircleShape).background(Color(pair.tintHex))
          )
        }
      }
    }
  }
}
