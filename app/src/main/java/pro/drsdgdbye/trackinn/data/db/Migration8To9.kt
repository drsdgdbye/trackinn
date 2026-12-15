package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE products ADD COLUMN barcode TEXT")
        db.execSQL("CREATE UNIQUE INDEX index_products_barcode ON products(barcode)")
    }
}
