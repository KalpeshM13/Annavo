package com.example.annavo.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.feature.auth.AuthScreen
import com.example.annavo.feature.cook.CookScreen
import com.example.annavo.feature.daily.DailyScreen
import com.example.annavo.feature.kitchen.KitchenScreen
import com.example.annavo.feature.onboarding.OnboardingScreen
import com.example.annavo.feature.recipes.RecipeScreen
import com.example.annavo.feature.saved.SavedScreen
import com.example.annavo.feature.settings.SettingsScreen

@Composable
fun AppNavHost(
    onNavigateToAuth: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToMain: () -> Unit
) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = "auth") {
        composable("auth") {
            AuthScreen(
                viewModel = hiltViewModel(),
                onAuthSuccess = onNavigateToOnboarding,
                onSkipToMain = onNavigateToMain
            )
        }
        composable("onboarding") {
            OnboardingScreen(
                viewModel = hiltViewModel(),
                onComplete = onNavigateToMain
            )
        }
        composable("main") {
            MainNavHost(navController)
        }
        composable(
            route = "recipe/{recipeId}",
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
            RecipeScreen(
                recipeId = recipeId,
                viewModel = hiltViewModel(),
                onCookClick = { recipe ->
                    navController.navigate("cook/${recipe.id}")
                }
            )
        }
        composable(
            route = "cook/{recipeId}",
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId") ?: ""
            val now = System.currentTimeMillis()
            CookScreen(
                recipe = Recipe(
                    id = recipeId,
                    title = "Loading...",
                    description = "",
                    imageUrl = null,
                    prepTimeMinutes = 0,
                    cookTimeMinutes = 0,
                    servings = 4,
                    ingredients = emptyList(),
                    steps = emptyList(),
                    tags = emptyList(),
                    nutrition = NutritionInfo(
                        calories = 0,
                        proteinGrams = 0.0,
                        carbsGrams = 0.0,
                        fatGrams = 0.0,
                        fiberGrams = 0.0,
                        sugarGrams = 0.0,
                        sodiumMg = 0
                    ),
                    equipment = emptyList(),
                    source = RecipeSource.USER_CREATED,
                    createdAt = now,
                    updatedAt = now
                ),
                viewModel = hiltViewModel()
            )
        }
    }
}

@Composable
fun MainNavHost(navController: NavHostController) {
    val mainNavController = rememberNavController()
    NavHost(mainNavController, startDestination = "daily") {
        composable("daily") {
            DailyScreen(
                viewModel = hiltViewModel(),
                onRecipeClick = { recipe ->
                    navController.navigate("recipe/${recipe.id}")
                }
            )
        }
        composable("recipes") {
            RecipeScreen(
                recipeId = "",
                viewModel = hiltViewModel(),
                onCookClick = { recipe ->
                    navController.navigate("cook/${recipe.id}")
                }
            )
        }
        composable("kitchen") {
            KitchenScreen(
                viewModel = hiltViewModel()
            )
        }
        composable("saved") {
            SavedScreen(
                viewModel = hiltViewModel()
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = hiltViewModel()
            )
        }
    }
}
