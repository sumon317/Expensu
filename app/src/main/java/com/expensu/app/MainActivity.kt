package com.expensu.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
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
import com.expensu.app.ui.loans.LoansScreen
import com.expensu.app.ui.navigation.Routes
import com.expensu.app.ui.planning.GoalsBudgetsScreen
import com.expensu.app.ui.recurring.RecurringScreen
import com.expensu.app.ui.refunds.RefundCenterScreen
import com.expensu.app.ui.settings.SettingsScreen
import com.expensu.app.ui.theme.ExpensuTheme
import com.expensu.app.ui.wealth.InvestmentDetailScreen
import com.expensu.app.ui.wealth.WealthScreen
import com.expensu.app.util.LockPolicy
import dagger.hilt.android.AndroidEntryPoint

private data class BottomNavDest(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    BottomNavDest(Routes.TODAY, "Today", Icons.Rounded.Home),
    BottomNavDest(Routes.WEALTH, "Wealth", Icons.Rounded.AccountBalanceWallet),
    BottomNavDest(Routes.GROUPS, "Groups", Icons.Rounded.Group),
    BottomNavDest(Routes.INSIGHTS, "Insights", Icons.Rounded.AutoGraph),
    BottomNavDest(Routes.VAULT, "Vault", Icons.Rounded.Tune)
)

data class DeepLinkAddPayload(
    val type: String? = null,
    val amount: String? = null,
    val category: String? = null,
    val note: String? = null
)

@Composable
fun ExpensuNavHost(
    openRoute: String? = null,
    deepLinkAdd: DeepLinkAddPayload? = null,
    onRouteHandled: () -> Unit = {},
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in setOf(
        Routes.TODAY, Routes.WEALTH, Routes.GROUPS, Routes.INSIGHTS, Routes.VAULT
    )

    LaunchedEffect(openRoute) {
        if (openRoute != null) {
            navController.navigate(openRoute)
            onRouteHandled()
        }
    }

    LaunchedEffect(deepLinkAdd) {
        if (deepLinkAdd != null) {
            navController.navigate(Routes.ADD)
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
                .padding(bottom = innerPadding.calculateBottomPadding())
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
                composable(Routes.WEALTH) {
                    WealthScreen(
                        onOpenGoalsBudgets = { navController.navigate(Routes.GOALS_BUDGETS) },
                        onOpenLoans = { navController.navigate(Routes.LOANS) },
                        onOpenRefunds = { navController.navigate(Routes.REFUNDS) },
                        onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                        onOpenInvestment = { id -> navController.navigate(Routes.investmentDetail(id)) }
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
                    AddTransactionScreen(
                        onNavigateBack = {
                            onDeepLinkConsumed()
                            navController.popBackStack()
                        },
                        prefillType = deepLinkAdd?.type,
                        prefillAmount = deepLinkAdd?.amount,
                        prefillCategory = deepLinkAdd?.category,
                        prefillNote = deepLinkAdd?.note
                    )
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
                composable(Routes.GOALS_BUDGETS) {
                    GoalsBudgetsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.LOANS) {
                    LoansScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.REFUNDS) {
                    RefundCenterScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Routes.INVESTMENT_DETAIL,
                    arguments = listOf(navArgument("investmentId") { type = NavType.LongType })
                ) {
                    InvestmentDetailScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)
    private var pendingDeepLinkAdd by mutableStateOf<DeepLinkAddPayload?>(null)
    private var unlockedThisSession by mutableStateOf(false)
    private var authUnavailable by mutableStateOf(false)

    /** Re-lock whenever the app leaves the foreground. */
    override fun onStop() {
        super.onStop()
        unlockedThisSession = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val settingsLoaded by mainViewModel.settingsLoaded.collectAsStateWithLifecycle()

            ExpensuTheme(
                palette = settings.themePalette,
                themeMode = settings.themeMode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    val isLocked = LockPolicy.shouldLock(
                        settingsLoaded = settingsLoaded,
                        lockEnabled = settings.biometricLockEnabled,
                        unlockedThisSession = unlockedThisSession
                    )
                    if (isLocked) {
                        LaunchedEffect(settingsLoaded) {
                            if (settingsLoaded) triggerBiometricPrompt()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "Expensu is Locked",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                            )
                            Text(
                                text = if (authUnavailable) {
                                    "No screen lock or biometrics are set up. Add one in system settings, then reopen Expensu."
                                } else {
                                    "Authenticate with biometrics or device PIN to view your finances."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 24.dp)
                            )
                            Button(onClick = { triggerBiometricPrompt() }, shape = CircleShape) {
                                Text("Unlock")
                            }
                        }
                    } else {
                        ExpensuNavHost(
                            openRoute = pendingRoute,
                            deepLinkAdd = pendingDeepLinkAdd,
                            onRouteHandled = { pendingRoute = null },
                            onDeepLinkConsumed = { pendingDeepLinkAdd = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        pendingRoute = intent?.getStringExtra(EXTRA_OPEN_ROUTE)?.takeIf { it in ALLOWED_ROUTES }
        val uri: Uri? = intent?.data
        if (uri != null && uri.scheme == "expensu" && uri.host == "add") {
            pendingDeepLinkAdd = DeepLinkAddPayload(
                type = uri.getQueryParameter("type"),
                amount = uri.getQueryParameter("amount"),
                category = uri.getQueryParameter("category"),
                note = uri.getQueryParameter("note")
            )
        }
    }

    private fun triggerBiometricPrompt() {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            // Fail closed: an unavailable authenticator must never unlock the app.
            authUnavailable = true
            return
        }
        authUnavailable = false
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlockedThisSession = true
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Expensu")
            .setSubtitle("Verify your identity to access your local ledger")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "open_route"

        /** Routes that external entry points (widgets, notifications, other apps) may open. */
        private val ALLOWED_ROUTES = setOf(
            "add", "recurring", "goals_budgets", "loans", "refunds",
            "today", "wealth", "groups", "insights", "vault"
        )
    }
}
