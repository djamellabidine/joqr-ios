// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.joqr.app.R
import com.joqr.app.ui.components.WelcomeScreen
import com.joqr.app.ui.create.CreateScreen
import com.joqr.app.ui.library.LibraryScreen
import com.joqr.app.ui.scanner.ScannerScreen
import com.joqr.app.ui.settings.SettingsScreen
import com.joqr.app.ui.settings.SettingsViewModel
import com.joqr.app.ui.theme.JoQRTheme

private data class Destination(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun JoQRApp(
    windowSizeClass: WindowSizeClass,
    incomingSharedText: String? = null,
    onConsumeSharedText: () -> Unit = {}
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    JoQRTheme(settings.theme) {
        var showWelcome by rememberSaveable { mutableStateOf(incomingSharedText.isNullOrBlank()) }
        val navController = rememberNavController()
        var pendingPayload by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(incomingSharedText) {
            if (!incomingSharedText.isNullOrBlank()) {
                showWelcome = false
                pendingPayload = incomingSharedText
                onConsumeSharedText()
                navController.navigate("create") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
        }

        AnimatedContent(
            targetState = showWelcome,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
            label = "WelcomeTransition"
        ) { isWelcome ->
            if (isWelcome) {
                WelcomeScreen(onEnter = { showWelcome = false })
            } else {
                val destinations = listOf(
                    Destination("create", stringResource(R.string.nav_create), { Icon(Icons.Rounded.QrCode, contentDescription = null) }),
                    Destination("library", stringResource(R.string.nav_library), { Icon(Icons.Rounded.LibraryBooks, contentDescription = null) }),
                    Destination("scan", stringResource(R.string.nav_scan), { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) }),
                    Destination("settings", stringResource(R.string.nav_settings), { Icon(Icons.Rounded.Settings, contentDescription = null) })
                )
                val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
                val backStack by navController.currentBackStackEntryAsState()
                val current = backStack?.destination

                fun navigateTo(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar {
                                destinations.forEach { dest ->
                                    NavigationBarItem(
                                        selected = current?.hierarchy?.any { it.route?.startsWith(dest.route) == true } == true,
                                        onClick = { navigateTo(dest.route) },
                                        icon = dest.icon,
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Row(Modifier.fillMaxSize().padding(padding)) {
                        if (useNavRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                destinations.forEach { dest ->
                                    NavigationRailItem(
                                        selected = current?.hierarchy?.any { it.route?.startsWith(dest.route) == true } == true,
                                        onClick = { navigateTo(dest.route) },
                                        icon = dest.icon,
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            NavHost(navController = navController, startDestination = "create") {
                                composable("create") {
                                    CreateScreen(
                                        editDesignId = 0L,
                                        prefillPayload = pendingPayload,
                                        onPrefillConsumed = { pendingPayload = null },
                                        widthSizeClass = windowSizeClass.widthSizeClass
                                    )
                                }
                                composable(
                                    route = "create?edit={editId}",
                                    arguments = listOf(navArgument("editId") { type = NavType.LongType })
                                ) { backStackEntry ->
                                    CreateScreen(
                                        editDesignId = backStackEntry.arguments?.getLong("editId") ?: 0L,
                                        widthSizeClass = windowSizeClass.widthSizeClass
                                    )
                                }
                                composable("library") {
                                    LibraryScreen(onEdit = { id ->
                                        navController.navigate("create?edit=$id") { launchSingleTop = true }
                                    })
                                }
                                composable("scan") {
                                    ScannerScreen(onCreateFromScan = { scanned ->
                                        pendingPayload = scanned
                                        navigateTo("create")
                                    })
                                }
                                composable("settings") { SettingsScreen() }
                            }
                        }
                    }
                }
            }
        }
    }
}
