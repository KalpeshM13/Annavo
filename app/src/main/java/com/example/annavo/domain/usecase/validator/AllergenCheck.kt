package com.example.annavo.domain.usecase.validator

import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RecipeValidator
import com.example.annavo.domain.usecase.ValidationResult
import javax.inject.Inject

class AllergenCheck @Inject constructor() : RecipeValidator {
    override val name = "AllergenCheck"

    private val meatOrFishKeywords = setOf(
        "chicken", "beef", "pork", "lamb", "mutton", "turkey", "duck", "bacon", "ham",
        "sausage", "salmon", "tuna", "cod", "shrimp", "prawn", "crab", "fish", "meat"
    )
    private val eggKeywords = setOf("egg", "eggs", "mayonnaise", "albumen")
    private val dairyKeywords = setOf("milk", "cheese", "paneer", "butter", "ghee", "cream", "yogurt", "curd", "dahi", "whey")

    override fun check(recipe: Recipe, request: GenerationRequest): ValidationResult {
        val violations = mutableListOf<String>()

        for (ingredient in recipe.ingredients) {
            val ingName = ingredient.name.lowercase()
            for (allergen in request.excludeAllergens) {
                if (ingName.contains(allergen.lowercase()) || allergenMatches(allergen, ingName)) {
                    violations.add("Contains allergen: $allergen (in ${ingredient.name})")
                }
            }

            when (request.dietType) {
                DietType.VEGETARIAN -> {
                    if (meatOrFishKeywords.any { ingName.contains(it) } || eggKeywords.any { ingName.contains(it) }) {
                        violations.add("Not vegetarian: ${ingredient.name}")
                    }
                }
                DietType.EGGETARIAN -> {
                    if (meatOrFishKeywords.any { ingName.contains(it) }) {
                        violations.add("Contains meat/fish for eggetarian diet: ${ingredient.name}")
                    }
                }
                DietType.VEGAN -> {
                    if (meatOrFishKeywords.any { ingName.contains(it) } ||
                        eggKeywords.any { ingName.contains(it) } ||
                        dairyKeywords.any { ingName.contains(it) } ||
                        ingName.contains("honey")
                    ) {
                        violations.add("Not vegan: ${ingredient.name}")
                    }
                }
                else -> Unit
            }
        }

        return if (violations.isEmpty()) ValidationResult.valid() else ValidationResult.invalid(violations)
    }

    private fun allergenMatches(allergen: String, ingredient: String): Boolean {
        val allergenMap = mapOf(
            "peanut" to setOf("peanut", "groundnut", "arachis"),
            "tree_nut" to setOf("almond", "walnut", "cashew", "pecan", "pistachio", "hazelnut", "macadamia", "brazil nut"),
            "shellfish" to setOf("shrimp", "crab", "lobster", "crayfish", "prawn", "clam", "mussel", "oyster", "scallop"),
            "fish" to setOf("salmon", "tuna", "cod", "tilapia", "anchovy", "sardine", "mackerel"),
            "dairy" to setOf("milk", "cheese", "paneer", "butter", "ghee", "cream", "yogurt", "curd", "whey", "casein", "lactose"),
            "egg" to setOf("egg", "albumen", "mayonnaise"),
            "soy" to setOf("soy", "tofu", "tempeh", "edamame", "miso", "tamari", "soy sauce"),
            "wheat" to setOf("wheat", "flour", "atta", "bread", "pasta", "couscous", "semolina", "spelt", "kamut"),
            "gluten" to setOf("wheat", "barley", "rye", "spelt", "kamut", "farro", "seitan"),
            "sesame" to setOf("sesame", "tahini", "sesame oil", "sesame seed"),
            "mustard" to setOf("mustard", "mustard seed", "dijon"),
            "celery" to setOf("celery", "celeriac", "celery seed"),
            "lupin" to setOf("lupin", "lupini bean"),
            "mollusk" to setOf("clam", "mussel", "oyster", "scallop", "snail", "squid", "octopus")
        )

        return allergenMap[allergen.lowercase()]?.any { ingredient.contains(it) } ?: false
    }
}
