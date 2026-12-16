package com.example.annavo.domain.nutrition

import com.example.annavo.domain.model.Recipe

interface NutritionCalculator {
    fun compute(recipe: Recipe): Recipe
}