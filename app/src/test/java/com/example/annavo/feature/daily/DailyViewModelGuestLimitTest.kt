package com.example.annavo.feature.daily

import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.AuthUser
import com.example.annavo.domain.model.KitchenInventory
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.repository.UserProfileRepository
import com.example.annavo.domain.usecase.GenerateRecipesUseCase
import com.example.annavo.domain.usecase.RankedRecipe
import com.example.annavo.domain.usecase.recipe.SaveRecipeUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyViewModelGuestLimitTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var generateRecipesUseCase: GenerateRecipesUseCase
    private lateinit var userProfileRepository: UserProfileRepository
    private lateinit var kitchenRepository: KitchenRepository
    private lateinit var recipeRepository: RecipeRepository
    private lateinit var saveRecipeUseCase: SaveRecipeUseCase
    private lateinit var authRepository: AuthRepository
    private lateinit var authFlow: MutableStateFlow<AuthUser?>

    private val sampleRecipe = Recipe(
        id = "r1",
        title = "Dal Tadka",
        description = "Simple lentil curry",
        imageUrl = null,
        prepTimeMinutes = 10,
        cookTimeMinutes = 20,
        servings = 2,
        ingredients = emptyList(),
        steps = emptyList(),
        tags = emptyList(),
        nutrition = NutritionInfo(300, 14.0, 42.0, 8.0, 6.0, 3.0, 400),
        equipment = emptyList(),
        source = RecipeSource.AI_GENERATED,
        createdAt = 0L,
        updatedAt = 0L
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        generateRecipesUseCase = mockk()
        userProfileRepository = mockk()
        kitchenRepository = mockk()
        recipeRepository = mockk(relaxed = true)
        saveRecipeUseCase = SaveRecipeUseCase(recipeRepository)
        authRepository = mockk()

        val guestUser = AuthUser(uid = "anon-123", email = null, displayName = null, isAnonymous = true)
        authFlow = MutableStateFlow(guestUser)
        every { authRepository.currentUser } answers { authFlow.value }
        every { authRepository.observeAuthState() } returns authFlow

        coEvery { userProfileRepository.getProfile(any()) } returns success(
            UserProfile(uid = "anon-123", email = "", displayName = "Guest")
        )
        every { userProfileRepository.observeProfile(any()) } returns emptyFlow()
        coEvery { kitchenRepository.getInventory(any()) } returns success(KitchenInventory())
        coEvery { recipeRepository.saveGenerationSession(any(), any()) } returns success(Unit)
        coEvery { generateRecipesUseCase(any()) } returns success(
            listOf(RankedRecipe(sampleRecipe, score = 0.9, fitScore = 0.9, noveltyScore = 0.8, matchReasons = emptyList()))
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `guest below limit increments counter on generation`() = runTest {
        coEvery { recipeRepository.getGuestGenerationsCount("anon-123") } returns success(2)
        coEvery { recipeRepository.incrementGuestGenerationCount("anon-123") } returns success(3)

        val viewModel = DailyViewModel(
            generateRecipesUseCase,
            userProfileRepository,
            kitchenRepository,
            recipeRepository,
            saveRecipeUseCase,
            authRepository
        )

        assertTrue(viewModel.uiState.value.isGuest)
        assertEquals(3, viewModel.uiState.value.guestGenerationsRemaining)
        assertFalse(viewModel.uiState.value.isGuestLimitReached)

        viewModel.onEvent(DailyUiEvent.GenerateRecipes)

        coVerify(exactly = 1) { generateRecipesUseCase(any()) }
        coVerify(exactly = 1) { recipeRepository.incrementGuestGenerationCount("anon-123") }
        assertEquals(3, viewModel.uiState.value.guestGenerationsUsed)
        assertEquals(2, viewModel.uiState.value.guestGenerationsRemaining)
    }

    @Test
    fun `guest at 5 generations is blocked from calling gemini`() = runTest {
        coEvery { recipeRepository.getGuestGenerationsCount("anon-123") } returns success(5)

        val viewModel = DailyViewModel(
            generateRecipesUseCase,
            userProfileRepository,
            kitchenRepository,
            recipeRepository,
            saveRecipeUseCase,
            authRepository
        )

        assertTrue(viewModel.uiState.value.isGuestLimitReached)
        assertEquals(0, viewModel.uiState.value.guestGenerationsRemaining)

        viewModel.onEvent(DailyUiEvent.GenerateRecipes)

        coVerify(exactly = 0) { generateRecipesUseCase(any()) }
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `upgraded signed in user unlocks unlimited generation`() = runTest {
        coEvery { recipeRepository.getGuestGenerationsCount("anon-123") } returns success(5)

        val viewModel = DailyViewModel(
            generateRecipesUseCase,
            userProfileRepository,
            kitchenRepository,
            recipeRepository,
            saveRecipeUseCase,
            authRepository
        )
        assertTrue(viewModel.uiState.value.isGuestLimitReached)

        val linkedUser = AuthUser(uid = "anon-123", email = "user@example.com", displayName = "Chef", isAnonymous = false)
        authFlow.value = linkedUser

        assertFalse(viewModel.uiState.value.isGuest)
        assertFalse(viewModel.uiState.value.isGuestLimitReached)

        viewModel.onEvent(DailyUiEvent.GenerateRecipes)

        coVerify(exactly = 1) { generateRecipesUseCase(any()) }
        coVerify(exactly = 0) { recipeRepository.incrementGuestGenerationCount(any()) }
    }
}
