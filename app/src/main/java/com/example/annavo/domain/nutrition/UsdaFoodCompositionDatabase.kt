package com.example.annavo.domain.nutrition

import com.example.annavo.domain.model.NutritionInfo
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsdaFoodCompositionDatabase @Inject constructor() : FoodCompositionDatabase {
    private val entries: List<FoodEntry> = listOf(
        // Proteins & Dairy
        FoodEntry("chicken_breast", "Chicken Breast", listOf("chicken", "poultry", "chicken thigh"), "Protein", NutritionInfo(165, 31.0, 0.0, 3.6, 0.0, 0.0, 74)),
        FoodEntry("salmon", "Salmon", listOf("salmon fillet", "fish"), "Protein", NutritionInfo(208, 20.0, 0.0, 13.0, 0.0, 0.0, 59)),
        FoodEntry("egg", "Egg", listOf("eggs", "whole egg"), "Protein", NutritionInfo(143, 12.6, 0.7, 9.5, 0.0, 0.4, 142)),
        FoodEntry("paneer", "Paneer", listOf("cottage cheese", "indian cottage cheese"), "Dairy", NutritionInfo(265, 18.3, 1.2, 20.8, 0.0, 0.5, 18)),
        FoodEntry("tofu", "Tofu", listOf("firm tofu", "soybean curd"), "Protein", NutritionInfo(76, 8.0, 1.9, 4.8, 0.3, 0.6, 7)),
        FoodEntry("chickpeas", "Chickpeas", listOf("chana", "garbanzo beans", "kabuli chana"), "Protein", NutritionInfo(164, 8.9, 27.4, 2.6, 7.6, 4.8, 7)),
        FoodEntry("lentils", "Lentils", listOf("dal", "lentils (dal)", "toor dal", "moong dal", "masoor dal"), "Protein", NutritionInfo(116, 9.0, 20.1, 0.4, 7.9, 1.8, 2)),
        FoodEntry("milk", "Milk", listOf("whole milk", "skim milk"), "Dairy", NutritionInfo(61, 3.2, 4.8, 3.3, 0.0, 5.1, 43)),
        FoodEntry("yogurt", "Yogurt", listOf("curd", "dahi", "yogurt (curd)", "greek yogurt"), "Dairy", NutritionInfo(61, 3.5, 4.7, 3.3, 0.0, 4.7, 46)),
        FoodEntry("cheese", "Cheese", listOf("cheddar", "mozzarella", "parmesan"), "Dairy", NutritionInfo(402, 25.0, 1.3, 33.0, 0.0, 0.5, 621)),
        FoodEntry("butter", "Butter", listOf("unsalted butter", "ghee"), "Fats", NutritionInfo(717, 0.9, 0.1, 81.0, 0.0, 0.1, 11)),

        // Grains & Staples
        FoodEntry("rice", "Rice", listOf("basmati rice", "white rice", "brown rice"), "Grains", NutritionInfo(130, 2.7, 28.0, 0.3, 0.4, 0.1, 1)),
        FoodEntry("pasta", "Pasta", listOf("spaghetti", "penne", "macaroni"), "Grains", NutritionInfo(131, 5.0, 25.0, 1.1, 1.8, 0.6, 1)),
        FoodEntry("wheat_flour", "Wheat Flour", listOf("atta", "whole wheat flour", "all-purpose flour", "flour"), "Grains", NutritionInfo(364, 10.3, 76.3, 1.0, 2.7, 0.3, 2)),
        FoodEntry("oats", "Oats", listOf("rolled oats", "oatmeal"), "Grains", NutritionInfo(389, 16.9, 66.3, 6.9, 10.6, 0.0, 2)),
        FoodEntry("bread", "Bread", listOf("whole wheat bread", "toast"), "Grains", NutritionInfo(265, 9.0, 49.0, 3.2, 2.7, 5.0, 491)),

        // Oils & Condiments
        FoodEntry("olive_oil", "Olive Oil", listOf("extra virgin olive oil", "cooking oil", "oil", "vegetable oil"), "Fats", NutritionInfo(884, 0.0, 0.0, 100.0, 0.0, 0.0, 2)),
        FoodEntry("soy_sauce", "Soy Sauce", listOf("tamari"), "Condiments", NutritionInfo(53, 8.1, 4.9, 0.6, 0.8, 0.4, 5493)),
        FoodEntry("salt", "Salt", listOf("sea salt", "table salt"), "Spices", NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 38758)),
        FoodEntry("turmeric", "Turmeric", listOf("haldi", "turmeric powder"), "Spices", NutritionInfo(312, 9.7, 67.1, 3.3, 22.7, 3.2, 27)),
        FoodEntry("cumin", "Cumin", listOf("jeera", "cumin seeds"), "Spices", NutritionInfo(375, 17.8, 44.2, 22.3, 10.5, 2.3, 168)),
        FoodEntry("black_pepper", "Black Pepper", listOf("pepper"), "Spices", NutritionInfo(251, 10.4, 63.9, 3.3, 25.3, 0.6, 20)),

        // Vegetables & Herbs
        FoodEntry("broccoli", "Broccoli", emptyList(), "Vegetables", NutritionInfo(34, 2.8, 6.6, 0.4, 2.6, 1.7, 33)),
        FoodEntry("spinach", "Spinach", listOf("palak"), "Vegetables", NutritionInfo(23, 2.9, 3.6, 0.4, 2.2, 0.4, 79)),
        FoodEntry("tomato", "Tomato", listOf("tomatoes"), "Vegetables", NutritionInfo(18, 0.9, 3.9, 0.2, 1.2, 2.6, 5)),
        FoodEntry("onion", "Onion", listOf("yellow onion", "red onion", "onions"), "Vegetables", NutritionInfo(40, 1.1, 9.3, 0.1, 1.7, 4.2, 4)),
        FoodEntry("garlic", "Garlic", listOf("garlic cloves"), "Vegetables", NutritionInfo(149, 6.4, 33.1, 0.5, 2.1, 1.0, 17)),
        FoodEntry("ginger", "Ginger", listOf("ginger root"), "Vegetables", NutritionInfo(80, 1.8, 17.8, 0.8, 2.0, 1.7, 13)),
        FoodEntry("potato", "Potato", listOf("potatoes", "aloo"), "Vegetables", NutritionInfo(77, 2.0, 17.5, 0.1, 2.2, 0.8, 6)),
        FoodEntry("carrot", "Carrot", listOf("carrots", "gajar"), "Vegetables", NutritionInfo(41, 0.9, 9.6, 0.2, 2.8, 4.7, 69)),
        FoodEntry("peas", "Peas", listOf("green peas", "matar"), "Vegetables", NutritionInfo(81, 5.4, 14.5, 0.4, 5.7, 5.7, 5)),
        FoodEntry("bell_pepper", "Bell Pepper", listOf("capsicum", "sweet pepper"), "Vegetables", NutritionInfo(31, 1.0, 6.0, 0.3, 2.1, 4.2, 4)),
        FoodEntry("cauliflower", "Cauliflower", listOf("gobi"), "Vegetables", NutritionInfo(25, 1.9, 5.0, 0.3, 2.0, 1.9, 30)),
        FoodEntry("green_chili", "Green Chili", listOf("chili", "jalapeno"), "Vegetables", NutritionInfo(40, 1.9, 8.8, 0.4, 1.5, 5.3, 9)),
        FoodEntry("coriander", "Coriander", listOf("cilantro", "dhania"), "Herbs", NutritionInfo(23, 2.1, 3.7, 0.5, 2.8, 0.9, 46)),
        FoodEntry("lemon", "Lemon", listOf("lemon juice", "lime"), "Fruits", NutritionInfo(29, 1.1, 9.3, 0.3, 2.8, 2.5, 2))
    )

    override fun lookup(foodName: String): FoodEntry? {
        val lower = foodName.trim().lowercase()
        return entries.firstOrNull { it.matches(lower) }
            ?: entries.firstOrNull { lower.contains(it.name.lowercase()) || it.aliases.any { a -> lower.contains(a) } }
    }

    override fun search(query: String): List<FoodEntry> {
        val lower = query.lowercase()
        return entries.filter { it.name.lowercase().contains(lower) || it.aliases.any { a -> a.lowercase().contains(lower) } }
    }

    override fun getAll(): List<FoodEntry> = entries
}
