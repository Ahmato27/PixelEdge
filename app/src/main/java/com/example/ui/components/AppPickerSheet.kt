package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledAppInfo
import com.example.model.SystemActionTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerSheet(
  installedApps: List<InstalledAppInfo>,
  systemActions: List<SystemActionTemplate>,
  onPickApp: (InstalledAppInfo) -> Unit,
  onPickSystemAction: (SystemActionTemplate) -> Unit,
  onAddWebLink: (String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var webTitle by remember { mutableStateOf("") }
  var webUrl by remember { mutableStateOf("") }

  val filteredApps =
    remember(installedApps, searchQuery) {
      if (searchQuery.isBlank()) installedApps
      else installedApps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
    ) {
      Text(
        text = stringResource(R.string.add_shortcut),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          label = { Text("Apps (${installedApps.size})") },
        )
        FilterChip(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          label = { Text("Quick Tools") },
        )
        FilterChip(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          label = { Text("Web URL") },
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      when (selectedTab) {
        0 -> {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.search_apps_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("app_picker_search"),
          )
          Spacer(modifier = Modifier.height(10.dp))
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().height(340.dp),
          ) {
            if (filteredApps.isEmpty()) {
              item {
                Text(
                  text = "No matching launchable apps found. Try Quick Tools or Web URL!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(16.dp),
                )
              }
            } else {
              items(filteredApps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(18.dp))
                      .clickable {
                        onPickApp(app)
                        onDismiss()
                      },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (app.iconBitmap != null) {
                      Image(
                        bitmap = app.iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                      )
                    } else {
                      Box(
                        modifier =
                          Modifier.size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = app.label.take(1).uppercase(),
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Icon(
                      Icons.Rounded.Add,
                      contentDescription = "Add ${app.label}",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }

        1 -> {
          var toolCategory by remember { mutableStateOf("All") }
          var toolSearch by remember { mutableStateOf("") }
          val categories = listOf("All", "Controls", "Media", "System")
          val filteredTools =
            remember(systemActions, toolCategory, toolSearch) {
              systemActions.filter { action ->
                val matchesCat = toolCategory == "All" || action.category == toolCategory
                val q = toolSearch.trim()
                val matchesQuery =
                  q.isEmpty() ||
                    action.label.contains(q, ignoreCase = true) ||
                    action.subtitle.contains(q, ignoreCase = true)
                matchesCat && matchesQuery
              }
            }

          OutlinedTextField(
            value = toolSearch,
            onValueChange = { toolSearch = it },
            placeholder = { Text("Search quick tools & settings") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("quick_tools_search"),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
              FilterChip(
                selected = toolCategory == cat,
                onClick = { toolCategory = cat },
                label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))

          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth().height(340.dp),
          ) {
            if (filteredTools.isEmpty()) {
              item {
                Text(
                  text = "No matching quick tools found.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(16.dp),
                )
              }
            } else {
              items(filteredTools.chunked(2)) { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  pair.forEach { action ->
                    Surface(
                      shape = RoundedCornerShape(18.dp),
                      color = MaterialTheme.colorScheme.surfaceContainer,
                      modifier =
                        Modifier.weight(1f)
                          .clip(RoundedCornerShape(18.dp))
                          .clickable {
                            onPickSystemAction(action)
                            onDismiss()
                          }
                          .testTag("tool_${action.actionId.removePrefix("action://")}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Box(
                          modifier =
                            Modifier.size(38.dp)
                              .clip(RoundedCornerShape(12.dp))
                              .background(Color(action.defaultBgHex)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = PixelIconCatalog.iconForKey(action.defaultIconKey),
                            contentDescription = action.label,
                            tint = Color(action.defaultTintHex),
                            modifier = Modifier.size(20.dp),
                          )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = action.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                  if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        2 -> {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
              value = webTitle,
              onValueChange = { webTitle = it },
              label = { Text("Shortcut Title") },
              placeholder = { Text("e.g. News, Docs, Calendar") },
              leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = webUrl,
              onValueChange = { webUrl = it },
              label = { Text("Website URL") },
              placeholder = { Text("https://example.com") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              onClick = {
                if (webUrl.isNotBlank()) {
                  onAddWebLink(webTitle.ifBlank { webUrl }, webUrl)
                  onDismiss()
                }
              },
              enabled = webUrl.isNotBlank(),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
              Text("Pin Web Shortcut")
            }
          }
        }
      }
    }
  }
}
