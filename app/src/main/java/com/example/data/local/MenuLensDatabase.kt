package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MenuEntity::class,
        DishItemEntity::class,
        CachedDishKnowledgeEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MenuLensDatabase : RoomDatabase() {
    abstract fun menuDao(): MenuDao

    companion object {
        @Volatile
        private var INSTANCE: MenuLensDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE scanned_menus ADD COLUMN rawOcrText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE scanned_menus ADD COLUMN translatedContent TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): MenuLensDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MenuLensDatabase::class.java,
                    "menu_lens_local.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
