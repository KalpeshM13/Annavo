package com.example.annavo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.core.preferences.AppPreferences
import javax.inject.Inject
import com.example.annavo.feature.auth.AuthScreen
import com.example.annavo.feature.auth.AuthViewModel
import com.example.annavo.feature.cook.CookScreen
import com.example.annavo.feature.daily.DailyScreen
import com.example.annavo.feature.kitchen.KitchenScreen
import com.example.annavo.feature.onboarding.OnboardingScreen
import com.example.annavo.feature.recipes.RecipeScreen
import com.example.annavo.feature.saved.SavedScreen
import com.example.annavo.feature.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appPreferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkModeEnabled by appPreferences.darkModeEnabled.collectAsStateWithLifecycle()
            AnnavoTheme(darkTheme = darkModeEnabled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ColorPalette.surface
                ) {
                    AnnavoApp()
                }
            }
        }
    }
}

@Composable
fun AnnavoApp(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    var appState by remember {
        mutableStateOf(
            if (authState.currentUser != null) AppState.Main else AppState.Auth
        )
    }

    LaunchedEffect(authState.currentUser, authState.requiresOnboardingOnStart) {
        if (authState.currentUser == null && appState != AppState.Auth) {
            appState = AppState.Auth
        } else if (authState.currentUser != null && authState.requiresOnboardingOnStart && appState == AppState.Main) {
            appState = AppState.Onboarding
        }
    }

    when (appState) {
        AppState.Auth -> {
            AuthScreen(
                viewModel = authViewModel,
                onAuthSuccess = {
                    appState = AppState.Onboarding
                },
                onExistingUserSignedIn = {
                    appState = AppState.Main
                },
                onSkipToMain = {
                    appState = AppState.Main
                }
            )
        }
        AppState.Onboarding -> {
            OnboardingScreen(
                viewModel = hiltViewModel(),
                onComplete = {
                    authViewModel.onEvent(com.example.annavo.feature.auth.AuthUiEvent.MarkOnboardingCompleted)
                    appState = AppState.Main
                }
            )
        }
        AppState.Main -> {
            MainScreen(
                onRequestAuthUpgrade = {
                    appState = AppState.Auth
                }
            )
        }
    }
}

@Composable
fun MainScreen(
    onRequestAuthUpgrade: () -> Unit = {}
) {
    val mainNavController = rememberNavController()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        MainTab.Daily,
        MainTab.Recipes,
        MainTab.Kitchen,
        MainTab.Saved,
        MainTab.Settings
    )

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.weight(1f)) {
            MainNavHost(
                navController = mainNavController,
                selectedTab = selectedTab,
                onTabChange = { selectedTab = it },
                onRequestAuthUpgrade = onRequestAuthUpgrade
            )
        }

        NavigationBar(
            modifier = Modifier.fillMaxWidth(),
            containerColor = ColorPalette.surfaceContainer,
            contentColor = ColorPalette.onSurface
        ) {
            tabs.forEachIndexed { index, tab ->
                NavigationBarItem(
                    icon = {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    selected = selectedTab == index,
                    onClick = {
                        selectedTab = index
                        mainNavController.navigate(tab.route) {
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ColorPalette.primary,
                        unselectedIconColor = ColorPalette.onSurfaceVariant,
                        selectedTextColor = ColorPalette.primary,
                        unselectedTextColor = ColorPalette.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
fun MainNavHost(
    navController: NavHostController,
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    onRequestAuthUpgrade: () -> Unit = {}
) {
    val tabs = listOf(
        MainTab.Daily,
        MainTab.Recipes,
        MainTab.Kitchen,
        MainTab.Saved,
        MainTab.Settings
    )

    val currentTab = tabs[selectedTab]

    NavHost(navController, startDestination = currentTab.route) {
        composable("daily") {
            DailyScreen(
                viewModel = hiltViewModel(),
                onRecipeClick = { recipe ->
                    navController.navigate("recipe/${recipe.id}")
                },
                onUpgradeGuestClick = onRequestAuthUpgrade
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
                viewModel = hiltViewModel(),
                onRecipeClick = { recipe ->
                    navController.navigate("cook/${recipe.id}")
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = hiltViewModel(),
                onRequestUpgradeAccount = onRequestAuthUpgrade
            )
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
            CookScreen(
                recipeId = recipeId,
                viewModel = hiltViewModel(),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

enum class AppState {
    Auth,
    Onboarding,
    Main
}

enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    Daily("daily", "Daily", Icons.Default.WbSunny),
    Recipes("recipes", "Recipes", Icons.Default.RestaurantMenu),
    Kitchen("kitchen", "Kitchen", Icons.Default.Kitchen),
    Saved("saved", "Saved", Icons.Default.Bookmark),
    Settings("settings", "Settings", Icons.Default.Settings)
}
