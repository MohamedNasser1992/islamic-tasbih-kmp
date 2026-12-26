package com.islamic.tasbih.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.AppDeepLinkRequest
import com.islamic.tasbih.domain.model.QuranLaunchTarget
import com.islamic.tasbih.ui.screens.adhkar.AdhkarScreen
import com.islamic.tasbih.ui.screens.hijri.HijriCalendarScreen
import com.islamic.tasbih.ui.screens.more.MoreToolsScreen
import com.islamic.tasbih.ui.screens.prayer.PrayerTimesScreen
import com.islamic.tasbih.ui.screens.qibla.QiblaScreen
import com.islamic.tasbih.ui.screens.quran.QuranScreen
import com.islamic.tasbih.ui.screens.reminders.DhikrRemindersScreen
import com.islamic.tasbih.ui.screens.settings.SettingsScreen
import com.islamic.tasbih.ui.screens.tasbih.TasbihScreen
import com.islamic.tasbih.ui.screens.welcome.WelcomeScreen
import com.islamic.tasbih.ui.theme.LocalAccessibilityMode

sealed class TasbihDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector? = null
) {
    data object Welcome : TasbihDestination(
        route = "welcome",
        labelRes = R.string.welcome_screen_title
    )

    data object Tasbih : TasbihDestination(
        route = "tasbih",
        labelRes = R.string.nav_tasbih,
        icon = Icons.Outlined.RadioButtonChecked
    )

    data object Adhkar : TasbihDestination(
        route = "adhkar",
        labelRes = R.string.nav_adhkar,
        icon = Icons.AutoMirrored.Outlined.ListAlt
    )

    data object Prayer : TasbihDestination(
        route = "prayer",
        labelRes = R.string.nav_prayer,
        icon = Icons.Outlined.AccessTime
    )

    data object Quran : TasbihDestination(
        route = "quran",
        labelRes = R.string.nav_quran,
        icon = Icons.AutoMirrored.Outlined.MenuBook
    )

    data object More : TasbihDestination(
        route = "more",
        labelRes = R.string.nav_more,
        icon = Icons.Outlined.GridView
    )

    data object Qibla : TasbihDestination(
        route = "qibla",
        labelRes = R.string.nav_qibla,
        icon = Icons.Outlined.Explore
    )

    data object Hijri : TasbihDestination(
        route = "hijri",
        labelRes = R.string.nav_hijri,
        icon = Icons.Outlined.CalendarMonth
    )

    data object Settings : TasbihDestination(
        route = "settings",
        labelRes = R.string.nav_settings
    )

    data object DhikrReminders : TasbihDestination(
        route = "dhikr_reminders",
        labelRes = R.string.dhikr_reminders_title
    )

    companion object {
        // Lazy initialization breaks static class-init cycles between sealed superclass and objects
        val bottomTabs: List<TasbihDestination> by lazy {
            listOf(Tasbih, Adhkar, Prayer, Quran, More)
        }
    }
}

@Composable
fun TasbihAppRoot(
    deepLinkRequest: AppDeepLinkRequest? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onActiveRouteChanged: (String?) -> Unit = {},
    launchViewModel: AppLaunchViewModel = hiltViewModel()
) {
    val launchState by launchViewModel.launchState.collectAsStateWithLifecycle()

    when (val ready = launchState) {
        AppLaunchState.Loading -> {
            // Splash-safe hold while DataStore resolves initial route (prevents flicker)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        is AppLaunchState.Ready -> {
            val initialStartRoute = remember {
                when {
                    deepLinkRequest != null -> deepLinkRequest.route
                    ready.showWelcome -> TasbihDestination.Welcome.route
                    else -> TasbihDestination.Tasbih.route
                }
            }

            CompositionLocalProvider(LocalAccessibilityMode provides ready.accessibilityMode) {
                TasbihNavigationScaffold(
                    initialStartRoute = initialStartRoute,
                    deepLinkRequest = deepLinkRequest,
                    onDeepLinkConsumed = onDeepLinkConsumed,
                    onActiveRouteChanged = onActiveRouteChanged
                )
            }
        }
    }
}

@Composable
private fun TasbihNavigationScaffold(
    initialStartRoute: String,
    deepLinkRequest: AppDeepLinkRequest?,
    onDeepLinkConsumed: () -> Unit,
    onActiveRouteChanged: (String?) -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    var isQuranFullscreen by remember { mutableStateOf(false) }
    var pendingPrayerSubTab by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var pendingQuranTarget by remember { mutableStateOf<Pair<QuranLaunchTarget, Long>?>(null) }

    LaunchedEffect(currentRoute) {
        onActiveRouteChanged(currentRoute)
        if (currentRoute != TasbihDestination.Quran.route) {
            isQuranFullscreen = false
        }
    }

    LaunchedEffect(deepLinkRequest) {
        val req = deepLinkRequest ?: return@LaunchedEffect
        req.prayerSubTab?.let { tab ->
            pendingPrayerSubTab = tab to req.nonce
        }
        req.quranTarget?.let { target ->
            pendingQuranTarget = target to req.nonce
        }
        if (navController.currentDestination?.route != req.route) {
            navController.navigate(req.route) {
                if (navController.currentDestination?.route == TasbihDestination.Welcome.route) {
                    popUpTo(TasbihDestination.Welcome.route) {
                        inclusive = true
                    }
                } else {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                }
                launchSingleTop = true
                restoreState = true
            }
        }
        onDeepLinkConsumed()
    }

    val hideBottomBar = currentRoute == null ||
        currentRoute == TasbihDestination.Welcome.route ||
        currentRoute == TasbihDestination.Settings.route ||
        (currentRoute == TasbihDestination.Quran.route && isQuranFullscreen)

    val navigateToTab: (TasbihDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(TasbihDestination.Settings.route) {
            launchSingleTop = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!hideBottomBar) {
                NavigationBar {
                    TasbihDestination.bottomTabs.forEach { tab ->
                        val matchesMoreSubRoute = tab == TasbihDestination.More &&
                            (currentRoute == TasbihDestination.Qibla.route ||
                                currentRoute == TasbihDestination.Hijri.route)
                        val selected = matchesMoreSubRoute || currentDestination?.hierarchy?.any {
                            it.route == tab.route
                        } == true
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab) },
                            icon = {
                                tab.icon?.let { iconVector ->
                                    Icon(imageVector = iconVector, contentDescription = null)
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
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
                startDestination = initialStartRoute
            ) {
                composable(TasbihDestination.Welcome.route) {
                    WelcomeScreen(
                        onStart = {
                            navController.navigate(TasbihDestination.Tasbih.route) {
                                popUpTo(TasbihDestination.Welcome.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = openSettings
                    )
                }
                composable(TasbihDestination.Tasbih.route) {
                    TasbihScreen(
                        onOpenSettings = openSettings,
                        onNavigateToAdhkar = { navigateToTab(TasbihDestination.Adhkar) }
                    )
                }
                composable(TasbihDestination.Adhkar.route) {
                    AdhkarScreen(
                        onOpenSettings = openSettings,
                        onOpenReminders = {
                            navController.navigate(TasbihDestination.DhikrReminders.route) {
                                launchSingleTop = true
                            }
                        },
                        onDhikrSelectedForTasbih = { navigateToTab(TasbihDestination.Tasbih) }
                    )
                }
                composable(TasbihDestination.Prayer.route) {
                    PrayerTimesScreen(
                        onOpenSettings = openSettings,
                        requestedSubTab = pendingPrayerSubTab?.first,
                        deepLinkNonce = pendingPrayerSubTab?.second ?: 0L,
                        onDeepLinkConsumed = { pendingPrayerSubTab = null }
                    )
                }
                composable(TasbihDestination.Quran.route) {
                    QuranScreen(
                        onOpenSettings = openSettings,
                        onFullScreenChanged = { isQuranFullscreen = it },
                        requestedLaunchTarget = pendingQuranTarget?.first,
                        deepLinkNonce = pendingQuranTarget?.second ?: 0L,
                        onDeepLinkConsumed = { pendingQuranTarget = null }
                    )
                }
                composable(TasbihDestination.More.route) {
                    MoreToolsScreen(
                        onOpenDhikrReminders = {
                            navController.navigate(TasbihDestination.DhikrReminders.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenQibla = {
                            navController.navigate(TasbihDestination.Qibla.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenHijri = {
                            navController.navigate(TasbihDestination.Hijri.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = openSettings
                    )
                }
                composable(TasbihDestination.DhikrReminders.route) {
                    DhikrRemindersScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TasbihDestination.Qibla.route) {
                    QiblaScreen(
                        onOpenSettings = openSettings,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TasbihDestination.Hijri.route) {
                    HijriCalendarScreen(
                        onOpenSettings = openSettings,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TasbihDestination.Settings.route) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
