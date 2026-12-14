package pro.drsdgdbye.trackinn.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // DROP TABLE products обнулит внешние ссылки. Сохраняем их до замены таблицы.
        db.execSQL("CREATE TEMP TABLE ingredient_links(id INTEGER PRIMARY KEY, productId INTEGER NOT NULL)")
        db.execSQL("INSERT INTO ingredient_links SELECT id, productId FROM composite_dish_ingredients WHERE productId IS NOT NULL")
        db.execSQL("CREATE TEMP TABLE old_items AS SELECT * FROM meal_items")
        db.execSQL("CREATE TEMP TABLE old_sequences AS SELECT name, seq FROM sqlite_sequence WHERE name IN ('products', 'meal_items')")
        db.execSQL("DROP TABLE meal_items")
        db.execSQL("""CREATE TABLE products_new (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, category TEXT, unit TEXT NOT NULL,
            caloriesPer100 REAL NOT NULL, proteinPer100 REAL NOT NULL, fatPer100 REAL NOT NULL,
            carbsPer100 REAL NOT NULL, lastModified INTEGER NOT NULL)""")
        db.execSQL("""INSERT INTO products_new SELECT id, name, category, unit, caloriesPer100,
            proteinPer100, fatPer100, carbsPer100, lastModified FROM products""")
        db.execSQL("DROP TABLE products")
        db.execSQL("ALTER TABLE products_new RENAME TO products")
        db.execSQL("""UPDATE composite_dish_ingredients SET productId =
            (SELECT productId FROM ingredient_links WHERE id = composite_dish_ingredients.id)
            WHERE id IN (SELECT id FROM ingredient_links)""")
        db.execSQL("""CREATE TABLE meal_items (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, mealId INTEGER NOT NULL, productId INTEGER,
            compositeDishId INTEGER, name TEXT NOT NULL, weight INTEGER NOT NULL, calories REAL NOT NULL,
            proteinPer100 REAL NOT NULL, fatPer100 REAL NOT NULL, carbsPer100 REAL NOT NULL,
            protein REAL NOT NULL, fat REAL NOT NULL, carbs REAL NOT NULL, milliliters INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY(mealId) REFERENCES meals(id) ON DELETE CASCADE,
            FOREIGN KEY(productId) REFERENCES products(id) ON DELETE SET NULL,
            FOREIGN KEY(compositeDishId) REFERENCES composite_dishes(id) ON DELETE SET NULL)""")
        db.execSQL("""INSERT INTO meal_items SELECT id, mealId, productId, compositeDishId, name, weight, calories,
            proteinPer100, fatPer100, carbsPer100, protein, fat, carbs, milliliters FROM old_items""")
        for (column in listOf("mealId", "productId", "compositeDishId")) {
            db.execSQL("CREATE INDEX index_meal_items_$column ON meal_items($column)")
        }
        db.execSQL("DELETE FROM sqlite_sequence WHERE name IN (SELECT name FROM old_sequences)")
        db.execSQL("INSERT INTO sqlite_sequence(name, seq) SELECT name, seq FROM old_sequences")
        db.execSQL("DROP TABLE old_sequences")
        db.execSQL("DROP TABLE old_items")
        db.execSQL("DROP TABLE ingredient_links")
    }
}
