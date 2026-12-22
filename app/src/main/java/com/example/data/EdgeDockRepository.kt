package com.example.data

import android.content.Context
import com.example.data.apps.InstalledAppsRepository
import com.example.data.db.EdgeDockDatabase
import com.example.data.db.GridPageEntity
import com.example.data.db.ShortcutDao
import com.example.data.db.toDomain
import com.example.data.db.toEntity
import com.example.data.prefs.EdgeConfigRepository
import com.example.model.GridPage
import com.example.model.GridPageWithShortcuts
import com.example.model.IconSourceType
import com.example.model.InstalledAppInfo
import com.example.model.ShortcutItem
import com.example.model.ShortcutType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EdgeDockRepository(
  private val dao: ShortcutDao,
  val appsRepository: InstalledAppsRepository,
  val configRepository: EdgeConfigRepository,
) {
  val pagesFlow: Flow<List<GridPageWithShortcuts>> =
    dao.observePagesWithShortcuts().map { list -> list.map { it.toDomain() } }

  suspend fun ensureSeededIfEmpty() {
    if (dao.getPageCount() > 0) return

    val quickPageId =
      dao.insertPage(GridPageEntity(title = "Quick Apps", iconKey = "bolt", orderIndex = 0))
    val toolsPageId =
      dao.insertPage(GridPageEntity(title = "System & Web", iconKey = "tune", orderIndex = 1))

    val installedApps = appsRepository.getInstalledLaunchableApps()
    val starterApps = installedApps.take(6)

    val starterShortcuts =
      if (starterApps.isNotEmpty()) {
        starterApps.mapIndexed { idx, app ->
          ShortcutItem(
            pageId = quickPageId,
            orderIndex = idx,
            label = app.label,
            type = ShortcutType.APP,
            targetPackage = app.packageName,
            targetActivity = app.activityName,
            iconSource = IconSourceType.APP_DEFAULT,
          )
        }
      } else {
        appsRepository.systemActions.take(4).mapIndexed { idx, action ->
          ShortcutItem(
            pageId = quickPageId,
            orderIndex = idx,
            label = action.label,
            type = ShortcutType.SYSTEM_ACTION,
            targetUri = action.actionId,
            iconSource = IconSourceType.PIXEL_PACK,
            iconPackKey = action.defaultIconKey,
            iconBgColor = action.defaultBgHex,
            iconTintColor = action.defaultTintHex,
          )
        }
      }

    val toolShortcuts =
      appsRepository.systemActions.take(6).mapIndexed { idx, action ->
        ShortcutItem(
          pageId = toolsPageId,
          orderIndex = idx,
          label = action.label,
          type = ShortcutType.SYSTEM_ACTION,
          targetUri = action.actionId,
          iconSource = IconSourceType.PIXEL_PACK,
          iconPackKey = action.defaultIconKey,
          iconBgColor = action.defaultBgHex,
          iconTintColor = action.defaultTintHex,
        )
      }

    dao.insertShortcuts((starterShortcuts + toolShortcuts).map { it.toEntity() })
  }

  suspend fun addPage(title: String, iconKey: String, currentPageCount: Int): Long {
    val cleanTitle = title.trim().ifEmpty { "Page ${currentPageCount + 1}" }
    return dao.insertPage(
      GridPageEntity(title = cleanTitle, iconKey = iconKey, orderIndex = currentPageCount)
    )
  }

  suspend fun renamePage(page: GridPage, newTitle: String) {
    val clean = newTitle.trim()
    if (clean.isEmpty()) return
    dao.updatePage(page.copy(title = clean).toEntity())
  }

  suspend fun deletePage(pageId: Long) {
    dao.deletePageById(pageId)
  }

  suspend fun addAppShortcut(pageId: Long, app: InstalledAppInfo) {
    val nextIndex = dao.getMaxOrderIndex(pageId) + 1
    dao.insertShortcut(
      ShortcutItem(
          pageId = pageId,
          orderIndex = nextIndex,
          label = app.label,
          type = ShortcutType.APP,
          targetPackage = app.packageName,
          targetActivity = app.activityName,
          iconSource = IconSourceType.APP_DEFAULT,
          monogramText = app.label.take(2).uppercase(),
        )
        .toEntity()
    )
  }

  suspend fun addSystemActionShortcut(
    pageId: Long,
    actionId: String,
    label: String,
    iconKey: String,
    bgHex: Long,
    tintHex: Long,
  ) {
    val nextIndex = dao.getMaxOrderIndex(pageId) + 1
    dao.insertShortcut(
      ShortcutItem(
          pageId = pageId,
          orderIndex = nextIndex,
          label = label,
          type = ShortcutType.SYSTEM_ACTION,
          targetUri = actionId,
          iconSource = IconSourceType.PIXEL_PACK,
          iconPackKey = iconKey,
          iconBgColor = bgHex,
          iconTintColor = tintHex,
          monogramText = label.take(2).uppercase(),
        )
        .toEntity()
    )
  }

  suspend fun addWebShortcut(pageId: Long, label: String, url: String) {
    val nextIndex = dao.getMaxOrderIndex(pageId) + 1
    dao.insertShortcut(
      ShortcutItem(
          pageId = pageId,
          orderIndex = nextIndex,
          label = label.trim().ifEmpty { "Web Link" },
          type = ShortcutType.WEB_URL,
          targetUri = url.trim(),
          iconSource = IconSourceType.PIXEL_PACK,
          iconPackKey = "globe",
          iconBgColor = 0xFF1D2C44,
          iconTintColor = 0xFF8AB4F8,
          monogramText = label.trim().take(2).uppercase().ifEmpty { "WB" },
        )
        .toEntity()
    )
  }

  suspend fun updateShortcut(item: ShortcutItem) {
    dao.updateShortcut(item.toEntity())
  }

  suspend fun deleteShortcut(shortcutId: Long) {
    dao.deleteShortcutById(shortcutId)
  }

  suspend fun moveShortcut(shortcuts: List<ShortcutItem>, fromIndex: Int, toIndex: Int) {
    if (fromIndex !in shortcuts.indices || toIndex !in shortcuts.indices || fromIndex == toIndex) {
      return
    }
    val mutable = shortcuts.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    val reindexed = mutable.mapIndexed { index, item -> item.copy(orderIndex = index).toEntity() }
    dao.updateShortcuts(reindexed)
  }
}

object EdgeDockGraph {
  @Volatile private var repository: EdgeDockRepository? = null

  fun getRepository(context: Context): EdgeDockRepository =
    repository
      ?: synchronized(this) {
        repository
          ?: run {
            val appCtx = context.applicationContext
            val db = EdgeDockDatabase.getInstance(appCtx)
            EdgeDockRepository(
              dao = db.shortcutDao(),
              appsRepository = InstalledAppsRepository(appCtx),
              configRepository = EdgeConfigRepository(appCtx),
            )
          }
            .also { repository = it }
      }
}
