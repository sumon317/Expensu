package com.expensu.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.expensu.app.ui.add.AddTransactionScreen
import com.expensu.app.ui.dashboard.DashboardScreen
import com.expensu.app.ui.groups.GroupDetailScreen
import com.expensu.app.ui.groups.GroupsScreen
import com.expensu.app.ui.insights.InsightsScreen
import com.expensu.app.ui.navigation.Routes
import com.expensu.app.ui.recurring.RecurringScreen
import com.expensu.app.ui.settings.SettingsScreen
import com.expensu.app.ui.theme.ExpensuTheme
import dagger.hilt.android.AndroidEntryPoint

private data class BottomNavDest(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    BottomNavDest(Routes.TODAY, "Today", Icons.Rounded.Home),
    BottomNavDest(Routes.GROUPS, "Groups", Icons.Rounded.Group),
    BottomNavDest(Routes.INSIGHTS, "Insights", Icons.Rounded.AutoGraph),
    BottomNavDest(Routes.VAULT, "Vault", Icons.Rounded.Tune)
)

@Composable
fun ExpensuNavHost(
    openRoute: String? = null,
    onRouteHandled: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in setOf(Routes.TODAY, Routes.GROUPS, Routes.INSIGHTS, Routes.VAULT)

    LaunchedEffect(openRoute) {
        if (openRoute != null) {
            navController.navigate(openRoute)
            onRouteHandled()
        }
    }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TOP_DESTINATIONS.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { switchTab(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Routes.TODAY) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.ADD) },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else innerPadding.calculateBottomPadding())
        ) {
            NavHost(navController = navController, startDestination = Routes.TODAY) {
                composable(Routes.TODAY) {
                    DashboardScreen(
                        onAddClick = { navController.navigate(Routes.ADD) },
                        onEditClick = { id -> navController.navigate(Routes.edit(id)) },
                        onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                        onOpenGroups = { switchTab(Routes.GROUPS) }
                    )
                }
                composable(Routes.GROUPS) {
                    GroupsScreen(
                        onOpenGroup = { gid -> navController.navigate(Routes.groupDetail(gid)) }
                    )
                }
                composable(Routes.INSIGHTS) {
                    InsightsScreen()
                }
                composable(Routes.VAULT) {
                    SettingsScreen(
                        onOpenRecurring = { navController.navigate(Routes.RECURRING) }
                    )
                }
                composable(Routes.ADD) {
                    AddTransactionScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(
                    route = Routes.EDIT,
                    arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
                ) {
                    AddTransactionScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(
                    route = Routes.GROUP_DETAIL,
                    arguments = listOf(navArgument("groupId") { type = NavType.LongType })
                ) { entry ->
                    val gid = entry.arguments?.getLong("groupId") ?: 0L
                    GroupDetailScreen(
                        groupId = gid,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.RECURRING) {
                    RecurringScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = intent?.getStringExtra(EXTRA_OPEN_ROUTE)
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            ExpensuTheme(
                palette = settings.themePalette,
                themeMode = settings.themeMode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    ExpensuNavHost(
                        openRoute = pendingRoute,
                        onRouteHandled = { pendingRoute = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra(EXTRA_OPEN_ROUTE)
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "open_route"
    }
}
