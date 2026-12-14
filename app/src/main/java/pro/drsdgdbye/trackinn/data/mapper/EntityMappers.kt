package pro.drsdgdbye.trackinn.data.mapper

import pro.drsdgdbye.trackinn.data.db.entity.*
import pro.drsdgdbye.trackinn.domain.calorie.model.CompositeDish
import pro.drsdgdbye.trackinn.domain.calorie.model.CompositeDishIngredient
import pro.drsdgdbye.trackinn.domain.calorie.model.Meal
import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.model.Product
import pro.drsdgdbye.trackinn.domain.meditation.model.MeditationSession
import pro.drsdgdbye.trackinn.domain.meditation.model.SavedTimer
import pro.drsdgdbye.trackinn.domain.todo.model.Task
import pro.drsdgdbye.trackinn.domain.weight.model.WeightEntry

internal fun CompositeDishIngredientEntity.toDomain() = CompositeDishIngredient(
    id = id,
    dishId = dishId,
    productId = productId,
    quantity = quantity,
    position = position
)

internal fun CompositeDishIngredient.toEntity() = CompositeDishIngredientEntity(
    id = id,
    dishId = dishId,
    productId = productId,
    quantity = quantity,
    position = position
)

internal fun MealEntity.toDomain() = Meal(
    id = id,
    type = type,
    date = date
)

internal fun CompositeDishEntity.toDomain() = CompositeDish(
    id = id,
    name = name,
    dishType = dishType,
    cookedWeightGrams = cookedWeightGrams
)

internal fun CompositeDish.toEntity() = CompositeDishEntity(
    id = id,
    name = name,
    dishType = dishType,
    cookedWeightGrams = cookedWeightGrams
)

internal fun SavedTimerEntity.toDomain() = SavedTimer(
    id = id,
    name = name,
    totalMinutes = totalMinutes,
    prepSeconds = prepSeconds,
    checkpointMinutes = checkpointMinutes,
    startSound = startSound,
    endSound = endSound,
    checkpointSound = checkpointSound,
    timerProgressColor = timerProgressColor,
    checkpointPassedColor = checkpointPassedColor,
    checkpointPendingColor = checkpointPendingColor,
    position = position
)

internal fun SavedTimer.toEntity() = SavedTimerEntity(
    id = id,
    name = name,
    totalMinutes = totalMinutes,
    prepSeconds = prepSeconds,
    checkpointMinutes = checkpointMinutes,
    startSound = startSound,
    endSound = endSound,
    checkpointSound = checkpointSound,
    timerProgressColor = timerProgressColor,
    checkpointPassedColor = checkpointPassedColor,
    checkpointPendingColor = checkpointPendingColor,
    position = position
)

internal fun WeightEntryEntity.toDomain() = WeightEntry(
    id = id,
    weightKg = weightKg,
    recordedAt = recordedAt
)

internal fun TaskEntity.toDomain() = Task(
    id = id,
    title = title,
    isDone = isDone,
    dueDate = dueDate,
    dueTime = dueTime,
    position = position,
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun Task.toEntity() = TaskEntity(
    id = id,
    title = title,
    isDone = isDone,
    dueDate = dueDate,
    dueTime = dueTime,
    position = position,
    createdAt = createdAt,
    updatedAt = updatedAt
)

internal fun MealItemEntity.toDomain() = MealItem(
    id = id,
    mealId = mealId,
    productId = productId,
    compositeDishId = compositeDishId,
    name = name,
    weight = weight,
    calories = calories,
    proteinPer100 = proteinPer100,
    fatPer100 = fatPer100,
    carbsPer100 = carbsPer100,
    protein = protein,
    fat = fat,
    carbs = carbs
)

internal fun MealItem.toEntity() = MealItemEntity(
    id = id,
    mealId = mealId,
    productId = productId,
    compositeDishId = compositeDishId,
    name = name,
    weight = weight,
    calories = calories,
    proteinPer100 = proteinPer100,
    fatPer100 = fatPer100,
    carbsPer100 = carbsPer100,
    protein = protein,
    fat = fat,
    carbs = carbs
)

internal fun MeditationSessionEntity.toDomain() = MeditationSession(
    id = id,
    startedAt = startedAt,
    durationMinutes = durationMinutes,
    completedAt = completedAt,
    wasCompleted = wasCompleted
)

internal fun MeditationSession.toEntity() = MeditationSessionEntity(
    id = id,
    startedAt = startedAt,
    durationMinutes = durationMinutes,
    completedAt = completedAt,
    wasCompleted = wasCompleted
)

internal fun ProductEntity.toDomain() = Product(
    id = id,
    name = name,
    category = category,
    unit = unit,
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    fatPer100 = fatPer100,
    carbsPer100 = carbsPer100,
    lastModified = lastModified
)

internal fun Product.toEntity() = ProductEntity(
    id = id,
    name = name,
    category = category,
    unit = unit,
    caloriesPer100 = caloriesPer100,
    proteinPer100 = proteinPer100,
    fatPer100 = fatPer100,
    carbsPer100 = carbsPer100,
    lastModified = lastModified
)
