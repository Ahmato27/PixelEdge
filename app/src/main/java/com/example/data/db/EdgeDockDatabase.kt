package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [GridPageEntity::class, ShortcutEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class EdgeDockDatabase : RoomDatabase() {
  abstract fun shortcutDao(): ShortcutDao

  companion object {
    @Volatile private var instance: EdgeDockDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE shortcuts ADD COLUMN openAsBubble INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    fun getInstance(context: Context): EdgeDockDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                EdgeDockDatabase::class.java,
                "edgedock_db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
  }
}
