package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.data.worker.ResearchIntegrityWorker
import com.example.ui.ResearchViewModel
import com.example.ui.screens.AccuracyScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.DataEntryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NumberProfileBottomSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ResearchFlashTheme

object Routes {
    const val HOME = "home"
    const val DATA = "data"
    const val ANALYSIS = "analysis"
    const val ACCURACY = "accuracy"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // Schedule periodic background database integrity verification
        ResearchIntegrityWorker.schedule(this)

        enableEdgeToEdge()
        setContent {
            ResearchFlashApp()
        }
    }
}

@Composable
fun ResearchFlashApp(
    viewModel: ResearchViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val selectedProfileNumber by viewModel.selectedProfileNumber.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    var analysisSection by remember { mutableIntStateOf(0) }
    var analysisMethodDetailId by remember { mutableStateOf<Int?>(null) }
    var settingsSubPage by remember { mutableStateOf("main") }
    var verifyEditNumber by remember { mutableStateOf<Int?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val tabs = listOf(
        NavTab(Routes.HOME, state.strings.tabHome, Icons.Filled.Home, Icons.Outlined.Home),
        NavTab(Routes.DATA, state.strings.tabData, Icons.Filled.Storage, Icons.Outlined.Storage),
        NavTab(Routes.ANALYSIS, state.strings.tabAnalysis, Icons.Filled.Analytics, Icons.Outlined.Analytics),
        NavTab(Routes.ACCURACY, state.strings.tabAccuracy, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
        NavTab(Routes.SETTINGS, state.strings.tabSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ResearchFlashTheme(darkTheme = state.settings.darkMode) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${tab.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            state = state,
                            onNumberClick = { viewModel.openNumberProfile(it) },
                            onNavigateTab = { navigateToTab(it) },
                            onOpenAnalysisSection = { sec ->
                                analysisSection = sec
                                navigateToTab(Routes.ANALYSIS)
                            },
                            onOpenFlashMethodDetail = { methodId ->
                                analysisSection = 0
                                analysisMethodDetailId = methodId
                                navigateToTab(Routes.ANALYSIS)
                            },
                            onOpenSettingsSection = { sub ->
                                settingsSubPage = sub
                                navigateToTab(Routes.SETTINGS)
                            }
                        )
                    }
                    composable(Routes.DATA) {
                        DataEntryScreen(
                            state = state,
                            viewModel = viewModel,
                            onNumberClick = { viewModel.openNumberProfile(it) }
                        )
                    }
                    composable(Routes.ANALYSIS) {
                        AnalysisScreen(
                            state = state,
                            viewModel = viewModel,
                            selectedSection = analysisSection,
                            onSelectSection = { analysisSection = it },
                            initialMethodDetailId = analysisMethodDetailId,
                            onClearMethodDetail = { analysisMethodDetailId = null },
                            onNumberClick = { viewModel.openNumberProfile(it) }
                        )
                    }
                    composable(Routes.ACCURACY) {
                        AccuracyScreen(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            state = state,
                            viewModel = viewModel,
                            activeSubPage = settingsSubPage,
                            onSelectSubPage = { settingsSubPage = it },
                            initialVerifyNumber = verifyEditNumber,
                            onClearInitialVerify = { verifyEditNumber = null }
                        )
                    }
                }
            }
        }

        selectedProfileNumber?.let { num ->
            NumberProfileBottomSheet(
                number = num,
                state = state,
                onSelectNumber = { viewModel.openNumberProfile(it) },
                onOpenVerificationEditor = { editNum ->
                    viewModel.closeNumberProfile()
                    verifyEditNumber = editNum
                    settingsSubPage = "verify"
                    navigateToTab(Routes.SETTINGS)
                },
                onDismiss = { viewModel.closeNumberProfile() }
            )
        }
    }
}
