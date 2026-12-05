package com.gendev.keyboard.ui.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.gendev.keyboard.ui.components.AppOuterNeonFrame
import com.gendev.keyboard.ui.components.LocalNeonBorderConfig
import com.gendev.keyboard.ui.components.NeonBorderConfig

sealed class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    data object Home : AppDestination(
        route = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    )

    data object Appearance : AppDestination(
        route = "appearance",
        labelRes = R.string.nav_appearance,
        selectedIcon = Icons.Rounded.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_appearance"
    )

    data object Typing : AppDestination(
        route = "typing",
        labelRes = R.string.nav_typing,
        selectedIcon = Icons.Rounded.Keyboard,
        unselectedIcon = Icons.Outlined.Keyboard,
        testTag = "nav_typing"
    )

    data object Privacy : AppDestination(
        route = "privacy",
        labelRes = R.string.nav_privacy,
        selectedIcon = Icons.Rounded.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_privacy"
    )

    companion object {
        val all = listOf(Home, Appearance, Typing, Privacy)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GendevAppShell(
    viewModel: MainViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val previewUiState by viewModel.previewController.uiState.collectAsStateWithLifecycle()

    val currentTab = AppDestination.all.firstOrNull { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    } ?: AppDestination.Home

    val interactionKey = previewUiState.lastInteractionTimeMs + currentTab.route.hashCode().toLong()

    val neonConfig = remember(
        settings.neonBorderEnabled,
        settings.neonBorderStyle,
        settings.neonBorderSpeed,
        interactionKey
    ) {
        NeonBorderConfig(
            enabled = settings.neonBorderEnabled,
            style = settings.neonBorderStyle,
            speed = settings.neonBorderSpeed,
            interactionKey = interactionKey
        )
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    CompositionLocalProvider(LocalNeonBorderConfig provides neonConfig) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = if (currentTab == AppDestination.Home) {
                                "Gendev Keyboard"
                            } else {
                                stringResource(currentTab.labelRes)
                            }
                        )
                    }
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        AppDestination.all.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        AppDestination.all.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Home.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppDestination.Home.route) {
                        HomeScreen(viewModel = viewModel)
                    }
                    composable(AppDestination.Appearance.route) {
                        AppearanceScreen(viewModel = viewModel)
                    }
                    composable(AppDestination.Typing.route) {
                        TypingSettingsScreen(viewModel = viewModel)
                    }
                    composable(AppDestination.Privacy.route) {
                        PrivacyAboutScreen(viewModel = viewModel)
                    }
                }
            }
        }

        // Adaptive stationary neon border running smoothly around the outer edge of the app window
        AppOuterNeonFrame(
            enabled = neonConfig.enabled,
            style = neonConfig.style,
            speed = neonConfig.speed,
            interactionKey = neonConfig.interactionKey,
            strokeWidth = 3.dp
        )
    }
    }
}
