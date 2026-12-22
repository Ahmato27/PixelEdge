package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShortcutDao {
  @Transaction
  @Query("SELECT * FROM grid_pages ORDER BY orderIndex ASC")
  fun observePagesWithShortcuts(): Flow<List<GridPageWithShortcutsRelation>>

  @Query("SELECT COUNT(*) FROM grid_pages")
  suspend fun getPageCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPage(page: GridPageEntity): Long

  @Update
  suspend fun updatePage(page: GridPageEntity)

  @Query("DELETE FROM grid_pages WHERE id = :pageId")
  suspend fun deletePageById(pageId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShortcut(shortcut: ShortcutEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShortcuts(shortcuts: List<ShortcutEntity>)

  @Update
  suspend fun updateShortcut(shortcut: ShortcutEntity)

  @Update
  suspend fun updateShortcuts(shortcuts: List<ShortcutEntity>)

  @Query("DELETE FROM shortcuts WHERE id = :shortcutId")
  suspend fun deleteShortcutById(shortcutId: Long)

  @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM shortcuts WHERE pageId = :pageId")
  suspend fun getMaxOrderIndex(pageId: Long): Int
}
