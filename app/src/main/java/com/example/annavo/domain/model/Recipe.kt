package com.example.annavo.domain.model

import com.example.annavo.core.utils.roundToDecimals
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val imageUrl: String?,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val ingredients: List<Ingredient>,
    val steps: List<RecipeStep>,
    val tags: List<RecipeTag>,
    val nutrition: NutritionInfo,
    val equipment: List<Equipment>,
    val source: RecipeSource,
    val createdAt: Long,
    val updatedAt: Long,
    val isSaved: Boolean = false,
    val isGenerated: Boolean = false,
    val isDailyPick: Boolean = false,
    val mealType: MealType? = null,
    val rating: Double = 0.0,
    val notes: List<String> = emptyList(),
    val cuisine: String = "",
    val missingIngredients: List<String> = emptyList(),
    val nutritionVerified: Boolean = true
) {
    val totalTimeMinutes: Int
        get() = prepTimeMinutes + cookTimeMinutes

    val difficulty: Difficulty
        get() = when {
            totalTimeMinutes <= 20 && steps.size <= 5 -> Difficulty.Easy
            totalTimeMinutes <= 45 && steps.size <= 8 -> Difficulty.Medium
            else -> Difficulty.Hard
        }

    fun fitsGoals(goals: NutritionGoals): Boolean = goals.fits(nutrition)
}

@Serializable
enum class Difficulty { Easy, Medium, Hard }

@Serializable
data class Ingredient(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: Unit,
    val notes: String? = null,
    val isOptional: Boolean = false,
    val foodGroup: FoodGroup? = null
) {
    val displayAmount: String
        get() = if (amount == amount.toInt().toDouble()) amount.toInt().toString() else amount.toString()
}

@Serializable
enum class Unit(
    val displayName: String,
    val abbreviation: String
) {
    GRAM("Gram", "g"),
    KILOGRAM("Kilogram", "kg"),
    MILLILITER("Milliliter", "ml"),
    LITER("Liter", "l"),
    TEASPOON("Teaspoon", "tsp"),
    TABLESPOON("Tablespoon", "tbsp"),
    CUP("Cup", "cup"),
    PIECE("Piece", "pc"),
    PINCH("Pinch", "pinch"),
    DASH("Dash", "dash"),
    TO_TASTE("To taste", "to taste")
}

@Serializable
enum class FoodGroup {
    PROTEIN, VEGETABLES, FRUITS, GRAINS, DAIRY, FATS, HERBS_SPICES, OTHER
}

@Serializable
data class RecipeStep(
    val order: Int,
    val instruction: String,
    val durationMinutes: Int? = null,
    val temperatureCelsius: Int? = null,
    val equipmentNeeded: List<String> = emptyList(),
    val tips: List<String> = emptyList()
)

@Serializable
enum class RecipeTag {
    VEGETARIAN, VEGAN, GLUTEN_FREE, DAIRY_FREE, NUT_FREE,
    LOW_CARB, KETO, PALEO, HIGH_PROTEIN, QUICK,
    MEAL_PREP, ONE_POT, NO_COOK, BUDGET_FRIENDLY,
    BREAKFAST, LUNCH, DINNER, SNACK, DESSERT,
    APPETIZER, SIDE_DISH, MAIN_COURSE, SOUP, SALAD,
    BAKED, GRILLED, FRIED, STEAMED, RAW;

    val displayName: String
        get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Serializable
data class NutritionInfo(
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val sugarGrams: Double,
    val sodiumMg: Int
) {
    operator fun plus(other: NutritionInfo): NutritionInfo = NutritionInfo(
        calories = calories + other.calories,
        proteinGrams = proteinGrams + other.proteinGrams,
        carbsGrams = carbsGrams + other.carbsGrams,
        fatGrams = fatGrams + other.fatGrams,
        fiberGrams = fiberGrams + other.fiberGrams,
        sugarGrams = sugarGrams + other.sugarGrams,
        sodiumMg = sodiumMg + other.sodiumMg
    )

    fun perServing(servings: Int): NutritionInfo = NutritionInfo(
        calories = (calories / servings.toDouble()).roundToInt(),
        proteinGrams = (proteinGrams / servings).roundToDecimals(1),
        carbsGrams = (carbsGrams / servings).roundToDecimals(1),
        fatGrams = (fatGrams / servings).roundToDecimals(1),
        fiberGrams = (fiberGrams / servings).roundToDecimals(1),
        sugarGrams = (sugarGrams / servings).roundToDecimals(1),
        sodiumMg = (sodiumMg / servings.toDouble()).roundToInt()
    )
}

@Serializable
enum class Equipment {
    OVEN, STOVE, MICROWAVE, BLENDER, FOOD_PROCESSOR, MIXER,
    BAKING_SHEET, SAUTE_PAN, SAUCE_PAN, DUTCH_OVEN, SLOW_COOKER,
    PRESSURE_COOKER, AIR_FRYER, GRILL, STEAMER, WHISK,
    SPATULA, TONGS, MEASURING_CUPS, MEASURING_SPOONS,
    KNIFE, CUTTING_BOARD, COLANDER, MIXING_BOWL, PEELER,
    GRATER, ZESTER, THERMOMETER, TIMER, SCALE
}

@Serializable
enum class RecipeSource { USER_CREATED, AI_GENERATED, IMPORTED, COMMUNITY }

@Serializable
enum class MealType(
    val displayName: String
) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack"),
    DESSERT("Dessert");

    companion object {
        fun valueOfOrNull(value: String?): MealType? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}