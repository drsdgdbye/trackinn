package pro.drsdgdbye.trackinn.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meal_items",
    foreignKeys = [
        ForeignKey(
            entity = MealEntity::class,
            parentColumns = ["id"],
            childColumns = ["mealId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CompositeDishEntity::class,
            parentColumns = ["id"],
            childColumns = ["compositeDishId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("mealId"),
        Index("productId"),
        Index("compositeDishId")
    ]
)
data class MealItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealId: Long,
    val productId: Long? = null,
    val compositeDishId: Long? = null,
    val name: String,
    val weight: Double,
    val calories: Double,
    val proteinPer100: Double = 0.0,
    val fatPer100: Double = 0.0,
    val carbsPer100: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    val carbs: Double = 0.0,
    @androidx.room.ColumnInfo(defaultValue = "0") val milliliters: Boolean = false,
    val pieceSize: Double? = null,
    val pieceCount: Double? = null
)
