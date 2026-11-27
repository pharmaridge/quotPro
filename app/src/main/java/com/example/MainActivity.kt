package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.local.UserSession
import com.example.data.repository.AuthRepository
import com.example.data.repository.QuotationRepository
import com.example.domain.model.TradeType
import com.example.ui.screens.*
import com.example.ui.theme.NaijaQuoteTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.QuoteViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val MARKET_RATES = "market_rates"
    const val ADMIN_USERS = "admin_users"
    const val PROFILE = "profile"
    const val QUOTE_BUILDER = "quote_builder"
    const val QUOTE_DETAIL = "quote_detail"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.quotationDao()
        val customerDao = db.customerProfileDao()
        val sessionPrefs = SessionPreferences(applicationContext)
        val authRepo = AuthRepository(dao, sessionPrefs)
        val quoteRepo = QuotationRepository(dao, customerDao)

        setContent {
            NaijaQuoteTheme {
                val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(authRepo))
                val quoteViewModel: QuoteViewModel = viewModel(factory = QuoteViewModel.Factory(quoteRepo))

                val session by authViewModel.sessionState.collectAsStateWithLifecycle()
                val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

                when {
                    session == null -> {
                        AuthGateScreen(
                            uiState = authUiState,
                            onLogin = authViewModel::login,
                            onBootstrapAdmin = authViewModel::bootstrapFirstAdmin,
                            onClearMessages = authViewModel::clearMessages
                        )
                    }

                    !session!!.isSubscriptionValid() -> {
                        SubscriptionExpiredScreen(
                            session = session!!,
                            isLoading = authUiState.isLoading,
                            onRefresh = authViewModel::refreshProfile,
                            onLogout = authViewModel::logout
                        )
                    }

                    else -> {
                        val activeSession = session!!
                        LaunchedEffect(activeSession.userId) {
                            quoteViewModel.setActiveUser(activeSession.userId)
                        }
                        AuthenticatedAppShell(
                            session = activeSession,
                            authViewModel = authViewModel,
                            quoteViewModel = quoteViewModel
                        )
                    }
                }
            }
        }
    }
}

private data class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
private fun AuthenticatedAppShell(
    session: UserSession,
    authViewModel: AuthViewModel,
    quoteViewModel: QuoteViewModel
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val quotations by quoteViewModel.quotations.collectAsStateWithLifecycle()
    val savedCustomers by quoteViewModel.customers.collectAsStateWithLifecycle()
    val marketRates by quoteViewModel.marketRates.collectAsStateWithLifecycle()
    val builderState by quoteViewModel.builderState.collectAsStateWithLifecycle()
    val selectedQuote by quoteViewModel.selectedQuote.collectAsStateWithLifecycle()
    val generatedPdf by quoteViewModel.generatedPdf.collectAsStateWithLifecycle()
    val quoteToast by quoteViewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(quoteToast) {
        quoteToast?.let {
            snackbarHostState.showSnackbar(it)
            quoteViewModel.clearToast()
        }
    }

    LaunchedEffect(authUiState.successMessage, authUiState.errorMessage) {
        val msg = authUiState.successMessage ?: authUiState.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            authViewModel.clearMessages()
        }
    }

    LaunchedEffect(builderState.savedQuoteId) {
        val savedId = builderState.savedQuoteId
        if (savedId != null && savedId > 0L) {
            quoteViewModel.clearSavedFlag()
            navController.navigate("${Routes.QUOTE_DETAIL}/$savedId") {
                popUpTo(Routes.DASHBOARD)
            }
        }
    }

    val tabs = remember(session.isAdmin) {
        buildList {
            add(TopTab(Routes.DASHBOARD, "Quotes", Icons.Default.Dashboard, "nav_dashboard"))
            add(TopTab(Routes.MARKET_RATES, "Rates", Icons.Default.PriceChange, "nav_rates"))
            if (session.isAdmin) {
                add(TopTab(Routes.ADMIN_USERS, "Admin", Icons.Default.AdminPanelSettings, "nav_admin"))
            }
            add(TopTab(Routes.PROFILE, "Account", Icons.Default.ManageAccounts, "nav_profile"))
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopChrome = currentRoute in tabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentRoute == Routes.DASHBOARD) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            quoteViewModel.startNewQuote(TradeType.ALUMINUM)
                            navController.navigate(Routes.QUOTE_BUILDER)
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("New Quote") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_quote")
                    )
                }
            },
            bottomBar = {
                if (showTopChrome && !useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopChrome && useNavigationRail) {
                    NavigationRail {
                        Spacer(Modifier.height(12.dp))
                        tabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            session = session,
                            quotations = quotations,
                            isSupabaseConfigured = authUiState.isSupabaseConfigured,
                            onCreateQuote = { trade ->
                                quoteViewModel.startNewQuote(trade)
                                navController.navigate(Routes.QUOTE_BUILDER)
                            },
                            onOpenQuote = { id ->
                                navController.navigate("${Routes.QUOTE_DETAIL}/$id")
                            },
                            onDeleteQuote = quoteViewModel::deleteQuote
                        )
                    }

                    composable(Routes.MARKET_RATES) {
                        MarketRatesScreen(
                            rates = marketRates,
                            onUpdateRate = quoteViewModel::updateMarketRate
                        )
                    }

                    composable(Routes.ADMIN_USERS) {
                        if (session.isAdmin) {
                            AdminUsersScreen(
                                session = session,
                                authUiState = authUiState,
                                onRefreshUsers = authViewModel::loadManagedUsers,
                                onCreateUser = authViewModel::createManagedUser,
                                onUpdateSubscription = authViewModel::updateSubscription
                            )
                        }
                    }

                    composable(Routes.PROFILE) {
                        ProfileSettingsScreen(
                            session = session,
                            isSupabaseConfigured = authUiState.isSupabaseConfigured,
                            isSyncing = authUiState.isLoading,
                            onSyncProfile = authViewModel::refreshProfile,
                            onLogout = authViewModel::logout
                        )
                    }

                    composable(Routes.QUOTE_BUILDER) {
                        QuoteBuilderScreen(
                            session = session,
                            state = builderState,
                            savedCustomers = savedCustomers,
                            onBack = { navController.popBackStack() },
                            onSelectTrade = { trade ->
                                quoteViewModel.updateBuilder {
                                    it.copy(
                                        selectedTrade = trade,
                                        workerCount = trade.defaultWorkers,
                                        customLaborFee = null
                                    )
                                }
                            },
                            onSelectCustomer = quoteViewModel::selectSavedCustomer,
                            onUpdateState = quoteViewModel::updateBuilder,
                            onEditLineItem = quoteViewModel::updateLineItemOverride,
                            onEditStageDays = quoteViewModel::updateStageDuration,
                            onSave = { quoteViewModel.saveCurrentQuote(session) }
                        )
                    }

                    composable(
                        route = "${Routes.QUOTE_DETAIL}/{quoteId}",
                        arguments = listOf(navArgument("quoteId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val quoteId = backStackEntry.arguments?.getLong("quoteId") ?: 0L
                        LaunchedEffect(quoteId) {
                            quoteViewModel.observeDetail(quoteId)
                        }
                        QuoteDetailScreen(
                            details = selectedQuote,
                            session = session,
                            generatedPdf = generatedPdf,
                            blockSummary = quoteViewModel.parseBlockSummary(selectedQuote?.quotation?.blockSummaryJson),
                            onBack = { navController.popBackStack() },
                            onUpdateStatus = quoteViewModel::updateQuoteStatus,
                            onGeneratePdf = { quoteViewModel.generatePdfForSelected(context, session) },
                            onPrintPdf = { quoteViewModel.printSelectedQuote(context, session) }
                        )
                    }
                }
            }
        }
    }
}
