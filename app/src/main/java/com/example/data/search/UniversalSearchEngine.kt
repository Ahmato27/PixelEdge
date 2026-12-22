package com.example.data.search

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.apps.InstalledAppsRepository
import com.example.model.EdgeLauncherConfig
import com.example.model.GridPageWithShortcuts
import com.example.model.InstalledAppInfo
import com.example.model.SearchWebEngine
import com.example.model.ShortcutItem
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class SearchResultCategory(val label: String) {
  ALL("All"),
  APPS("Apps"),
  SHORTCUTS("Shortcuts"),
  SETTINGS("Settings"),
  CONTACTS("Contacts"),
  WEB("Web"),
  TOOLS("Tools"),
}

data class SystemSettingTarget(
  val id: String,
  val label: String,
  val subtitle: String,
  val iconKey: String,
  val keywords: List<String>,
  val systemActionId: String? = null,
  val intentAction: String? = null,
)

sealed interface UniversalSearchResult {
  val id: String
  val title: String
  val subtitle: String
  val category: SearchResultCategory
  val score: Int

  data class AppResult(
    val app: InstalledAppInfo,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "app:${app.packageName}/${app.activityName}"
    override val title: String = app.label
    override val subtitle: String = "Installed app"
    override val category: SearchResultCategory = SearchResultCategory.APPS
  }

  data class ShortcutResult(
    val item: ShortcutItem,
    val pageTitle: String,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "shortcut:${item.id}"
    override val title: String = item.label
    override val subtitle: String = "In $pageTitle"
    override val category: SearchResultCategory = SearchResultCategory.SHORTCUTS
  }

  data class SettingResult(
    val target: SystemSettingTarget,
    val isInstant: Boolean,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "setting:${target.id}"
    override val title: String = target.label
    override val subtitle: String = target.subtitle
    override val category: SearchResultCategory = SearchResultCategory.SETTINGS
  }

  data class ContactResult(
    val contactId: Long,
    val displayName: String,
    val phoneNumber: String?,
    val lookupUriString: String?,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "contact:$contactId:${phoneNumber.orEmpty()}"
    override val title: String = displayName
    override val subtitle: String = phoneNumber?.takeIf { it.isNotBlank() } ?: "Open contact"
    override val category: SearchResultCategory = SearchResultCategory.CONTACTS
  }

  data class WebResult(
    val queryOrUrl: String,
    val isDirectUrl: Boolean,
    val engine: SearchWebEngine,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "web:$queryOrUrl:${engine.name}"
    override val title: String =
      if (isDirectUrl) "Open $queryOrUrl" else "Search \"${queryOrUrl.trim()}\""
    override val subtitle: String =
      if (isDirectUrl) "Open in browser" else "Web search via ${engine.label}"
    override val category: SearchResultCategory = SearchResultCategory.WEB
  }

  data class MathResult(
    val expression: String,
    val formattedValue: String,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "math:$expression=$formattedValue"
    override val title: String = "= $formattedValue"
    override val subtitle: String = "Tap to copy result · $expression"
    override val category: SearchResultCategory = SearchResultCategory.TOOLS
  }

  data class DialResult(
    val phoneNumber: String,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "dial:$phoneNumber"
    override val title: String = "Dial $phoneNumber"
    override val subtitle: String = "Open phone dialer"
    override val category: SearchResultCategory = SearchResultCategory.TOOLS
  }

  data class OpenContactsAppResult(
    val query: String,
    override val score: Int,
  ) : UniversalSearchResult {
    override val id: String = "contacts_app:$query"
    override val title: String = "Open Contacts app"
    override val subtitle: String = "Grant Contacts permission in Search Settings for inline matches"
    override val category: SearchResultCategory = SearchResultCategory.CONTACTS
  }
}

data class SearchExecutionOutcome(
  val shouldDismissOverlay: Boolean,
  val copiedText: String? = null,
)

fun hasContactsPermission(context: Context): Boolean =
  ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
    PackageManager.PERMISSION_GRANTED

fun buildSearchPlaceholder(config: EdgeLauncherConfig): String {
  val parts = buildList {
    if (config.searchIncludeApps) add("apps")
    if (config.searchIncludeSettings) add("settings")
    if (config.searchIncludeContacts) add("contacts")
    if (config.searchIncludeWeb) add("web")
    if (isEmpty() && config.searchIncludeShortcuts) add("shortcuts")
    if (isEmpty() && config.searchIncludeCalculator) add("math")
  }
  return when {
    parts.isEmpty() -> "Search..."
    parts.size == 1 -> "Search ${parts.first()}..."
    parts.size == 2 -> "Search ${parts[0]} & ${parts[1]}..."
    else -> "Search ${parts.take(3).joinToString(", ")}..."
  }
}

fun enabledSearchCategories(config: EdgeLauncherConfig): List<SearchResultCategory> = buildList {
  add(SearchResultCategory.ALL)
  if (config.searchIncludeApps) add(SearchResultCategory.APPS)
  if (config.searchIncludeShortcuts) add(SearchResultCategory.SHORTCUTS)
  if (config.searchIncludeSettings) add(SearchResultCategory.SETTINGS)
  if (config.searchIncludeContacts) add(SearchResultCategory.CONTACTS)
  if (config.searchIncludeWeb) add(SearchResultCategory.WEB)
  if (config.searchIncludeCalculator) add(SearchResultCategory.TOOLS)
}

private val extraSystemSettingsCatalog: List<SystemSettingTarget> =
  listOf(
    SystemSettingTarget(
      id = "apps_manage",
      label = "Apps & Permissions",
      subtitle = "Default apps, permissions & app info",
      iconKey = "apps",
      keywords = listOf("apps", "permissions", "uninstall", "default", "manage"),
      intentAction = Settings.ACTION_APPLICATION_SETTINGS,
    ),
    SystemSettingTarget(
      id = "privacy",
      label = "Privacy",
      subtitle = "Permissions, dashboard & activity controls",
      iconKey = "accessibility",
      keywords = listOf("privacy", "dashboard", "camera", "mic", "permissions"),
      intentAction = Settings.ACTION_PRIVACY_SETTINGS,
    ),
    SystemSettingTarget(
      id = "security",
      label = "Security & Lock",
      subtitle = "Screen lock, biometrics & encryption",
      iconKey = "settings",
      keywords = listOf("security", "pin", "fingerprint", "biometric", "lock", "face"),
      intentAction = Settings.ACTION_SECURITY_SETTINGS,
    ),
    SystemSettingTarget(
      id = "date_time",
      label = "Date & Time",
      subtitle = "Clock format, time zone & automatic sync",
      iconKey = "clock",
      keywords = listOf("date", "time", "timezone", "clock", "24"),
      intentAction = Settings.ACTION_DATE_SETTINGS,
    ),
    SystemSettingTarget(
      id = "language_input",
      label = "Language & Keyboard",
      subtitle = "System languages & input methods",
      iconKey = "settings",
      keywords = listOf("language", "keyboard", "input", "typing", "locale"),
      intentAction = Settings.ACTION_INPUT_METHOD_SETTINGS,
    ),
    SystemSettingTarget(
      id = "vpn",
      label = "VPN",
      subtitle = "Manage encrypted VPN profiles",
      iconKey = "internet",
      keywords = listOf("vpn", "network", "tunnel", "proxy"),
      intentAction = Settings.ACTION_VPN_SETTINGS,
    ),
    SystemSettingTarget(
      id = "data_usage",
      label = "Data Usage",
      subtitle = "Mobile data saver & usage limits",
      iconKey = "internet",
      keywords = listOf("data", "cellular", "mobile", "5g", "sim", "usage"),
      intentAction = Settings.ACTION_DATA_USAGE_SETTINGS,
    ),
    SystemSettingTarget(
      id = "about_device",
      label = "About Phone",
      subtitle = "Android version, model & build number",
      iconKey = "developer",
      keywords = listOf("about", "phone", "device", "model", "android", "version"),
      intentAction = Settings.ACTION_DEVICE_INFO_SETTINGS,
    ),
  )

fun buildSearchableSettingsCatalog(appsRepository: InstalledAppsRepository): List<SystemSettingTarget> {
  val fromActions =
    appsRepository.systemActions.map { act ->
      SystemSettingTarget(
        id = act.actionId,
        label = act.label,
        subtitle = act.subtitle,
        iconKey = act.defaultIconKey,
        keywords =
          (act.label.lowercase().split(" ", "/", "-") +
            act.subtitle.lowercase().split(" ", "&", ",") +
            act.category.lowercase())
            .filter { it.isNotBlank() },
        systemActionId = act.actionId,
      )
    }
  return fromActions + extraSystemSettingsCatalog
}

private fun matchScore(queryLower: String, label: String, extraKeywords: List<String> = emptyList()): Int {
  val target = label.lowercase()
  if (target == queryLower) return 140
  if (target.startsWith(queryLower)) return 110
  val targetCompact = target.replace("-", "").replace(" ", "")
  val queryCompact = queryLower.replace("-", "").replace(" ", "")
  if (queryCompact.isNotEmpty() && targetCompact == queryCompact) return 135
  if (queryCompact.isNotEmpty() && targetCompact.startsWith(queryCompact)) return 104
  val words = target.split(' ', '-', '/', '&', '.')
  if (words.any { it.startsWith(queryLower) }) return 88
  if (target.contains(queryLower)) return 64
  if (queryCompact.isNotEmpty() && targetCompact.contains(queryCompact)) return 58
  if (extraKeywords.any { it.startsWith(queryLower) }) return 52
  if (extraKeywords.any { it.contains(queryLower) }) return 36
  return 0
}

fun looksLikeUrl(raw: String): Boolean {
  val q = raw.trim()
  if (q.contains(' ') || q.length < 4) return false
  if (q.startsWith("http://", ignoreCase = true) || q.startsWith("https://", ignoreCase = true)) {
    return true
  }
  val dotIdx = q.indexOf('.')
  if (dotIdx <= 0 || dotIdx >= q.length - 2) return false
  val tld = q.substringAfterLast('.').substringBefore('/')
  return tld.length in 2..8 && tld.all { it.isLetter() }
}

fun looksLikePhoneNumber(raw: String): Boolean {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return false
  val allowedChars = setOf('+', '-', '(', ')', ' ', '.')
  if (!trimmed.all { it.isDigit() || it in allowedChars }) return false
  val digits = trimmed.count { it.isDigit() }
  return digits in 3..15 && !trimmed.contains("..") && !trimmed.any { it == '+' && trimmed.indexOf('+') > 0 }
}

fun evaluateMathExpression(raw: String): String? {
  val normalized =
    raw.trim()
      .replace('×', '*')
      .replace('÷', '/')
      .replace(',', '.')
      .replace(" ", "")
  if (normalized.length < 3) return null
  if (!normalized.any { it in setOf('+', '-', '*', '/', '%', '^') }) return null
  if (!normalized.any { it.isDigit() }) return null
  if (normalized.startsWith("+") && normalized.drop(1).all { it.isDigit() }) return null

  return runCatching {
      val parser = MathParser(normalized)
      val value = parser.parseExpression()
      if (parser.pos != normalized.length || value.isNaN() || value.isInfinite()) return null
      val bd = BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros()
      val plain = bd.toPlainString()
      if (plain == "-0") "0" else plain
    }
    .getOrNull()
}

private class MathParser(private val input: String) {
  var pos: Int = 0

  fun parseExpression(): Double {
    var x = parseTerm()
    while (pos < input.length) {
      when (input[pos]) {
        '+' -> {
          pos++
          x += parseTerm()
        }
        '-' -> {
          pos++
          x -= parseTerm()
        }
        else -> return x
      }
    }
    return x
  }

  private fun parseTerm(): Double {
    var x = parsePower()
    while (pos < input.length) {
      when (input[pos]) {
        '*' -> {
          pos++
          x *= parsePower()
        }
        '/' -> {
          pos++
          val denom = parsePower()
          if (denom == 0.0) return Double.NaN
          x /= denom
        }
        '%' -> {
          pos++
          val denom = parsePower()
          if (denom == 0.0) return Double.NaN
          x %= denom
        }
        else -> return x
      }
    }
    return x
  }

  private fun parsePower(): Double {
    val base = parseFactor()
    if (pos < input.length && input[pos] == '^') {
      pos++
      return base.pow(parsePower())
    }
    return base
  }

  private fun parseFactor(): Double {
    if (pos < input.length && input[pos] == '+') {
      pos++
      return parseFactor()
    }
    if (pos < input.length && input[pos] == '-') {
      pos++
      return -parseFactor()
    }
    if (pos < input.length && input[pos] == '(') {
      pos++
      val inner = parseExpression()
      if (pos >= input.length || input[pos] != ')') {
        throw IllegalArgumentException("Unmatched parenthesis")
      }
      pos++
      return inner
    }
    val start = pos
    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
      pos++
    }
    if (pos == start) throw IllegalArgumentException("Unexpected char")
    return input.substring(start, pos).toDouble()
  }
}

suspend fun queryDeviceContacts(
  context: Context,
  query: String,
  limit: Int = 6,
): List<UniversalSearchResult.ContactResult> =
  withContext(Dispatchers.IO) {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || !hasContactsPermission(context)) return@withContext emptyList()

    val results = mutableListOf<UniversalSearchResult.ContactResult>()
    val seenKeys = HashSet<String>()
    val lower = trimmed.lowercase()

    runCatching {
      val uri =
        Uri.withAppendedPath(
          ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI,
          Uri.encode(trimmed),
        )
      val projection =
        arrayOf(
          ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
          ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
          ContactsContract.CommonDataKinds.Phone.NUMBER,
          ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
        )
      context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
        val nameIdx =
          cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
        val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val lookupIdx =
          cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
        while (cursor.moveToNext() && results.size < limit) {
          val cid = cursor.getLong(idIdx)
          val name = cursor.getString(nameIdx)?.trim().orEmpty()
          if (name.isEmpty()) continue
          val number = cursor.getString(numIdx)?.trim()
          val lookup = cursor.getString(lookupIdx)
          val dedupKey = "$cid:${number.orEmpty()}"
          if (!seenKeys.add(dedupKey)) continue
          val lookupUri =
            lookup?.let { ContactsContract.Contacts.getLookupUri(cid, it)?.toString() }
          results +=
            UniversalSearchResult.ContactResult(
              contactId = cid,
              displayName = name,
              phoneNumber = number,
              lookupUriString = lookupUri,
              score = matchScore(lower, name, listOfNotNull(number)),
            )
        }
      }

      if (results.size < limit) {
        val contactsUri =
          Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(trimmed))
        val contactProj =
          arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.LOOKUP_KEY,
          )
        context.contentResolver.query(contactsUri, contactProj, null, null, null)?.use { cursor ->
          val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
          val nameIdx =
            cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
          val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
          while (cursor.moveToNext() && results.size < limit) {
            val cid = cursor.getLong(idIdx)
            val name = cursor.getString(nameIdx)?.trim().orEmpty()
            if (name.isEmpty() || results.any { it.contactId == cid }) continue
            val lookup = cursor.getString(lookupIdx)
            val lookupUri =
              lookup?.let { ContactsContract.Contacts.getLookupUri(cid, it)?.toString() }
            results +=
              UniversalSearchResult.ContactResult(
                contactId = cid,
                displayName = name,
                phoneNumber = null,
                lookupUriString = lookupUri,
                score = matchScore(lower, name),
              )
          }
        }
      }
    }

    results.sortedByDescending { it.score }
  }

fun performUniversalSearch(
  query: String,
  categoryFilter: SearchResultCategory,
  config: EdgeLauncherConfig,
  installedApps: List<InstalledAppInfo>,
  pages: List<GridPageWithShortcuts>,
  settingsCatalog: List<SystemSettingTarget>,
  contacts: List<UniversalSearchResult.ContactResult>,
  appsRepository: InstalledAppsRepository,
  hasContactsPerm: Boolean,
): List<UniversalSearchResult> {
  val trimmed = query.trim()
  val qLower = trimmed.lowercase()
  val matchesCategory: (SearchResultCategory) -> Boolean = { cat ->
    categoryFilter == SearchResultCategory.ALL || categoryFilter == cat
  }

  // Empty query -> clean curated launchpad suggestions across enabled categories
  if (trimmed.isEmpty()) {
    val suggestions = mutableListOf<UniversalSearchResult>()
    if (config.searchIncludeApps && matchesCategory(SearchResultCategory.APPS)) {
      installedApps.take(4).forEachIndexed { idx, app ->
        suggestions += UniversalSearchResult.AppResult(app, score = 100 - idx)
      }
    }
    if (config.searchIncludeShortcuts && matchesCategory(SearchResultCategory.SHORTCUTS)) {
      pages.firstOrNull()?.let { page ->
        page.shortcuts.take(3).forEachIndexed { idx, item ->
          suggestions += UniversalSearchResult.ShortcutResult(item, page.page.title, score = 90 - idx)
        }
      }
    }
    if (config.searchIncludeSettings && matchesCategory(SearchResultCategory.SETTINGS)) {
      settingsCatalog.take(3).forEachIndexed { idx, target ->
        val instant =
          target.systemActionId?.let { appsRepository.isInstantSystemActionId(it) } == true
        suggestions += UniversalSearchResult.SettingResult(target, instant, score = 80 - idx)
      }
    }
    if (
      config.searchIncludeContacts &&
        !hasContactsPerm &&
        matchesCategory(SearchResultCategory.CONTACTS)
    ) {
      suggestions += UniversalSearchResult.OpenContactsAppResult("", score = 70)
    }
    return suggestions
  }

  val results = mutableListOf<UniversalSearchResult>()

  // Instant Math & Phone Dialer ("Tools")
  if (config.searchIncludeCalculator && matchesCategory(SearchResultCategory.TOOLS)) {
    evaluateMathExpression(trimmed)?.let { mathValue ->
      results += UniversalSearchResult.MathResult(trimmed, mathValue, score = 165)
    }
    if (looksLikePhoneNumber(trimmed)) {
      results += UniversalSearchResult.DialResult(trimmed, score = 155)
    }
  }

  // Installed Apps
  if (config.searchIncludeApps && matchesCategory(SearchResultCategory.APPS)) {
    installedApps.forEach { app ->
      val score = matchScore(qLower, app.label, listOf(app.packageName))
      if (score > 0) {
        results += UniversalSearchResult.AppResult(app, score + 10)
      }
    }
  }

  // User Grid Shortcuts
  if (config.searchIncludeShortcuts && matchesCategory(SearchResultCategory.SHORTCUTS)) {
    pages.forEach { pageWithShortcuts ->
      pageWithShortcuts.shortcuts.forEach { item ->
        val score = matchScore(qLower, item.label, listOf(item.targetUri, pageWithShortcuts.page.title))
        if (score > 0) {
          results += UniversalSearchResult.ShortcutResult(item, pageWithShortcuts.page.title, score + 6)
        }
      }
    }
  }

  // Contacts
  if (config.searchIncludeContacts && matchesCategory(SearchResultCategory.CONTACTS)) {
    if (hasContactsPerm) {
      results += contacts
    } else if (categoryFilter == SearchResultCategory.CONTACTS || contacts.isEmpty()) {
      results += UniversalSearchResult.OpenContactsAppResult(trimmed, score = 38)
    }
  }

  // System Settings & Actions
  if (config.searchIncludeSettings && matchesCategory(SearchResultCategory.SETTINGS)) {
    settingsCatalog.forEach { target ->
      val score = matchScore(qLower, target.label, target.keywords)
      if (score > 0) {
        val instant =
          target.systemActionId?.let { appsRepository.isInstantSystemActionId(it) } == true
        results += UniversalSearchResult.SettingResult(target, instant, score)
      }
    }
  }

  // Web & Direct URL
  if (config.searchIncludeWeb && matchesCategory(SearchResultCategory.WEB)) {
    val isUrl = looksLikeUrl(trimmed)
    results +=
      UniversalSearchResult.WebResult(
        queryOrUrl = trimmed,
        isDirectUrl = isUrl,
        engine = config.searchWebEngine,
        score = if (isUrl) 130 else 28,
      )
  }

  return results
    .sortedWith(compareByDescending<UniversalSearchResult> { it.score }.thenBy { it.title.lowercase() })
    .take(18)
}

fun executeSearchResult(
  context: Context,
  result: UniversalSearchResult,
  appsRepository: InstalledAppsRepository,
  autoCloseOnLaunch: Boolean,
): SearchExecutionOutcome {
  return when (result) {
    is UniversalSearchResult.AppResult -> {
      val intent =
        if (result.app.activityName.isNotEmpty()) {
          Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(result.app.packageName, result.app.activityName)
          }
        } else {
          context.packageManager.getLaunchIntentForPackage(result.app.packageName)
        }
      if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { context.startActivity(intent) }
      }
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
    }
    is UniversalSearchResult.ShortcutResult -> {
      val isInstant = appsRepository.isInstantSystemAction(result.item)
      appsRepository.launchShortcut(result.item)
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch && !isInstant)
    }
    is UniversalSearchResult.SettingResult -> {
      val sysId = result.target.systemActionId
      if (sysId != null) {
        appsRepository.executeSystemActionById(sysId)
        SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch && !result.isInstant)
      } else {
        val action = result.target.intentAction ?: Settings.ACTION_SETTINGS
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
          runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
          }
        }
        SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
      }
    }
    is UniversalSearchResult.ContactResult -> {
      val viewIntent =
        result.lookupUriString?.let { uriStr ->
          Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
          ?: result.phoneNumber?.let { phone ->
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          ?: Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(viewIntent) }
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
    }
    is UniversalSearchResult.WebResult -> {
      val uri =
        if (result.isDirectUrl) {
          val normalized =
            if (
              result.queryOrUrl.startsWith("http://", ignoreCase = true) ||
                result.queryOrUrl.startsWith("https://", ignoreCase = true)
            ) {
              result.queryOrUrl
            } else {
              "https://${result.queryOrUrl}"
            }
          Uri.parse(normalized)
        } else {
          Uri.parse("${result.engine.queryUrlPrefix}${Uri.encode(result.queryOrUrl)}")
        }
      val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
    }
    is UniversalSearchResult.MathResult -> {
      runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Math result", result.formattedValue))
      }
      SearchExecutionOutcome(shouldDismissOverlay = false, copiedText = result.formattedValue)
    }
    is UniversalSearchResult.DialResult -> {
      val intent =
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(result.phoneNumber)}"))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
    }
    is UniversalSearchResult.OpenContactsAppResult -> {
      val intent =
        Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }
      SearchExecutionOutcome(shouldDismissOverlay = autoCloseOnLaunch)
    }
  }
}
