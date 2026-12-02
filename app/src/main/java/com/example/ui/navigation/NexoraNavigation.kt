package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.AppContainer
import com.example.R
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.AuthViewModel
import com.example.ui.screens.discover.DiscoverScreen
import com.example.ui.screens.discover.DiscoverViewModel
import com.example.ui.screens.feed.FeedScreen
import com.example.ui.screens.feed.FeedViewModel
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.series.EpisodePlayerScreen
import com.example.ui.screens.series.SeriesDetailScreen
import com.example.ui.screens.series.SeriesScreen
import com.example.ui.screens.series.SeriesViewModel
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.upload.UploadScreen
import com.example.ui.screens.upload.UploadViewModel
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.ObsidianBlack

object NexoraRoutes {
    const val FEED = "feed"
    const val DISCOVER = "discover"
    const val SERIES = "series"
    const val UPLOAD = "upload"
    const val PROFILE = "profile"
    const val AUTH = "auth"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val CREATOR = "creator/{creatorId}"
    const val SERIES_DETAIL = "series_detail/{seriesId}"
    const val EPISODE_PLAYER = "episode_player/{seriesId}/{episodeId}"

    fun uploadRoute(seriesId: String? = null): String =
        if (seriesId != null) "$UPLOAD?seriesId=$seriesId" else UPLOAD

    fun creatorRoute(creatorId: String): String = "creator/$creatorId"
    fun seriesDetailRoute(seriesId: String): String = "series_detail/$seriesId"
    fun episodePlayerRoute(seriesId: String, episodeId: String): String = "episode_player/$seriesId/$episodeId"
}

private data class TopLevelNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelItems = listOf(
    TopLevelNavItem(NexoraRoutes.FEED, R.string.nav_feed, Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
    TopLevelNavItem(NexoraRoutes.DISCOVER, R.string.nav_discover, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    TopLevelNavItem(NexoraRoutes.SERIES, R.string.nav_series, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_series"),
    TopLevelNavItem(NexoraRoutes.UPLOAD, R.string.nav_publish, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline, "nav_upload"),
    TopLevelNavItem(NexoraRoutes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun NexoraAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val authViewModel = remember { AuthViewModel(container.authRepository) }
    val feedViewModel = remember {
        FeedViewModel(
            container.videoRepository,
            container.socialRepository,
            container.seriesRepository,
            container.authRepository
        )
    }
    val discoverViewModel = remember {
        DiscoverViewModel(container.videoRepository, container.socialRepository)
    }
    val seriesViewModel = remember {
        SeriesViewModel(container.seriesRepository, container.authRepository, container.socialRepository)
    }
    val uploadViewModel = remember {
        UploadViewModel(container.videoRepository, container.seriesRepository, container.authRepository)
    }
    val profileViewModel = remember {
        ProfileViewModel(
            container.authRepository,
            container.videoRepository,
            container.seriesRepository,
            container.socialRepository
        )
    }

    val showTopLevelNav = currentRoute in setOf(
        NexoraRoutes.FEED,
        NexoraRoutes.DISCOVER,
        NexoraRoutes.SERIES,
        NexoraRoutes.UPLOAD,
        "${NexoraRoutes.UPLOAD}?seriesId={seriesId}",
        NexoraRoutes.PROFILE
    )

    fun navigateTopLevel(route: String) {
        if (route != NexoraRoutes.FEED) {
            container.playerManager.pause()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = MidnightSurface.copy(alpha = 0.96f),
                        contentColor = Color.White
                    ) {
                        topLevelItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route || (item.route == NexoraRoutes.UPLOAD && it.route?.startsWith(NexoraRoutes.UPLOAD) == true)
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NexoraCrimson,
                                    selectedTextColor = Color.White,
                                    indicatorColor = NexoraCrimson.copy(alpha = 0.16f),
                                    unselectedIconColor = Color.White.copy(alpha = 0.6f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag(item.testTag)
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
                if (showTopLevelNav && useRail) {
                    NavigationRail(containerColor = MidnightSurface) {
                        topLevelItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route || (item.route == NexoraRoutes.UPLOAD && it.route?.startsWith(NexoraRoutes.UPLOAD) == true)
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NexoraRoutes.FEED,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NexoraRoutes.FEED) {
                        FeedScreen(
                            viewModel = feedViewModel,
                            playerManager = container.playerManager,
                            adManager = container.adManager,
                            onOpenCreator = { creatorId ->
                                container.playerManager.pause()
                                navController.navigate(NexoraRoutes.creatorRoute(creatorId))
                            },
                            onOpenNotifications = {
                                container.playerManager.pause()
                                navController.navigate(NexoraRoutes.NOTIFICATIONS)
                            },
                            onOpenUpload = { navigateTopLevel(NexoraRoutes.UPLOAD) }
                        )
                    }

                    composable(NexoraRoutes.DISCOVER) {
                        DiscoverScreen(
                            viewModel = discoverViewModel,
                            playerManager = container.playerManager,
                            adManager = container.adManager,
                            onOpenCreator = { creatorId ->
                                navController.navigate(NexoraRoutes.creatorRoute(creatorId))
                            }
                        )
                    }

                    composable(NexoraRoutes.SERIES) {
                        SeriesScreen(
                            viewModel = seriesViewModel,
                            onOpenSeriesDetail = { seriesId ->
                                navController.navigate(NexoraRoutes.seriesDetailRoute(seriesId))
                            },
                            onResumeEpisode = { seriesId, episodeId ->
                                navController.navigate(NexoraRoutes.episodePlayerRoute(seriesId, episodeId))
                            }
                        )
                    }

                    composable(
                        route = "${NexoraRoutes.UPLOAD}?seriesId={seriesId}",
                        arguments = listOf(
                            navArgument("seriesId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { entry ->
                        val preselectedSeriesId = entry.arguments?.getString("seriesId")
                        UploadScreen(
                            viewModel = uploadViewModel,
                            preselectedSeriesId = preselectedSeriesId,
                            onRequireAuth = { navController.navigate(NexoraRoutes.AUTH) },
                            onPublished = {
                                feedViewModel.loadFeed(refresh = true)
                                seriesViewModel.loadCatalog()
                                navigateTopLevel(NexoraRoutes.FEED)
                            }
                        )
                    }

                    composable(NexoraRoutes.PROFILE) {
                        ProfileScreen(
                            creatorId = null,
                            viewModel = profileViewModel,
                            onBack = null,
                            onOpenNotifications = { navController.navigate(NexoraRoutes.NOTIFICATIONS) },
                            onOpenSettings = { navController.navigate(NexoraRoutes.SETTINGS) },
                            onOpenAuth = { navController.navigate(NexoraRoutes.AUTH) },
                            onOpenSeries = { sId ->
                                navController.navigate(NexoraRoutes.seriesDetailRoute(sId))
                            }
                        )
                    }

                    composable(
                        route = NexoraRoutes.CREATOR,
                        arguments = listOf(navArgument("creatorId") { type = NavType.StringType })
                    ) { entry ->
                        val creatorId = entry.arguments?.getString("creatorId") ?: return@composable
                        ProfileScreen(
                            creatorId = creatorId,
                            viewModel = profileViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenNotifications = { navController.navigate(NexoraRoutes.NOTIFICATIONS) },
                            onOpenSettings = { navController.navigate(NexoraRoutes.SETTINGS) },
                            onOpenAuth = { navController.navigate(NexoraRoutes.AUTH) },
                            onOpenSeries = { sId ->
                                navController.navigate(NexoraRoutes.seriesDetailRoute(sId))
                            }
                        )
                    }

                    composable(
                        route = NexoraRoutes.SERIES_DETAIL,
                        arguments = listOf(navArgument("seriesId") { type = NavType.StringType })
                    ) { entry ->
                        val seriesId = entry.arguments?.getString("seriesId") ?: return@composable
                        SeriesDetailScreen(
                            seriesId = seriesId,
                            viewModel = seriesViewModel,
                            onBack = { navController.popBackStack() },
                            onPlayEpisode = { sId, epId ->
                                navController.navigate(NexoraRoutes.episodePlayerRoute(sId, epId))
                            },
                            onOpenCreator = { cId ->
                                navController.navigate(NexoraRoutes.creatorRoute(cId))
                            },
                            onAddEpisode = { sId ->
                                navController.navigate(NexoraRoutes.uploadRoute(sId))
                            }
                        )
                    }

                    composable(
                        route = NexoraRoutes.EPISODE_PLAYER,
                        arguments = listOf(
                            navArgument("seriesId") { type = NavType.StringType },
                            navArgument("episodeId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val seriesId = entry.arguments?.getString("seriesId") ?: return@composable
                        val episodeId = entry.arguments?.getString("episodeId") ?: return@composable
                        EpisodePlayerScreen(
                            seriesId = seriesId,
                            initialEpisodeId = episodeId,
                            viewModel = seriesViewModel,
                            playerManager = container.playerManager,
                            adManager = container.adManager,
                            onBack = {
                                container.playerManager.pause()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(NexoraRoutes.NOTIFICATIONS) {
                        NotificationsScreen(
                            socialRepository = container.socialRepository,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(NexoraRoutes.SETTINGS) {
                        SettingsScreen(
                            authRepository = container.authRepository,
                            socialRepository = container.socialRepository,
                            playerManager = container.playerManager,
                            onBack = { navController.popBackStack() },
                            onOpenAuth = { navController.navigate(NexoraRoutes.AUTH) }
                        )
                    }

                    composable(NexoraRoutes.AUTH) {
                        AuthScreen(
                            viewModel = authViewModel,
                            onAuthenticated = {
                                feedViewModel.loadFeed(refresh = true)
                                profileViewModel.loadOwnProfile()
                                navController.popBackStack()
                            },
                            onContinueAsGuest = {
                                if (!navController.popBackStack()) {
                                    navigateTopLevel(NexoraRoutes.FEED)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
