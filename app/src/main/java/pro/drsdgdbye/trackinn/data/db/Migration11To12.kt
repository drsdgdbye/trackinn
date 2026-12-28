package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE products ADD COLUMN pieceSize REAL")
        // Сначала сохраняем обе дочерние таблицы: удаление блюд меняет внешние ссылки.
        db.execSQL("CREATE TEMP TABLE sequences12 AS SELECT name, seq FROM sqlite_sequence WHERE name IN ('meal_items','composite_dish_ingredients','composite_dishes')")
        for (table in listOf("meal_items", "composite_dish_ingredients", "composite_dishes")) {
            db.execSQL("CREATE TEMP TABLE old_$table AS SELECT * FROM $table")
            db.execSQL("DROP TABLE $table")
        }
        db.execSQL("""CREATE TABLE composite_dishes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            name TEXT NOT NULL, dishType TEXT NOT NULL, cookedWeightGrams REAL NOT NULL)""")
        db.execSQL("INSERT INTO composite_dishes SELECT id,name,dishType,cookedWeightGrams FROM old_composite_dishes")
        db.execSQL("""CREATE TABLE composite_dish_ingredients (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            dishId INTEGER NOT NULL, productId INTEGER, quantity REAL NOT NULL, position INTEGER NOT NULL,
            pieceSize REAL, pieceCount REAL,
            FOREIGN KEY(dishId) REFERENCES composite_dishes(id) ON DELETE CASCADE,
            FOREIGN KEY(productId) REFERENCES products(id) ON DELETE SET NULL)""")
        db.execSQL("INSERT INTO composite_dish_ingredients SELECT id,dishId,productId,quantity,position,NULL,NULL FROM old_composite_dish_ingredients")
        db.execSQL("""CREATE TABLE meal_items (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, mealId INTEGER NOT NULL, productId INTEGER,
            compositeDishId INTEGER, name TEXT NOT NULL, weight REAL NOT NULL, calories REAL NOT NULL,
            proteinPer100 REAL NOT NULL, fatPer100 REAL NOT NULL, carbsPer100 REAL NOT NULL,
            protein REAL NOT NULL, fat REAL NOT NULL, carbs REAL NOT NULL, milliliters INTEGER NOT NULL DEFAULT 0,
            pieceSize REAL, pieceCount REAL,
            FOREIGN KEY(mealId) REFERENCES meals(id) ON DELETE CASCADE,
            FOREIGN KEY(productId) REFERENCES products(id) ON DELETE SET NULL,
            FOREIGN KEY(compositeDishId) REFERENCES composite_dishes(id) ON DELETE SET NULL)""")
        db.execSQL("""INSERT INTO meal_items SELECT id, mealId, productId, compositeDishId, name, weight, calories,
            proteinPer100, fatPer100, carbsPer100, protein, fat, carbs, milliliters, NULL, NULL FROM old_meal_items""")
        for (column in listOf("mealId", "productId", "compositeDishId")) {
            db.execSQL("CREATE INDEX index_meal_items_$column ON meal_items($column)")
        }
        for (column in listOf("dishId", "productId")) {
            db.execSQL("CREATE INDEX index_composite_dish_ingredients_$column ON composite_dish_ingredients($column)")
        }
        db.execSQL("DELETE FROM sqlite_sequence WHERE name IN (SELECT name FROM sequences12)")
        db.execSQL("INSERT INTO sqlite_sequence(name,seq) SELECT name,seq FROM sequences12")
        for (table in listOf("old_meal_items", "old_composite_dish_ingredients", "old_composite_dishes", "sequences12")) db.execSQL("DROP TABLE $table")
    }
}
