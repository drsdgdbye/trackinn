package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Исправляем только подтверждённую карточку овсянки с ошибочным названием из каталога.
        db.execSQL("""UPDATE meal_items SET name = 'Овсянка' WHERE name = 'Russian'
            AND productId IN (SELECT id FROM products WHERE barcode = '4606068695224' AND name = 'Russian')""")
        db.execSQL("UPDATE products SET name = 'Овсянка' WHERE barcode = '4606068695224' AND name = 'Russian'")
    }
}
