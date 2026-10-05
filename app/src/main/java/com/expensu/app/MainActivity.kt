package com.expensu.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.expensu.app.ui.add.AddTransactionScreen
import com.expensu.app.ui.budget.BudgetScreen
import com.expensu.app.ui.dashboard.DashboardScreen
import com.expensu.app.ui.debts.DebtsScreen
import com.expensu.app.ui.history.HistoryScreen
import com.expensu.app.ui.navigation.Routes
import com.expensu.app.ui.recurring.RecurringScreen
import com.expensu.app.ui.reports.ReportsScreen
import com.expensu.app.ui.settings.SettingsScreen
import com.expensu.app.ui.theme.ExpensuTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExpensuTheme {
                ExpensuNavHost()
            }
        }
    }
}

private data class BottomItem(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun ExpensuNavHost() {
    val navController = rememberNavController()
    val primaryItems = listOf(
        BottomItem(Routes.DASHBOARD, "Home") { Icon(Icons.Filled.Home, null) },
        BottomItem(Routes.HISTORY, "History") { Icon(Icons.Filled.DateRange, null) },
        BottomItem(Routes.ADD, "Add") { Icon(Icons.Filled.Add, null) },
        BottomItem(Routes.BUDGETS, "Budgets") { Icon(Icons.Filled.Wallet, null) },
    )
    // Overflow destinations reachable via "More" menu + TopBar parity.
    val moreRoutes = listOf(
        Routes.RECURRINGS to "Recurrings",
        Routes.DEBTS to "Debts",
        Routes.REPORTS to "Reports",
        Routes.SETTINGS to "Settings",
    )
    var showMore by remember { mutableStateOf(false) }

    fun navigate(route: String) {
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
            NavigationBar {
                val backStack by navController.currentBackStackEntryAsState()
                val current = backStack?.destination?.route
                primaryItems.forEach { item ->
                    val selected = current == item.route ||
                        (item.route == Routes.ADD && current?.startsWith("add") == true)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigate(item.route) },
                        icon = item.icon,
                        label = { Text(item.label) }
                    )
                }
                val moreSelected = moreRoutes.any { (route, _) -> current == route }
                NavigationBarItem(
                    selected = moreSelected,
                    onClick = { showMore = true },
                    icon = { Icon(Icons.Filled.MoreHoriz, null) },
                    label = { Text("More") }
                )
            }
        }
    ) { padding ->
        if (showMore) {
            AlertDialog(
                onDismissRequest = { showMore = false },
                title = { Text("More") },
                text = {
                    Column {
                        moreRoutes.forEach { (route, label) ->
                            TextButton(
                                onClick = {
                                    showMore = false
                                    navigate(route)
                                }
                            ) { Text(label) }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showMore = false }) { Text("Close") }
                }
            )
        }
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.DASHBOARD) { DashboardScreen() }
            // Create mode.
            composable(Routes.ADD) {
                AddTransactionScreen(onNavigateBack = { navController.popBackStack() })
            }
            // Edit mode: add?transactionId=<id>.
            composable(
                route = Routes.ADD_WITH_ID,
                arguments = listOf(
                    navArgument("transactionId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                AddTransactionScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable(Routes.HISTORY) {
                HistoryScreen(onEdit = { id -> navController.navigate(Routes.addEdit(id)) })
            }
            composable(Routes.BUDGETS) { BudgetScreen() }
            composable(Routes.RECURRINGS) { RecurringScreen() }
            composable(Routes.DEBTS) { DebtsScreen() }
            composable(Routes.REPORTS) { ReportsScreen() }
            composable(Routes.SETTINGS) { SettingsScreen() }
        }
    }
}
