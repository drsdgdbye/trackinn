package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE body_measurements (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, value REAL NOT NULL,
            type TEXT NOT NULL, recordedAt INTEGER NOT NULL)""")
        db.execSQL("""INSERT INTO body_measurements (id, value, type, recordedAt)
            SELECT id, weightKg, 'WEIGHT', recordedAt FROM weight_entries""")
        db.execSQL("DROP TABLE weight_entries")
    }
}
