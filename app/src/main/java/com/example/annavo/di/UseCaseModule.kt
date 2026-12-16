package com.example.annavo.di

import com.example.annavo.data.repository.FirebaseRecipeGenerator
import com.example.annavo.domain.nutrition.FoodCompositionDatabase
import com.example.annavo.domain.nutrition.NutritionCalculator
import com.example.annavo.domain.nutrition.NutritionCalculatorImpl
import com.example.annavo.domain.nutrition.UsdaFoodCompositionDatabase
import com.example.annavo.domain.repository.RecipeGenerator
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.repository.UserProfileRepository
import com.example.annavo.domain.usecase.GenerateRecipesUseCase
import com.example.annavo.domain.usecase.RecipeRanker
import com.example.annavo.domain.usecase.RecipeRankerImpl
import com.example.annavo.domain.usecase.RecipeValidator
import com.example.annavo.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.annavo.domain.usecase.recipe.GetRecipesUseCase
import com.example.annavo.domain.usecase.recipe.SaveRecipeUseCase
import com.example.annavo.domain.usecase.recipe.SearchRecipesUseCase
import com.example.annavo.domain.usecase.userprofile.GetUserProfileUseCase
import com.example.annavo.domain.usecase.userprofile.SaveUserProfileUseCase
import com.example.annavo.domain.usecase.validator.AllergenCheck
import com.example.annavo.domain.usecase.validator.EquipmentCheck
import com.example.annavo.domain.usecase.validator.IngredientCheck
import com.example.annavo.domain.usecase.validator.RecipeValidatorImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun provideAllergenCheck(): AllergenCheck = AllergenCheck()

    @Provides
    @Singleton
    fun provideEquipmentCheck(): EquipmentCheck = EquipmentCheck()

    @Provides
    @Singleton
    fun provideIngredientCheck(): IngredientCheck = IngredientCheck()

    @Provides
    @Singleton
    fun provideRecipeValidator(
        allergenCheck: AllergenCheck,
        equipmentCheck: EquipmentCheck,
        ingredientCheck: IngredientCheck
    ): RecipeValidator = RecipeValidatorImpl(listOf(allergenCheck, equipmentCheck, ingredientCheck))

    @Provides
    @Singleton
    fun provideRecipeValidators(
        allergenCheck: AllergenCheck,
        equipmentCheck: EquipmentCheck,
        ingredientCheck: IngredientCheck
    ): List<RecipeValidator> = listOf(allergenCheck, equipmentCheck, ingredientCheck)

    @Provides
    @Singleton
    fun provideRecipeGenerator(generator: FirebaseRecipeGenerator): RecipeGenerator = generator

    @Provides
    @Singleton
    fun provideRecipeRanker(): RecipeRanker = RecipeRankerImpl()

    @Provides
    @Singleton
    fun provideFoodCompositionDatabase(): FoodCompositionDatabase = UsdaFoodCompositionDatabase()

    @Provides
    @Singleton
    fun provideNutritionCalculator(database: FoodCompositionDatabase): NutritionCalculator =
        NutritionCalculatorImpl(database)

    @Provides
    @Singleton
    fun provideGenerateRecipesUseCase(
        generator: RecipeGenerator,
        validators: List<@JvmSuppressWildcards RecipeValidator>,
        calculator: NutritionCalculator,
        ranker: RecipeRanker
    ): GenerateRecipesUseCase = GenerateRecipesUseCase(generator, validators, calculator, ranker)

    @Provides
    @Singleton
    fun provideGetRecipesUseCase(repository: RecipeRepository): GetRecipesUseCase =
        GetRecipesUseCase(repository)

    @Provides
    @Singleton
    fun provideSearchRecipesUseCase(repository: RecipeRepository): SearchRecipesUseCase =
        SearchRecipesUseCase(repository)

    @Provides
    @Singleton
    fun provideSaveRecipeUseCase(repository: RecipeRepository): SaveRecipeUseCase =
        SaveRecipeUseCase(repository)

    @Provides
    @Singleton
    fun provideDeleteRecipeUseCase(repository: RecipeRepository): DeleteRecipeUseCase =
        DeleteRecipeUseCase(repository)

    @Provides
    @Singleton
    fun provideGetUserProfileUseCase(repository: UserProfileRepository): GetUserProfileUseCase =
        GetUserProfileUseCase(repository)

    @Provides
    @Singleton
    fun provideSaveUserProfileUseCase(repository: UserProfileRepository): SaveUserProfileUseCase =
        SaveUserProfileUseCase(repository)
}