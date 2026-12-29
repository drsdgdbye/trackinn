package pro.drsdgdbye.trackinn

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        context.deleteDatabase(TEST_DB)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(TEST_DB)
    }

    @Test
    fun migrate1To2_dropsDailyGoalsAndPreservesUserData() {
        createDatabaseV1().use { db ->
            db.execSQL(
                "INSERT INTO products (name, category, unit, caloriesPer100, proteinPer100, fatPer100, carbsPer100) " +
                    "VALUES ('Oatmeal', 'cereal', 'GRAM', 350, 12, 6, 60)"
            )
            db.execSQL("INSERT INTO meals (type, date) VALUES ('BREAKFAST', 1750000000000)")
            db.execSQL(
                "INSERT INTO meal_items (mealId, name, weight, calories) " +
                    "VALUES (1, 'Oatmeal', 100, 350)"
            )
            db.execSQL(
                "INSERT INTO tasks (title, isDone, position, createdAt, updatedAt) " +
                    "VALUES ('Buy milk', 0, 1, 1750000000000, 1750000000000)"
            )
            db.execSQL(
                "INSERT INTO meditation_sessions (startedAt, durationMinutes, wasCompleted) " +
                    "VALUES (1750000000000, 10, 1)"
            )
            db.execSQL("INSERT INTO daily_goals (date, caloriesGoal) VALUES (1750000000000, 2000)")
        }

        val roomDb = TrackinnDatabase.open(context, TEST_DB)

        val products = runBlocking { roomDb.productDao().getAll().first() }
        assertEquals(1, products.size)
        assertEquals("Oatmeal", products[0].name)

        val meals = runBlocking { roomDb.mealDao().getAll().first() }
        assertEquals(1, meals.size)
        val items = runBlocking { roomDb.mealDao().getItemsByMealIdList(meals[0].id) }
        assertEquals(1, items.size)
        assertEquals(350.0, items[0].calories, 1e-9)

        val tasks = runBlocking { roomDb.taskDao().getAll().first() }
        assertEquals(1, tasks.size)
        assertEquals("Buy milk", tasks[0].title)

        val sessions = runBlocking { roomDb.meditationSessionDao().getAll().first() }
        assertEquals(1, sessions.size)
        assertEquals(10, sessions[0].durationMinutes)

        roomDb.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'daily_goals'"
        ).use { cursor ->
            assertTrue("daily_goals must be dropped", !cursor.moveToFirst())
        }
        roomDb.close()
    }

    @Test
    fun migrate2To3_nullsOrphanReferencesAndPreservesData() {
        createDatabaseV1().use { db ->
            db.execSQL(
                "INSERT INTO products (name, category, unit, caloriesPer100, proteinPer100, fatPer100, carbsPer100) " +
                    "VALUES ('Chicken', 'meat', 'GRAM', 120, 25, 3, 0)"
            )
            db.execSQL("INSERT INTO composite_dishes (name, dishType, cookedWeightGrams) VALUES ('Soup', 'SOUP', 500)")
            db.execSQL("INSERT INTO meals (type, date) VALUES ('LUNCH', 1750000000000)")
            db.execSQL(
                "INSERT INTO meal_items (mealId, productId, compositeDishId, name, weight, calories) " +
                    "VALUES (1, 1, 1, 'Soup', 250, 300)"
            )
            db.execSQL("INSERT INTO composite_dish_ingredients (dishId, productId, quantity, position) VALUES (1, 1, 200, 0)")
        }

        val roomDb = TrackinnDatabase.open(context, TEST_DB)

        val product = runBlocking { roomDb.productDao().getById(1) }!!
        val dish = runBlocking { roomDb.compositeDishDao().getById(1) }!!
        val meal = runBlocking { roomDb.mealDao().getAll().first() }[0]
        runBlocking {
            val ingredient = roomDb.compositeDishDao().getIngredientsList(dish.id).single()
            assertEquals(product.id, ingredient.productId)
            val item = roomDb.mealDao().getItemsByMealIdList(meal.id).single()
            assertEquals(product.id, item.productId)
            roomDb.productDao().update(product.copy(caloriesPer100 = 120.5, proteinPer100 = 25.75))
            assertEquals(25.75, roomDb.productDao().getById(product.id)!!.proteinPer100, 0.0)
            roomDb.mealDao().updateItem(item.copy(fat = 2.75, carbs = 1.25))
            assertEquals(2.75, roomDb.mealDao().getItemsByMealIdList(meal.id).single().fat, 0.0)
        }

        // Deleting the product must null the references, not crash and not delete rows.
        runBlocking { roomDb.productDao().delete(product) }

        val ingredientsAfterProductDelete =
            runBlocking { roomDb.compositeDishDao().getIngredientsList(dish.id) }
        assertEquals(1, ingredientsAfterProductDelete.size)
        assertEquals(null, ingredientsAfterProductDelete[0].productId)

        val itemsAfterProductDelete = runBlocking { roomDb.mealDao().getItemsByMealIdList(meal.id) }
        assertEquals(1, itemsAfterProductDelete.size)
        assertEquals("Soup", itemsAfterProductDelete[0].name)
        assertEquals(300.0, itemsAfterProductDelete[0].calories, 1e-9)
        assertEquals(null, itemsAfterProductDelete[0].productId)
        assertEquals(dish.id, itemsAfterProductDelete[0].compositeDishId)

        // Deleting the dish must null the meal_item reference (its ingredients cascade-delete).
        runBlocking { roomDb.compositeDishDao().delete(dish) }

        val itemsAfterDishDelete = runBlocking { roomDb.mealDao().getItemsByMealIdList(meal.id) }
        assertEquals(1, itemsAfterDishDelete.size)
        assertEquals("Soup", itemsAfterDishDelete[0].name)
        assertEquals(300.0, itemsAfterDishDelete[0].calories, 1e-9)
        assertEquals(null, itemsAfterDishDelete[0].compositeDishId)
        assertEquals(null, itemsAfterDishDelete[0].productId)

        roomDb.close()
    }

    @Test
    fun migrate4To5_addsMacroColumnsWithDefaults() {
        createDatabaseV4().use { db ->
            db.execSQL("INSERT INTO meals (type, date) VALUES ('BREAKFAST', 1750000000000)")
            db.execSQL(
                "INSERT INTO meal_items (mealId, name, weight, calories) " +
                    "VALUES (1, 'Oatmeal', 100, 350)"
            )
        }

        val roomDb = TrackinnDatabase.open(context, TEST_DB)
        assertEquals(0, runBlocking { roomDb.weightEntryDao().getCount() })

        val items = runBlocking {
            val meals = roomDb.mealDao().getAll().first()
            roomDb.mealDao().getItemsByMealIdList(meals[0].id)
        }
        assertEquals(1, items.size)
        assertEquals(350.0, items[0].calories, 1e-9)
        assertEquals(0.0, items[0].proteinPer100, 1e-9)
        assertEquals(0.0, items[0].fatPer100, 1e-9)
        assertEquals(0.0, items[0].carbsPer100, 1e-9)
        assertEquals(0.0, items[0].protein, 1e-9)
        assertEquals(0.0, items[0].fat, 1e-9)
        assertEquals(0.0, items[0].carbs, 1e-9)
        assertEquals(false, items[0].milliliters)
        runBlocking { roomDb.mealDao().updateItem(items[0].copy(milliliters = true)) }
        assertTrue(runBlocking { roomDb.mealDao().getItemsByMealIdList(items[0].mealId).single().milliliters })

        roomDb.close()
    }

    @Test
    fun migrate10To11_keepsMeasurementsAndAllowsIndependentEdits() = runBlocking {
        TrackinnDatabase.open(context, TEST_DB).also { room ->
            val db = room.openHelper.writableDatabase
            db.execSQL("DROP TABLE body_measurements")
            db.execSQL("DROP TABLE products")
            db.execSQL("""CREATE TABLE products (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                category TEXT, unit TEXT NOT NULL, caloriesPer100 REAL NOT NULL, proteinPer100 REAL NOT NULL,
                fatPer100 REAL NOT NULL, carbsPer100 REAL NOT NULL, lastModified INTEGER NOT NULL, barcode TEXT)""")
            db.execSQL("CREATE UNIQUE INDEX index_products_barcode ON products(barcode)")
            db.execSQL("CREATE TABLE weight_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, weightKg REAL NOT NULL, recordedAt INTEGER NOT NULL)")
            db.execSQL("INSERT INTO weight_entries VALUES(57, 82.45, 1700000000000)")
            db.version = 10
            room.close()
        }
        val room = TrackinnDatabase.open(context, TEST_DB)
        try {
            val repo = pro.drsdgdbye.trackinn.data.repository.WeightEntryRepositoryImpl(room.weightEntryDao())
            val original = repo.getAll().first().single()
            assertEquals(57L, original.id)
            assertEquals(82.45, original.value, 0.0)
            assertEquals("WEIGHT", original.type.name)
            assertEquals(1700000000000L, original.recordedAt)
            val id = repo.add(pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType.WAIST, 93.0)
            repo.update(id, 91.5)
            assertEquals(91.5, repo.getAll().first().first().value, 0.0)
            repo.delete(id)
            assertEquals(original, repo.getAll().first().single())
        } finally { room.close() }
    }

    @Test
    fun hiddenWaistSurvivesBackupRestore() = runBlocking {
        val settings = object : pro.drsdgdbye.trackinn.domain.settings.repository.SettingsRepository {
            override val foodQueries = kotlinx.coroutines.flow.MutableStateFlow(listOf("молоко", "овсянка"))
            override suspend fun updateFoodQueries(transform: (List<String>) -> List<String>) {
                foodQueries.value = transform(foodQueries.value)
            }
            override suspend fun setLanguage(lang: String?) { settings.value = settings.value.copy(language = lang) }
            override val settings = kotlinx.coroutines.flow.MutableStateFlow(pro.drsdgdbye.trackinn.domain.settings.model.AppSettings())
            override suspend fun setWaist(enabled: Boolean, target: Float) {
                settings.value = settings.value.copy(waistEnabled = enabled, waistTarget = target)
            }
            override suspend fun setCaloriesDailyGoal(goal: Int) = Unit
            override suspend fun setMacroGoal(goal: pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal) = Unit
            override suspend fun setTheme(mode: pro.drsdgdbye.trackinn.domain.settings.model.ThemeMode) = Unit
            override suspend fun setColorTheme(theme: pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme) = Unit
            override suspend fun setModuleEnabled(module: String, enabled: Boolean) = Unit
            override suspend fun setWeightTarget(target: Float) = Unit
            override suspend fun setWeightWeighInDay(day: Int) = Unit
        }
        val room = TrackinnDatabase.open(context, TEST_DB)
        try {
            val backup = pro.drsdgdbye.trackinn.data.export.BackupRepositoryImpl(room, settings)
            val dao = room.weightEntryDao()
            dao.insert(pro.drsdgdbye.trackinn.data.db.entity.WeightEntryEntity(1, 81.2, "WEIGHT", 100))
            dao.insert(pro.drsdgdbye.trackinn.data.db.entity.WeightEntryEntity(2, 92.4, "WAIST", 200))
            settings.setWaist(false, 85.5f)
            val original = dao.getAll().first()
            val json = backup.exportToJson()
            settings.setLanguage("en")
            settings.foodQueries.value = emptyList()
            dao.deleteAll()
            settings.setWaist(true, 0f)
            backup.importFromJson(json).getOrThrow()
            assertEquals(original, dao.getAll().first())
            assertEquals(null, settings.settings.value.language)
            assertEquals(listOf("молоко", "овсянка"), settings.foodQueries.value)
            assertEquals(false, settings.settings.first().waistEnabled)
            assertEquals(85.5f, settings.settings.first().waistTarget, 0f)
            val catalog = """[{"name":"Молоко","unit":"ML","barcode":"4606068695224","category":"Milk",
                "caloriesPer100":60.5,"proteinPer100":3.1,"fatPer100":3.2,"carbsPer100":4.7},
                {"name":"Рис","caloriesPer100":131,"proteinPer100":3,"fatPer100":0,"carbsPer100":28}]"""
            assertEquals(2, backup.importProductsFromJson(catalog).getOrThrow().added)
            val exported = backup.exportProductsToJson()
            assertTrue(!exported.contains("lastModified") && !exported.contains("\"id\""))
            assertTrue(backup.importFromJson(exported).isFailure)
            assertEquals(original, dao.getAll().first())
            room.productDao().deleteAll()
            assertEquals(2, backup.importProductsFromJson(exported).getOrThrow().added)
            assertEquals(exported, backup.exportProductsToJson())
            assertEquals(0, backup.importProductsFromJson(catalog.replace("Рис", " рис ").replace("Молоко", "Milk")).getOrThrow().added)
            assertTrue(backup.importProductsFromJson(catalog.replace("Рис", "new").replace("fatPer100", "missing")).isFailure)
            assertTrue(backup.importProductsFromJson(json).isFailure)
            assertEquals(exported, backup.exportProductsToJson())
            assertEquals(original, dao.getAll().first())
            val mixed = catalog.replace("Рис", "Ошибка").replace("\"carbsPer100\":28", "\"carbsPer100\":120")
                .replace("Молоко", "Напиток").replace("4606068695224", "").replace("60.5", "90.5")
            val result = backup.importProductsFromJson(mixed).getOrThrow()
            assertEquals(1, result.rejected)
            assertEquals(1, result.added)
            assertEquals(1, result.warnings)
        } finally { room.close() }
    }

    private fun createDatabaseV1(): SupportSQLiteDatabase {
        val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS tasks (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "title TEXT NOT NULL, " +
                                "isDone INTEGER NOT NULL, " +
                                "dueDate INTEGER, " +
                                "dueTime INTEGER, " +
                                "position INTEGER NOT NULL, " +
                                "createdAt INTEGER NOT NULL, " +
                                "updatedAt INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS products (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "category TEXT, " +
                                "unit TEXT NOT NULL, " +
                                "caloriesPer100 INTEGER NOT NULL, " +
                                "proteinPer100 INTEGER NOT NULL, " +
                                "fatPer100 INTEGER NOT NULL, " +
                                "carbsPer100 INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS composite_dishes (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "dishType TEXT NOT NULL, " +
                                "cookedWeightGrams INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS composite_dish_ingredients (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "dishId INTEGER NOT NULL, " +
                                "productId INTEGER NOT NULL, " +
                                "quantity INTEGER NOT NULL, " +
                                "position INTEGER NOT NULL, " +
                                "FOREIGN KEY(dishId) REFERENCES composite_dishes(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE NO ACTION)"
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_composite_dish_ingredients_dishId ON composite_dish_ingredients (dishId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_composite_dish_ingredients_productId ON composite_dish_ingredients (productId)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meals (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "type TEXT NOT NULL, " +
                                "date INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meal_items (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "mealId INTEGER NOT NULL, " +
                                "productId INTEGER, " +
                                "compositeDishId INTEGER, " +
                                "name TEXT NOT NULL, " +
                                "weight INTEGER NOT NULL, " +
                                "calories INTEGER NOT NULL, " +
                                "FOREIGN KEY(mealId) REFERENCES meals(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE NO ACTION, " +
                                "FOREIGN KEY(compositeDishId) REFERENCES composite_dishes(id) ON UPDATE NO ACTION ON DELETE NO ACTION)"
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_mealId ON meal_items (mealId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_productId ON meal_items (productId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_compositeDishId ON meal_items (compositeDishId)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS daily_goals (" +
                                "date INTEGER NOT NULL, " +
                                "caloriesGoal INTEGER NOT NULL, " +
                                "PRIMARY KEY(date))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meditation_sessions (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "startedAt INTEGER NOT NULL, " +
                                "durationMinutes INTEGER NOT NULL, " +
                                "completedAt INTEGER, " +
                                "wasCompleted INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS saved_timers (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "totalMinutes INTEGER NOT NULL, " +
                                "prepSeconds INTEGER NOT NULL, " +
                                "checkpointMinutes TEXT NOT NULL, " +
                                "startSound TEXT, " +
                                "endSound TEXT, " +
                                "checkpointSound TEXT, " +
                                "timerProgressColor TEXT NOT NULL, " +
                                "checkpointPassedColor TEXT NOT NULL, " +
                                "checkpointPendingColor TEXT NOT NULL, " +
                                "position INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

                    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        return openHelper.writableDatabase
    }

    private fun createDatabaseV4(): SupportSQLiteDatabase {
        val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS tasks (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "title TEXT NOT NULL, " +
                                "isDone INTEGER NOT NULL, " +
                                "dueDate INTEGER, " +
                                "dueTime INTEGER, " +
                                "position INTEGER NOT NULL, " +
                                "createdAt INTEGER NOT NULL, " +
                                "updatedAt INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS products (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "category TEXT, " +
                                "unit TEXT NOT NULL, " +
                                "caloriesPer100 INTEGER NOT NULL, " +
                                "proteinPer100 INTEGER NOT NULL, " +
                                "fatPer100 INTEGER NOT NULL, " +
                                "carbsPer100 INTEGER NOT NULL, " +
                                "lastModified INTEGER NOT NULL DEFAULT 0)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS composite_dishes (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "dishType TEXT NOT NULL, " +
                                "cookedWeightGrams INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS composite_dish_ingredients (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "dishId INTEGER NOT NULL, " +
                                "productId INTEGER, " +
                                "quantity INTEGER NOT NULL, " +
                                "position INTEGER NOT NULL, " +
                                "FOREIGN KEY(dishId) REFERENCES composite_dishes(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL)"
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_composite_dish_ingredients_dishId ON composite_dish_ingredients (dishId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_composite_dish_ingredients_productId ON composite_dish_ingredients (productId)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meals (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "type TEXT NOT NULL, " +
                                "date INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meal_items (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "mealId INTEGER NOT NULL, " +
                                "productId INTEGER, " +
                                "compositeDishId INTEGER, " +
                                "name TEXT NOT NULL, " +
                                "weight INTEGER NOT NULL, " +
                                "calories INTEGER NOT NULL, " +
                                "FOREIGN KEY(mealId) REFERENCES meals(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                                "FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL, " +
                                "FOREIGN KEY(compositeDishId) REFERENCES composite_dishes(id) ON UPDATE NO ACTION ON DELETE SET NULL)"
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_mealId ON meal_items (mealId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_productId ON meal_items (productId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_items_compositeDishId ON meal_items (compositeDishId)")
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS meditation_sessions (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "startedAt INTEGER NOT NULL, " +
                                "durationMinutes INTEGER NOT NULL, " +
                                "completedAt INTEGER, " +
                                "wasCompleted INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS saved_timers (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, " +
                                "totalMinutes INTEGER NOT NULL, " +
                                "prepSeconds INTEGER NOT NULL, " +
                                "checkpointMinutes TEXT NOT NULL, " +
                                "startSound TEXT, " +
                                "endSound TEXT, " +
                                "checkpointSound TEXT, " +
                                "timerProgressColor TEXT NOT NULL, " +
                                "checkpointPassedColor TEXT NOT NULL, " +
                                "checkpointPendingColor TEXT NOT NULL, " +
                                "position INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

                    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        return openHelper.writableDatabase
    }

    companion object {
        private const val TEST_DB = "migration-test.db"
    }
}
