package com.rzlabs.pricehub.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rzlabs.pricehub.model.ProductEntity

@Database(entities = [ProductEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun productDao(): ProductDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Schema unchanged between versions 1 and 2; explicit migration avoids wiping user data.
      }
    }

    fun getDatabase(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val appContext = context.applicationContext
        // Delete legacy pre-seeded database from earlier builds only if it still exists
        try {
          if (appContext.getDatabasePath("prism_price_hub_db").exists()) {
            appContext.deleteDatabase("prism_price_hub_db")
          }
        } catch (_: Exception) {
        }
        val instance = Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "price_hub_user_db"
        )
            .addMigrations(MIGRATION_1_2)
            .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
