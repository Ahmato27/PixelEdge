package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.apps.InstalledAppsRepository
import com.example.data.search.SearchResultCategory
import com.example.data.search.UniversalSearchResult
import com.example.data.search.buildSearchableSettingsCatalog
import com.example.data.search.enabledSearchCategories
import com.example.data.search.executeSearchResult
import com.example.data.search.hasContactsPermission
import com.example.data.search.performUniversalSearch
import com.example.data.search.queryDeviceContacts
import com.example.model.EdgeLauncherConfig
import com.example.model.GridPageWithShortcuts
import com.example.model.InstalledAppInfo
import com.example.model.SidebarSurfaceStyle
import kotlinx.coroutines.delay

private const val MAX_VISIBLE_SEARCH_RESULTS = 3

/**
 * Animated results sheet + minimalist bottom universal search pill pinned at the bottom of the
 * overlay under the quick settings bar.
 */
@Composable
fun OverlaySearchDockSection(
  overlayVisible: Boolean,
  config: EdgeLauncherConfig,
  query: String,
  onQueryChange: (String) -> Unit,
  searchFocused: Boolean,
  onSearchFocusedChange: (Boolean) -> Unit,
  selectedCategory: SearchResultCategory,
  onSelectCategory: (SearchResultCategory) -> Unit,
  installedApps: List<InstalledAppInfo>,
  pages: List<GridPageWithShortcuts>,
  appsRepository: InstalledAppsRepository,
  accentPrimary: Color,
  accentTertiary: Color,
  contentColor: Color,
  surfaceBrush: Brush,
  borderColor: Color,
  dismissProgress: Float,
  isLeft: Boolean,
  verticalFraction: Float,
  maxResultsHeight: Dp,
  onDismissOverlay: () -> Unit,
  onOpenSidebarSettings: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  if (!config.showOverlaySearchBar) return

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusRequester = remember { FocusRequester() }
  val isLiquidGlass = config.sidebarSurfaceStyle == SidebarSurfaceStyle.LIQUID_GLASS
  val isExpanded = searchFocused || query.isNotEmpty()
  val showResultsPanel = query.isNotBlank()

  val categories = remember(
    config.searchIncludeApps,
    config.searchIncludeShortcuts,
    config.searchIncludeSettings,
    config.searchIncludeContacts,
    config.searchIncludeWeb,
    config.searchIncludeCalculator,
  ) {
    enabledSearchCategories(config)
  }

  LaunchedEffect(categories) {
    if (selectedCategory !in categories) {
      onSelectCategory(SearchResultCategory.ALL)
    }
  }

  LaunchedEffect(overlayVisible, config.searchAutoFocusOnOpen) {
    if (overlayVisible && config.searchAutoFocusOnOpen) {
      delay(140L)
      runCatching {
        focusRequester.requestFocus()
        keyboardController?.show()
      }
    }
  }

  val hasContactsPerm = remember(overlayVisible, config.searchIncludeContacts) {
    hasContactsPermission(context)
  }

  var liveContacts by remember {
    mutableStateOf<List<UniversalSearchResult.ContactResult>>(emptyList())
  }
  LaunchedEffect(query, config.searchIncludeContacts, hasContactsPerm, overlayVisible) {
    if (!overlayVisible || !config.searchIncludeContacts || !hasContactsPerm || query.isBlank()) {
      liveContacts = emptyList()
      return@LaunchedEffect
    }
    delay(75L)
    liveContacts = queryDeviceContacts(context, query, limit = 6)
  }

  val settingsCatalog = remember(appsRepository) { buildSearchableSettingsCatalog(appsRepository) }
  val results =
    remember(
      query,
      selectedCategory,
      config,
      installedApps,
      pages,
      settingsCatalog,
      liveContacts,
      hasContactsPerm,
    ) {
      if (query.isBlank()) {
        emptyList()
      } else {
        performUniversalSearch(
          query = query,
          categoryFilter = selectedCategory,
          config = config,
          installedApps = installedApps,
          pages = pages,
          settingsCatalog = settingsCatalog,
          contacts = liveContacts,
          appsRepository = appsRepository,
          hasContactsPerm = hasContactsPerm,
        )
      }
    }
  val visibleResults = remember(results) { results.take(MAX_VISIBLE_SEARCH_RESULTS) }

  var recentlyCopiedId by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(recentlyCopiedId) {
    if (recentlyCopiedId != null) {
      delay(1600L)
      recentlyCopiedId = null
    }
  }

  val handleResultClick: (UniversalSearchResult) -> Unit = { result ->
    if (config.hapticFeedback) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val outcome =
      executeSearchResult(
        context = context,
        result = result,
        appsRepository = appsRepository,
        autoCloseOnLaunch = config.autoCloseOnLaunch,
      )
    if (outcome.copiedText != null) {
      recentlyCopiedId = result.id
    }
    if (outcome.shouldDismissOverlay) {
      keyboardController?.hide()
      onDismissOverlay()
    }
  }

  val easedDismiss = FastOutSlowInEasing.transform(dismissProgress.coerceIn(0f, 1f))
  val containerShape = RoundedCornerShape(OVERLAY_CONTAINER_CORNER)

  AnimatedVisibility(
    visible = overlayVisible,
    enter =
      overlayRegionEnterTransition(
        region = OverlayUiRegion.BOTTOM_DOCK,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    exit =
      overlayRegionExitTransition(
        region = OverlayUiRegion.BOTTOM_DOCK,
        animation = config.sidebarOpenAnimation,
        isLeft = isLeft,
        verticalFraction = verticalFraction,
      ),
    modifier =
      modifier.graphicsLayer {
        translationY = easedDismiss * 52f
        scaleX = 1f - 0.07f * easedDismiss
        scaleY = 1f - 0.07f * easedDismiss
        alpha = (1f - easedDismiss * 1.25f).coerceIn(0f, 1f)
      },
  ) {
    Column(
      modifier = Modifier.widthIn(max = OVERLAY_MAX_WIDTH).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Smoothly expanding results panel capped to 3 matching result lines
      AnimatedVisibility(
        visible = showResultsPanel,
        enter =
          expandVertically(
            expandFrom = Alignment.Bottom,
            animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
          ) + fadeIn(tween(durationMillis = 180, delayMillis = 55, easing = FastOutSlowInEasing)),
        exit =
          fadeOut(tween(durationMillis = 125, easing = FastOutSlowInEasing)) +
            shrinkVertically(
              shrinkTowards = Alignment.Bottom,
              animationSpec = tween(durationMillis = 180, delayMillis = 20, easing = FastOutSlowInEasing),
            ),
      ) {
        Surface(
          shape = containerShape,
          color = Color.Transparent,
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = maxResultsHeight.coerceAtLeast(120.dp))
              .clip(containerShape)
              .background(surfaceBrush)
              .liquidGlassOverlay(isLiquidGlass, accentPrimary, OVERLAY_CONTAINER_CORNER_DP)
              .border(1.dp, borderColor, containerShape)
              .testTag("overlay_search_results_panel"),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            if (config.searchShowCategoryChips && categories.size > 2) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                categories.forEach { cat ->
                  val selected = selectedCategory == cat
                  val chipBg by
                    animateColorAsState(
                      targetValue =
                        if (selected) accentPrimary else contentColor.copy(alpha = 0.08f),
                      animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                      label = "search_chip_bg",
                    )
                  val chipTextColor by
                    animateColorAsState(
                      targetValue =
                        if (selected) Color(0xFF0A1424) else contentColor.copy(alpha = 0.84f),
                      animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                      label = "search_chip_fg",
                    )
                  Box(
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .clickable(
                          interactionSource = remember { MutableInteractionSource() },
                          indication = null,
                        ) {
                          if (config.hapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          }
                          onSelectCategory(cat)
                        }
                        .testTag("overlay_search_chip_${cat.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier =
                        Modifier.clip(CircleShape)
                          .background(chipBg)
                          .padding(horizontal = 11.dp, vertical = 5.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = cat.label,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = chipTextColor,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
              HorizontalDivider(
                thickness = 0.5.dp,
                color = contentColor.copy(alpha = 0.10f),
              )
            }

            if (visibleResults.isEmpty()) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("overlay_search_empty"),
                contentAlignment = Alignment.CenterStart,
              ) {
                Text(
                  text = "No matches for \"$query\"",
                  fontSize = 12.5.sp,
                  color = contentColor.copy(alpha = 0.72f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            } else {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
              ) {
                visibleResults.forEachIndexed { idx, result ->
                  SearchResultRow(
                    result = result,
                    config = config,
                    appsRepository = appsRepository,
                    accentPrimary = accentPrimary,
                    accentTertiary = accentTertiary,
                    contentColor = contentColor,
                    isCopied = recentlyCopiedId == result.id,
                    onClick = { handleResultClick(result) },
                    onQuickDial = { phone ->
                      val intent =
                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      runCatching { context.startActivity(intent) }
                      if (config.autoCloseOnLaunch) {
                        keyboardController?.hide()
                        onDismissOverlay()
                      }
                    },
                    modifier = Modifier.testTag("overlay_search_result_$idx"),
                  )
                  if (idx < visibleResults.lastIndex) {
                    HorizontalDivider(
                      modifier = Modifier.padding(horizontal = 10.dp),
                      thickness = 0.5.dp,
                      color = contentColor.copy(alpha = 0.08f),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Clean Minimal Bottom Search Pill: centered "Search" with smooth border highlight
      val activeBorderColor by
        animateColorAsState(
          targetValue = if (isExpanded) accentPrimary.copy(alpha = 0.65f) else borderColor,
          animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
          label = "search_border_color",
        )
      val labelAlpha by
        animateFloatAsState(
          targetValue = if (query.isEmpty()) (if (isExpanded) 0.42f else 0.72f) else 0f,
          animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
          label = "search_centered_label_alpha",
        )

      val firstResult = visibleResults.firstOrNull()

      val density = LocalDensity.current
      var searchPillHeightPx by remember { mutableIntStateOf(0) }
      val searchPillShape = CircleShape
      val measuredHeightDp = with(density) { searchPillHeightPx.toDp() }
      val settingsButtonSize =
        if (searchPillHeightPx > 0) measuredHeightDp.coerceAtLeast(48.dp) else 48.dp
      val effectivePillCornerDp =
        if (searchPillHeightPx > 0) {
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
          shape = searchPillShape,
          color = Color.Transparent,
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .onSizeChanged { searchPillHeightPx = it.height }
              .clip(searchPillShape)
              .background(surfaceBrush)
              .liquidGlassOverlay(isLiquidGlass, accentPrimary, effectivePillCornerDp)
              .border(1.dp, activeBorderColor, searchPillShape)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) {
                runCatching {
                  focusRequester.requestFocus()
                  keyboardController?.show()
                }
              }
              .testTag("overlay_search_bar_card"),
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
          ) {
            if (labelAlpha > 0.01f) {
              Text(
                text = "Search",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                letterSpacing = 0.2.sp,
                color = contentColor.copy(alpha = labelAlpha),
                textAlign = TextAlign.Center,
                maxLines = 1,
              )
            }

            BasicTextField(
              value = query,
              onValueChange = onQueryChange,
              singleLine = true,
              textStyle =
                TextStyle(
                  fontWeight = FontWeight.Medium,
                  fontSize = 14.sp,
                  color = contentColor,
                  textAlign = if (query.isEmpty()) TextAlign.Center else TextAlign.Start,
                ),
              cursorBrush = SolidColor(accentPrimary),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions =
                KeyboardActions(
                  onSearch = {
                    if (firstResult != null) {
                      handleResultClick(firstResult)
                    }
                  }
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .padding(
                    start = 20.dp,
                    end = if (query.isNotEmpty()) 52.dp else 20.dp,
                    top = 4.dp,
                    bottom = 4.dp,
                  )
                  .focusRequester(focusRequester)
                  .onFocusChanged { state -> onSearchFocusedChange(state.isFocused) }
                  .testTag("overlay_search_input"),
            )

            androidx.compose.animation.AnimatedVisibility(
              visible = query.isNotEmpty(),
              enter = fadeIn(tween(durationMillis = 120, easing = FastOutSlowInEasing)),
              exit = fadeOut(tween(durationMillis = 100, easing = FastOutSlowInEasing)),
              modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            ) {
              IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.testTag("overlay_search_clear_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                  tint = contentColor.copy(alpha = 0.78f),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        if (config.showSearchSettingsShortcut) {
          Surface(
            onClick = {
              if (config.hapticFeedback) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              keyboardController?.hide()
              onOpenSidebarSettings()
            },
            shape = CircleShape,
            color = Color.Transparent,
            modifier =
              Modifier.size(settingsButtonSize)
                .clip(CircleShape)
                .background(surfaceBrush)
                .liquidGlassOverlay(isLiquidGlass, accentPrimary, effectivePillCornerDp)
                .border(1.dp, borderColor, CircleShape)
                .testTag("overlay_search_settings_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Sidebar settings",
                tint = contentColor.copy(alpha = 0.86f),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchResultRow(
  result: UniversalSearchResult,
  config: EdgeLauncherConfig,
  appsRepository: InstalledAppsRepository,
  accentPrimary: Color,
  accentTertiary: Color,
  contentColor: Color,
  isCopied: Boolean,
  onClick: () -> Unit,
  onQuickDial: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val rowBgAlpha by
    animateFloatAsState(
      targetValue = if (pressed) 0.08f else 0f,
      animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
      label = "search_row_press_alpha",
    )

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(contentColor.copy(alpha = rowBgAlpha))
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    when (result) {
      is UniversalSearchResult.AppResult -> {
        val iconShape = com.example.ui.theme.iconShapeForStyle(config.iconShape)
        val bmp = result.app.iconBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp,
            contentDescription = result.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(32.dp).clip(iconShape),
          )
        } else {
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(iconShape)
                .background(accentPrimary.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = result.title.take(1).uppercase(),
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
              color = accentPrimary,
            )
          }
        }
      }
      is UniversalSearchResult.ShortcutResult -> {
        ShortcutIconView(
          item = result.item,
          iconShape = config.iconShape,
          appsRepository = appsRepository,
          size = 32.dp,
        )
      }
      is UniversalSearchResult.SettingResult -> {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentPrimary.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = PixelIconCatalog.iconForKey(result.target.iconKey),
            contentDescription = null,
            tint = accentPrimary,
            modifier = Modifier.size(17.dp),
          )
        }
      }
      is UniversalSearchResult.ContactResult,
      is UniversalSearchResult.OpenContactsAppResult -> {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(accentTertiary.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          if (result is UniversalSearchResult.ContactResult) {
            Text(
              text = result.displayName.take(1).uppercase(),
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
              color = accentTertiary,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = null,
              tint = accentTertiary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }
      is UniversalSearchResult.WebResult -> {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(accentPrimary.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = accentPrimary,
            modifier = Modifier.size(17.dp),
          )
        }
      }
      is UniversalSearchResult.MathResult -> {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentTertiary.copy(alpha = 0.20f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = accentTertiary,
            modifier = Modifier.size(17.dp),
          )
        }
      }
      is UniversalSearchResult.DialResult -> {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(accentPrimary.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = null,
            tint = accentPrimary,
            modifier = Modifier.size(17.dp),
          )
        }
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = result.title,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        color = if (result is UniversalSearchResult.MathResult) accentTertiary else contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = result.subtitle,
        fontSize = 11.sp,
        color = contentColor.copy(alpha = 0.65f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    when {
      result is UniversalSearchResult.ContactResult && !result.phoneNumber.isNullOrBlank() -> {
        IconButton(onClick = { onQuickDial(result.phoneNumber) }) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = "Call ${result.displayName}",
            tint = accentPrimary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      result is UniversalSearchResult.MathResult -> {
        AnimatedContent(
          targetState = isCopied,
          transitionSpec = {
            fadeIn(tween(140)) togetherWith fadeOut(tween(110))
          },
          label = "math_copy_badge",
        ) { copied ->
          Row(
            modifier =
              Modifier.clip(CircleShape)
                .background(
                  if (copied) accentPrimary.copy(alpha = 0.22f)
                  else contentColor.copy(alpha = 0.08f)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
              contentDescription = if (copied) "Copied" else "Copy",
              tint = if (copied) accentPrimary else contentColor.copy(alpha = 0.72f),
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = if (copied) "Copied" else "Copy",
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (copied) accentPrimary else contentColor.copy(alpha = 0.72f),
            )
          }
        }
      }
      else -> {
        Text(
          text = result.category.label,
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
          color = contentColor.copy(alpha = 0.56f),
          maxLines = 1,
        )
      }
    }
  }
}
