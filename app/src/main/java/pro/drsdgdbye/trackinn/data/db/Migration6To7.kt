package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Ранее порции вводились в граммах независимо от текущей единицы продукта.
        db.execSQL("ALTER TABLE meal_items ADD COLUMN milliliters INTEGER NOT NULL DEFAULT 0")
    }
}
