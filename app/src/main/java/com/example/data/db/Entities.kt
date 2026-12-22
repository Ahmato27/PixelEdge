package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.model.GridPage
import com.example.model.GridPageWithShortcuts
import com.example.model.IconSourceType
import com.example.model.ShortcutItem
import com.example.model.ShortcutType

@Entity(tableName = "grid_pages")
data class GridPageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val iconKey: String,
  val orderIndex: Int,
)

@Entity(
  tableName = "shortcuts",
  foreignKeys =
    [
      ForeignKey(
        entity = GridPageEntity::class,
        parentColumns = ["id"],
        childColumns = ["pageId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["pageId"])],
)
data class ShortcutEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val pageId: Long,
  val orderIndex: Int,
  val label: String,
  val type: String,
  val targetPackage: String,
  val targetActivity: String,
  val targetUri: String,
  val iconSource: String,
  val iconPackKey: String,
  val customImagePath: String,
  val monogramText: String,
  val iconBgColor: Long,
  val iconTintColor: Long,
  val openAsBubble: Boolean = false,
)

data class GridPageWithShortcutsRelation(
  @Embedded val page: GridPageEntity,
  @Relation(parentColumn = "id", entityColumn = "pageId")
  val shortcuts: List<ShortcutEntity>,
)

fun GridPageEntity.toDomain(): GridPage =
  GridPage(id = id, title = title, iconKey = iconKey, orderIndex = orderIndex)

fun GridPage.toEntity(): GridPageEntity =
  GridPageEntity(id = id, title = title, iconKey = iconKey, orderIndex = orderIndex)

fun ShortcutEntity.toDomain(): ShortcutItem =
  ShortcutItem(
    id = id,
    pageId = pageId,
    orderIndex = orderIndex,
    label = label,
    type = runCatching { ShortcutType.valueOf(type) }.getOrDefault(ShortcutType.APP),
    targetPackage = targetPackage,
    targetActivity = targetActivity,
    targetUri = targetUri,
    iconSource =
      runCatching { IconSourceType.valueOf(iconSource) }.getOrDefault(IconSourceType.APP_DEFAULT),
    iconPackKey = iconPackKey,
    customImagePath = customImagePath,
    monogramText = monogramText,
    iconBgColor = iconBgColor,
    iconTintColor = iconTintColor,
    openAsBubble = openAsBubble,
  )

fun ShortcutItem.toEntity(): ShortcutEntity =
  ShortcutEntity(
    id = id,
    pageId = pageId,
    orderIndex = orderIndex,
    label = label,
    type = type.name,
    targetPackage = targetPackage,
    targetActivity = targetActivity,
    targetUri = targetUri,
    iconSource = iconSource.name,
    iconPackKey = iconPackKey,
    customImagePath = customImagePath,
    monogramText = monogramText,
    iconBgColor = iconBgColor,
    iconTintColor = iconTintColor,
    openAsBubble = openAsBubble,
  )

fun GridPageWithShortcutsRelation.toDomain(): GridPageWithShortcuts =
  GridPageWithShortcuts(
    page = page.toDomain(),
    shortcuts = shortcuts.sortedBy { it.orderIndex }.map { it.toDomain() },
  )
