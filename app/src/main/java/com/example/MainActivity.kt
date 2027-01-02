// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.AppThemeMode
import com.example.data.local.SessionPreferences
import com.example.data.local.SubscriptionBlockReason
import com.example.data.local.UserSession
import com.example.data.repository.AdvertRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.DirectoryRatingRepository
import com.example.data.repository.QuotationRepository
import com.example.data.repository.SellerRepository
import com.example.data.repository.SiteSabiGrowthRepository
import com.example.data.repository.ToolListingRepository
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.RatingTargetType
import com.example.domain.model.TradeType
import com.example.pdf.PdfStylePreset
import com.example.pdf.QuotePdfGenerator
import com.example.ui.components.MarketMaterialPickerDialog
import com.example.ui.components.SubmitRatingDialog
import com.example.ui.screens.*
import com.example.ui.theme.QuoteRidgeTheme
import com.example.ui.viewmodel.AdvertViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.QuoteViewModel
import com.example.ui.viewmodel.SellerViewModel
import com.example.ui.viewmodel.ToolMarketViewModel
import kotlinx.coroutines.launch

object Routes {
    const val DASHBOARD = "dashboard"
    const val SELLER_HOME = "seller_home"
    const val TOOL_MARKET = "tool_market"
    const val DIRECTORY = "directory"
    const val MARKET_RATES = "market_rates"
    const val ADMIN_USERS = "admin_users"
    const val PROFILE = "profile"
    const val QUOTE_BUILDER = "quote_builder"
    const val QUOTE_DETAIL = "quote_detail"
    const val MERGE_QUOTATIONS = "merge_quotations"
    const val ABOUT_US = "about_us"
    const val SUBSCRIPTION_PLANS = "subscription_plans"
    const val ADVERT_SUBSCRIPTIONS = "advert_subscriptions"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.quotationDao()
        val customerDao = db.customerProfileDao()
        val projectDao = db.projectDao()
        val artisanServiceDao = db.artisanServiceDao()
        val sellerProductDao = db.sellerProductDao()
        val directoryRatingDao = db.directoryRatingDao()
        val toolListingDao = db.toolListingDao()
        val advertDao = db.advertDao()
        val growthRepo = SiteSabiGrowthRepository(db.siteSabiGrowthDao())
        val sessionPrefs = SessionPreferences(applicationContext)
        val authRepo = AuthRepository(dao, sessionPrefs)
        val quoteRepo = QuotationRepository(dao, customerDao, projectDao, artisanServiceDao, authRepo)
        val sellerRepo = SellerRepository(sellerProductDao)
        val directoryRepo = DirectoryRatingRepository(directoryRatingDao, sessionPrefs)
        val toolRepo = ToolListingRepository(toolListingDao)
        val advertRepo = AdvertRepository(advertDao)

        setContent {
            val themeMode by sessionPrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val pdfStylePreset by sessionPrefs.pdfStylePresetFlow.collectAsStateWithLifecycle(initialValue = PdfStylePreset.CLASSIC_SLATE)
            val appScope = rememberCoroutineScope()

            QuoteRidgeTheme(themeMode = themeMode) {
                val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory(authRepo))
                val quoteViewModel: QuoteViewModel = viewModel(factory = QuoteViewModel.Factory(quoteRepo))
                val sellerViewModel: SellerViewModel = viewModel(factory = SellerViewModel.Factory(sellerRepo))
                val directoryViewModel: DirectoryViewModel = viewModel(factory = DirectoryViewModel.Factory(directoryRepo))
                val toolMarketViewModel: ToolMarketViewModel = viewModel(factory = ToolMarketViewModel.Factory(toolRepo))
                val advertViewModel: AdvertViewModel = viewModel(factory = AdvertViewModel.Factory(advertRepo))

                val session by authViewModel.sessionState.collectAsStateWithLifecycle()
                val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
                val directoryUiState by directoryViewModel.uiState.collectAsStateWithLifecycle()
                val activeAdverts by advertViewModel.activeAdverts.collectAsStateWithLifecycle()
                val builderState by quoteViewModel.builderState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    advertViewModel.refreshPublicAdverts()
                }
                val nowEpoch = authUiState.authoritativeNowEpoch
                val isClockTampered = authUiState.isClockTampered
                val lifecycleOwner = LocalLifecycleOwner.current
                var pendingOpenQuoteId by remember { mutableStateOf<Long?>(null) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            authViewModel.refreshProfileSilently()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(session?.userId) {
                    while (true) {
                        kotlinx.coroutines.delay(30_000L)
                        authViewModel.evaluateClockTick()
                    }
                }

                LaunchedEffect(builderState.savedQuoteId) {
                    val savedId = builderState.savedQuoteId
                    if (savedId != null && savedId > 0L) {
                        val isRevision = builderState.lastSaveWasRevision
                        quoteViewModel.clearSavedFlag()
                        if (!isRevision) {
                            authViewModel.onLocalQuoteCreated()
                        }
                        pendingOpenQuoteId = savedId
                    }
                }

                val sessionBlockReason = session?.blockReason(nowEpoch, isClockTampered)
                val isHardLocked = sessionBlockReason == SubscriptionBlockReason.SUSPENDED ||
                    sessionBlockReason == SubscriptionBlockReason.CLOCK_TAMPERED
                LaunchedEffect(isHardLocked) {
                    if (isHardLocked) {
                        pendingOpenQuoteId = null
                    }
                }

                var publicScreen by rememberSaveable { mutableStateOf("HOME") } // HOME | SERVICE_PLACE | MARKET_PLACE | LOGIN | ABOUT | PLANS | ADVERTS

                when {
                    session == null && (authUiState.isCheckingSetup || authUiState.needsFirstRunSetup || publicScreen == "LOGIN") -> {
                        AuthGateScreen(
                            uiState = authUiState,
                            onLogin = authViewModel::login,
                            onBootstrapAdmin = authViewModel::bootstrapFirstAdmin,
                            onClearMessages = authViewModel::clearMessages,
                            onDismissForcedLogout = authViewModel::dismissForcedLogoutMessage,
                            onRecheckSetup = authViewModel::checkInitialSetupAndSync,
                            onRemoveRememberedAccount = authViewModel::removeRememberedAccount,
                            onBackToHome = { publicScreen = "HOME" }
                        )
                    }

                    session == null && (publicScreen == "SERVICE_PLACE" || publicScreen == "MARKET_PLACE") -> {
                        LaunchedEffect(publicScreen) {
                            directoryViewModel.loadMyRatings(null)
                        }
                        DirectoryAndRatingsScreen(
                            session = null,
                            uiState = directoryUiState,
                            initialPortal = publicScreen,
                            exitOnBackFromInitial = true,
                            onBack = { publicScreen = "HOME" },
                            onLoadProviders = { role, search, category, state, lga, market ->
                                directoryViewModel.loadProviders(
                                    roleFilter = role,
                                    search = search,
                                    category = category,
                                    state = state,
                                    lga = lga,
                                    marketOrPlaza = market
                                )
                            },
                            onLoadProducts = { search, category, state, lga, market, sortMode ->
                                directoryViewModel.loadProducts(
                                    search = search,
                                    category = category,
                                    state = state,
                                    lga = lga,
                                    marketOrPlaza = market,
                                    sortMode = sortMode
                                )
                            },
                            onChangeSort = directoryViewModel::setSortMode,
                            onOpenRating = { type, id, title, subtitle, avg, count ->
                                directoryViewModel.openRatingDialog(
                                    targetType = type,
                                    targetId = id,
                                    targetTitle = title,
                                    targetSubtitle = subtitle,
                                    avgRating = avg,
                                    ratingCount = count,
                                    session = null
                                )
                            },
                            onCloseRating = directoryViewModel::closeRatingDialog,
                            onSubmitRating = { name, stars, comment ->
                                directoryViewModel.submitRating(null, name, stars, comment)
                            },
                            onClearMessages = directoryViewModel::clearMessages,
                            activeAdverts = activeAdverts,
                            onSetUserCoordinates = { lat, lng -> directoryViewModel.setUserCoordinates(lat, lng) },
                            onToggleNearestProviders = directoryViewModel::toggleSortProvidersByNearest,
                            growthRepository = growthRepo
                        )
                    }

                    session == null && publicScreen == "ABOUT" -> {
                        AboutUsScreen(
                            repository = growthRepo,
                            session = null,
                            onBack = { publicScreen = "HOME" }
                        )
                    }

                    session == null && publicScreen == "PLANS" -> {
                        SubscriptionPlansScreen(
                            repository = growthRepo,
                            paymentConfig = authUiState.paymentConfig,
                            session = null,
                            onBack = { publicScreen = "HOME" }
                        )
                    }

                    session == null && publicScreen == "ADVERTS" -> {
                        AdvertSubscriptionsScreen(
                            repository = growthRepo,
                            paymentConfig = authUiState.paymentConfig,
                            session = null,
                            onBack = { publicScreen = "HOME" }
                        )
                    }

                    session == null && publicScreen == "TOOLS" -> {
                        val publicToolUiState by toolMarketViewModel.uiState.collectAsStateWithLifecycle()
                        ToolMarketScreen(
                            session = null,
                            uiState = publicToolUiState,
                            activeAdverts = activeAdverts,
                            onRefreshMarket = { type, category, state, lga, availableOnly, search ->
                                toolMarketViewModel.refreshMarketplace(
                                    typeFilter = type,
                                    categoryFilter = category,
                                    stateFilter = state,
                                    lgaFilter = lga,
                                    availableOnly = availableOnly,
                                    searchQuery = search
                                )
                            },
                            onClearMessages = toolMarketViewModel::clearMessages,
                            onBack = { publicScreen = "HOME" }
                        )
                    }

                    session == null -> {
                        LaunchedEffect(Unit) {
                            authViewModel.refreshSubscriptionSettings()
                            advertViewModel.refreshPublicAdverts()
                        }
                        PublicMarketplaceHomeScreen(
                            paymentConfig = authUiState.paymentConfig,
                            activeAdverts = activeAdverts,
                            onOpenServicesMarket = { publicScreen = "SERVICE_PLACE" },
                            onOpenMaterialsMarket = { publicScreen = "MARKET_PLACE" },
                            onOpenLogin = { publicScreen = "LOGIN" },
                            onOpenAboutUs = { publicScreen = "ABOUT" },
                            onOpenPlans = { publicScreen = "PLANS" },
                            onOpenAdverts = { publicScreen = "ADVERTS" },
                            onOpenToolsMarket = { publicScreen = "TOOLS" }
                        )
                    }

                    isHardLocked -> {
                        SubscriptionExpiredScreen(
                            session = session!!,
                            nowEpoch = nowEpoch,
                            clockTampered = isClockTampered,
                            pendingOfflineSyncCount = authUiState.pendingOfflineSyncCount,
                            paymentConfig = authUiState.paymentConfig,
                            isLoading = authUiState.isLoading,
                            errorMessage = authUiState.errorMessage,
                            successMessage = authUiState.successMessage,
                            onRefresh = authViewModel::refreshProfile,
                            onRefreshPaymentSettings = authViewModel::refreshSubscriptionSettings,
                            onClearMessages = authViewModel::clearMessages,
                            onLogout = authViewModel::logout
                        )
                    }

                    else -> {
                        val activeSession = session!!
                        LaunchedEffect(activeSession.userId, activeSession.role) {
                            quoteViewModel.setActiveUser(activeSession.userId)
                            sellerViewModel.bindSeller(activeSession)
                            if (!activeSession.isAdmin && !activeSession.isSeller) {
                                toolMarketViewModel.bindUser(activeSession)
                            }
                        }
                        AuthenticatedAppShell(
                            session = activeSession,
                            nowEpoch = nowEpoch,
                            isClockTampered = isClockTampered,
                            themeMode = themeMode,
                            pdfStylePreset = pdfStylePreset,
                            pendingOpenQuoteId = pendingOpenQuoteId,
                            onConsumedPendingOpenQuote = { pendingOpenQuoteId = null },
                            onChangeThemeMode = { mode -> appScope.launch { sessionPrefs.setThemeMode(mode) } },
                            onChangePdfStylePreset = { style -> appScope.launch { sessionPrefs.setPdfStylePreset(style) } },
                            authViewModel = authViewModel,
                            quoteViewModel = quoteViewModel,
                            sellerViewModel = sellerViewModel,
                            directoryViewModel = directoryViewModel,
                            toolMarketViewModel = toolMarketViewModel,
                            advertViewModel = advertViewModel,
                            growthRepository = growthRepo,
                            quoteRepository = quoteRepo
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
    nowEpoch: Long,
    isClockTampered: Boolean,
    themeMode: AppThemeMode,
    pdfStylePreset: PdfStylePreset,
    pendingOpenQuoteId: Long?,
    onConsumedPendingOpenQuote: () -> Unit,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onChangePdfStylePreset: (PdfStylePreset) -> Unit,
    authViewModel: AuthViewModel,
    quoteViewModel: QuoteViewModel,
    sellerViewModel: SellerViewModel,
    directoryViewModel: DirectoryViewModel,
    toolMarketViewModel: ToolMarketViewModel,
    advertViewModel: AdvertViewModel,
    growthRepository: SiteSabiGrowthRepository,
    quoteRepository: QuotationRepository
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val shellScope = rememberCoroutineScope()

    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val quotations by quoteViewModel.quotations.collectAsStateWithLifecycle()
    val projects by quoteViewModel.projects.collectAsStateWithLifecycle()
    val savedCustomers by quoteViewModel.customers.collectAsStateWithLifecycle()
    val customersWithQuotations by quoteViewModel.customersWithQuotations.collectAsStateWithLifecycle()
    val marketRates by quoteViewModel.marketRates.collectAsStateWithLifecycle()
    val artisanServices by quoteViewModel.artisanServices.collectAsStateWithLifecycle()
    val builderState by quoteViewModel.builderState.collectAsStateWithLifecycle()
    val selectedQuote by quoteViewModel.selectedQuote.collectAsStateWithLifecycle()
    val generatedPdf by quoteViewModel.generatedPdf.collectAsStateWithLifecycle()
    val mergedPdfFile by quoteViewModel.mergedPdfFile.collectAsStateWithLifecycle()
    val quoteToast by quoteViewModel.toastMessage.collectAsStateWithLifecycle()
    val sellerProducts by sellerViewModel.products.collectAsStateWithLifecycle()
    val sellerUiState by sellerViewModel.uiState.collectAsStateWithLifecycle()
    val directoryUiState by directoryViewModel.uiState.collectAsStateWithLifecycle()
    val myTools by toolMarketViewModel.myTools.collectAsStateWithLifecycle()
    val toolMarketUiState by toolMarketViewModel.uiState.collectAsStateWithLifecycle()
    val activeAdverts by advertViewModel.activeAdverts.collectAsStateWithLifecycle()
    val allAdverts by advertViewModel.allAdverts.collectAsStateWithLifecycle()
    val advertsBusy by advertViewModel.busy.collectAsStateWithLifecycle()
    val advertMessage by advertViewModel.message.collectAsStateWithLifecycle()
    var showSellerAddDialog by rememberSaveable(session.userId) { mutableStateOf(false) }
    var marketPickerMode by remember { mutableStateOf<String?>(null) } // "MANUAL", "DRAFT", or "DETAIL:<quoteId>"

    LaunchedEffect(quoteToast) {
        quoteToast?.let {
            snackbarHostState.showSnackbar(it)
            quoteViewModel.clearToast()
        }
    }

    LaunchedEffect(advertMessage) {
        advertMessage?.let {
            snackbarHostState.showSnackbar(it)
            advertViewModel.clearMessage()
        }
    }

    LaunchedEffect(authUiState.successMessage, authUiState.errorMessage) {
        val msg = authUiState.successMessage ?: authUiState.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            authViewModel.clearMessages()
        }
    }

    LaunchedEffect(pendingOpenQuoteId) {
        if (pendingOpenQuoteId != null && pendingOpenQuoteId > 0L) {
            onConsumedPendingOpenQuote()
            val reason = session.blockReason(nowEpoch, isClockTampered)
            if (reason != SubscriptionBlockReason.SUSPENDED && reason != SubscriptionBlockReason.CLOCK_TAMPERED) {
                navController.navigate("${Routes.QUOTE_DETAIL}/$pendingOpenQuoteId") {
                    popUpTo(Routes.DASHBOARD)
                }
            }
        }
    }

    // Admin is strictly the App Owner (manages Artisan/Engineer/Seller accounts & subscription limits only).
    // Sellers manage their shop profile & product catalog; Artisans & Engineers use Projects & Quotations.
    val startDestination = when {
        session.isAdmin -> Routes.ADMIN_USERS
        session.isSeller -> Routes.SELLER_HOME
        else -> Routes.DASHBOARD
    }
    val tabs = remember(session.isAdmin, session.isSeller) {
        when {
            session.isAdmin -> listOf(
                TopTab(Routes.ADMIN_USERS, "Accounts", Icons.Default.AdminPanelSettings, "nav_admin"),
                TopTab(Routes.PROFILE, "Owner", Icons.Default.ManageAccounts, "nav_profile")
            )
            session.isSeller -> listOf(
                TopTab(Routes.SELLER_HOME, "Shop", Icons.Default.Storefront, "nav_seller_home"),
                TopTab(Routes.DIRECTORY, "Directory", Icons.Default.Star, "nav_directory"),
                TopTab(Routes.PROFILE, "Account", Icons.Default.ManageAccounts, "nav_profile")
            )
            else -> listOf(
                TopTab(Routes.DASHBOARD, "Quotes", Icons.Default.Dashboard, "nav_dashboard"),
                TopTab(Routes.MARKET_RATES, "Catalog", Icons.Default.Inventory2, "nav_rates"),
                TopTab(Routes.TOOL_MARKET, "Tools", Icons.Default.Handyman, "nav_tools"),
                TopTab(Routes.DIRECTORY, "Directory", Icons.Default.Star, "nav_directory"),
                TopTab(Routes.PROFILE, "Account", Icons.Default.ManageAccounts, "nav_profile")
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopChrome = currentRoute in tabs.map { it.route }
    var showWorkspaceDirectory by rememberSaveable(session.userId) { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (session.isSeller && currentRoute == Routes.SELLER_HOME) {
                    ExtendedFloatingActionButton(
                        onClick = { showSellerAddDialog = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Add Product") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_product")
                    )
                } else if (!session.isAdmin && !session.isSeller && currentRoute == Routes.DASHBOARD && showWorkspaceDirectory) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            quoteViewModel.startGuidedDraft(session.enabledTrades())
                            navController.navigate(Routes.QUOTE_BUILDER)
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Draft Quotation") },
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
                                        popUpTo(startDestination) { saveState = true }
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
                                        popUpTo(startDestination) { saveState = true }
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
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.SELLER_HOME) {
                        val sellerPriceLists by quoteRepository.observeSellerPriceLists(session.userId)
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        SellerDashboardScreen(
                            session = session,
                            products = sellerProducts,
                            isSyncing = sellerUiState.isSyncing,
                            isSaving = sellerUiState.isSaving,
                            toastMessage = sellerUiState.toastMessage,
                            errorMessage = sellerUiState.errorMessage,
                            showAddDialogExternal = showSellerAddDialog,
                            onDismissExternalAddDialog = { showSellerAddDialog = false },
                            onDismissMessages = sellerViewModel::clearMessages,
                            onOpenEditShopProfile = {
                                navController.navigate(Routes.PROFILE) {
                                    popUpTo(startDestination) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSync = { sellerViewModel.syncProducts(session, silent = false) },
                            onSaveProduct = { draft, onDone ->
                                sellerViewModel.saveProduct(session, draft, onDone)
                            },
                            onQuickUpdate = { product, price, qty, avail, neg, onDone ->
                                sellerViewModel.quickUpdateProduct(session, product, price, qty, avail, neg, onDone)
                            },
                            onToggleAvailability = { product, avail ->
                                sellerViewModel.toggleAvailability(session, product, avail)
                            },
                            onDeleteProduct = { product ->
                                sellerViewModel.deleteProduct(session, product)
                            },
                            savedPriceLists = sellerPriceLists,
                            onSavePriceList = { draft, onSaved ->
                                shellScope.launch {
                                    val id = quoteRepository.saveSellerPriceList(draft, session)
                                    onSaved(id)
                                }
                            },
                            onDeletePriceList = { id ->
                                shellScope.launch {
                                    quoteRepository.deleteSellerPriceList(id)
                                }
                            }
                        )
                    }

                    composable(Routes.TOOL_MARKET) {
                        ToolMarketScreen(
                            session = session,
                            myTools = myTools,
                            uiState = toolMarketUiState,
                            activeAdverts = activeAdverts,
                            onRefreshMarket = { type, category, state, lga, availableOnly, search ->
                                toolMarketViewModel.refreshMarketplace(
                                    typeFilter = type,
                                    categoryFilter = category,
                                    stateFilter = state,
                                    lgaFilter = lga,
                                    availableOnly = availableOnly,
                                    searchQuery = search
                                )
                            },
                            onSyncMyTools = { toolMarketViewModel.syncMyTools(session, silent = false) },
                            onSaveTool = { draft, onDone ->
                                toolMarketViewModel.saveTool(session, draft, onDone)
                            },
                            onToggleAvailability = { tool, avail ->
                                toolMarketViewModel.toggleAvailability(session, tool, avail)
                            },
                            onDeleteTool = { tool ->
                                toolMarketViewModel.deleteTool(session, tool)
                            },
                            onClearMessages = toolMarketViewModel::clearMessages
                        )
                    }

                    composable(Routes.DIRECTORY) {
                        LaunchedEffect(session.userId) {
                            directoryViewModel.loadMyRatings(session)
                        }
                        DirectoryAndRatingsScreen(
                            session = session,
                            uiState = directoryUiState,
                            onBack = { navController.popBackStack() },
                            onLoadProviders = { role, search, category, state, lga, market ->
                                directoryViewModel.loadProviders(
                                    roleFilter = role,
                                    search = search,
                                    category = category,
                                    state = state,
                                    lga = lga,
                                    marketOrPlaza = market
                                )
                            },
                            onLoadProducts = { search, category, state, lga, market, sortMode ->
                                directoryViewModel.loadProducts(
                                    search = search,
                                    category = category,
                                    state = state,
                                    lga = lga,
                                    marketOrPlaza = market,
                                    sortMode = sortMode
                                )
                            },
                            onChangeSort = directoryViewModel::setSortMode,
                            onOpenRating = { type, id, title, subtitle, avg, count ->
                                directoryViewModel.openRatingDialog(
                                    targetType = type,
                                    targetId = id,
                                    targetTitle = title,
                                    targetSubtitle = subtitle,
                                    avgRating = avg,
                                    ratingCount = count,
                                    session = session
                                )
                            },
                            onCloseRating = directoryViewModel::closeRatingDialog,
                            onSubmitRating = { name, stars, comment ->
                                directoryViewModel.submitRating(session, name, stars, comment)
                            },
                            onClearMessages = directoryViewModel::clearMessages,
                            activeAdverts = activeAdverts,
                            onSetUserCoordinates = { lat, lng -> directoryViewModel.setUserCoordinates(lat, lng) },
                            onToggleNearestProviders = directoryViewModel::toggleSortProvidersByNearest,
                            growthRepository = growthRepository
                        )
                    }

                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            session = session,
                            nowEpoch = nowEpoch,
                            themeMode = themeMode,
                            quotations = quotations,
                            projects = projects,
                            savedCustomers = savedCustomers,
                            customersWithQuotations = customersWithQuotations,
                            isSupabaseConfigured = authUiState.isSupabaseConfigured,
                            pendingOfflineSyncCount = authUiState.pendingOfflineSyncCount,
                            paymentConfig = authUiState.paymentConfig,
                            onRefreshPaymentSettings = authViewModel::refreshSubscriptionSettings,
                            showWorkspaceDirectory = showWorkspaceDirectory,
                            onShowWorkspaceDirectoryChange = { showWorkspaceDirectory = it },
                            onOpenMergeQuotations = {
                                navController.navigate(Routes.MERGE_QUOTATIONS)
                            },
                            onSyncPendingQuotes = authViewModel::refreshProfile,
                            onCycleThemeMode = onChangeThemeMode,
                            onCreateQuote = { trade, project, mode, workCategory ->
                                if (project != null) {
                                    quoteViewModel.startGuidedDraft(
                                        enabledTrades = session.enabledTrades(),
                                        project = project
                                    )
                                } else {
                                    quoteViewModel.startNewQuote(
                                        tradeType = trade,
                                        project = null,
                                        mode = mode,
                                        workCategory = workCategory,
                                        allowedTrades = session.enabledTrades()
                                    )
                                }
                                navController.navigate(Routes.QUOTE_BUILDER)
                            },
                            onCreateProject = { title, address, trade, desc, customerId, startEpoch, status ->
                                quoteViewModel.createProject(session.userId, title, address, trade, desc, customerId, startEpoch, status)
                            },
                            onUpdateProject = quoteViewModel::updateProject,
                            onUpdateProjectStatus = quoteViewModel::updateProjectStatus,
                            onDeleteProject = quoteViewModel::deleteProject,
                            onSaveCustomer = { existingId, name, phone, email, company, addr, notes ->
                                quoteViewModel.saveCustomerProfile(session.userId, existingId, name, phone, email, company, addr, notes)
                            },
                            onDeleteCustomer = quoteViewModel::deleteCustomerProfile,
                            onOpenQuote = { id ->
                                navController.navigate("${Routes.QUOTE_DETAIL}/$id")
                            },
                            onDeleteQuote = quoteViewModel::deleteQuote,
                            onReviseQuote = { details ->
                                if (quoteViewModel.openSavedQuoteForEdit(details, session, nowEpoch, isClockTampered)) {
                                    navController.navigate(Routes.QUOTE_BUILDER)
                                }
                            },
                            onDuplicateQuote = { details ->
                                if (quoteViewModel.duplicateQuote(details, session, nowEpoch, isClockTampered)) {
                                    navController.navigate(Routes.QUOTE_BUILDER)
                                }
                            },
                            onUpdateQuoteStatus = quoteViewModel::updateQuoteStatus,
                            onCreateQuoteForCustomer = { customer, _, _, _ ->
                                quoteViewModel.startGuidedDraft(
                                    enabledTrades = session.enabledTrades(),
                                    customer = customer
                                )
                                navController.navigate(Routes.QUOTE_BUILDER)
                            },
                            onStartGuidedDraft = {
                                quoteViewModel.startGuidedDraft(session.enabledTrades())
                                navController.navigate(Routes.QUOTE_BUILDER)
                            }
                        )
                    }

                    composable(Routes.MARKET_RATES) {
                        MarketRatesScreen(
                            rates = marketRates,
                            services = artisanServices,
                            enabledTrades = session.enabledTrades(),
                            isAdmin = session.isAdmin,
                            currentUserId = session.userId,
                            onUpdateRate = quoteViewModel::updateMarketRate,
                            onAddCustomMaterial = { label, category, unit, price, unitQuantity ->
                                quoteViewModel.addCustomMaterial(
                                    ownerUserId = session.userId,
                                    label = label,
                                    category = category,
                                    unit = unit,
                                    unitPriceNgn = price,
                                    unitQuantity = unitQuantity
                                )
                            },
                            onDeleteCustomMaterial = quoteViewModel::deleteCustomMaterial,
                            onUpdateServicePrice = quoteViewModel::updateArtisanServicePrice,
                            onAddCustomService = { name, tradeCat, desc, unitLabel, price, unitQuantity, days ->
                                quoteViewModel.addCustomArtisanService(
                                    ownerUserId = session.userId,
                                    name = name,
                                    tradeCategory = tradeCat,
                                    description = desc,
                                    unitLabel = unitLabel,
                                    unitPriceNgn = price,
                                    estimatedDays = days,
                                    unitQuantity = unitQuantity
                                )
                            },
                            onDeleteCustomService = quoteViewModel::deleteCustomArtisanService
                        )
                    }

                    composable(Routes.ADMIN_USERS) {
                        if (session.isAdmin) {
                            AdminUsersScreen(
                                session = session,
                                authUiState = authUiState,
                                onRefreshUsers = authViewModel::loadManagedUsers,
                                onCreateUser = { payload ->
                                    authViewModel.createManagedUser(
                                        email = payload.email,
                                        password = payload.password,
                                        fullName = payload.fullName,
                                        businessName = payload.businessName,
                                        businessPhone = payload.businessPhone,
                                        businessAddress = payload.businessAddress,
                                        role = payload.role,
                                        subscriptionEndEpoch = payload.subscriptionEndEpoch,
                                        maxQuotes = payload.maxQuotes,
                                        maxDevices = payload.maxDevices,
                                        allowedVerticals = payload.allowedVerticals,
                                        customPlanPriceNgn = payload.customPlanPriceNgn,
                                        adminNotes = payload.adminNotes,
                                        quoteLimitPeriod = payload.quoteLimitPeriod,
                                        quoteLimitCustomDays = payload.quoteLimitCustomDays,
                                        attendantName = payload.attendantName,
                                        contactNumbers = payload.contactNumbers,
                                        contactEmail = payload.contactEmail,
                                        shopNumber = payload.shopNumber,
                                        state = payload.state,
                                        lga = payload.lga,
                                        marketOrPlaza = payload.marketOrPlaza,
                                        productCategories = payload.productCategories,
                                        latitude = payload.latitude,
                                        longitude = payload.longitude
                                    )
                                },
                                onUpdateSubscription = { payload ->
                                    authViewModel.updateSubscription(
                                        targetUserId = payload.targetUserId,
                                        newEndEpoch = payload.newEndEpoch,
                                        maxQuotes = payload.maxQuotes,
                                        isActive = payload.isActive,
                                        allowedVerticals = payload.allowedVerticals,
                                        resetQuotesUsed = payload.resetQuotesUsed,
                                        maxDevices = payload.maxDevices,
                                        role = payload.role,
                                        fullName = payload.fullName,
                                        businessName = payload.businessName,
                                        businessPhone = payload.businessPhone,
                                        businessAddress = payload.businessAddress,
                                        quotesUsedOverride = payload.quotesUsedOverride,
                                        customPlanPriceNgn = payload.customPlanPriceNgn,
                                        clearCustomPlanPrice = payload.clearCustomPlanPrice,
                                        adminNotes = payload.adminNotes,
                                        quoteLimitPeriod = payload.quoteLimitPeriod,
                                        quoteLimitCustomDays = payload.quoteLimitCustomDays,
                                        attendantName = payload.attendantName,
                                        contactNumbers = payload.contactNumbers,
                                        contactEmail = payload.contactEmail,
                                        shopNumber = payload.shopNumber,
                                        state = payload.state,
                                        lga = payload.lga,
                                        marketOrPlaza = payload.marketOrPlaza,
                                        productCategories = payload.productCategories,
                                        latitude = payload.latitude,
                                        longitude = payload.longitude,
                                        clearLocationCoordinates = payload.clearLocationCoordinates
                                    )
                                },
                                onUpdatePaymentSettings = authViewModel::updateSubscriptionSettings,
                                onRefreshPaymentSettings = authViewModel::refreshSubscriptionSettings,
                                onResetUserPassword = authViewModel::resetManagedUserPassword,
                                onRevokeUserDevices = authViewModel::revokeManagedUserDevices,
                                onSetUserPlanTier = authViewModel::adminSetUserPlanTier,
                                adverts = allAdverts,
                                advertsBusy = advertsBusy,
                                onRefreshAdverts = { advertViewModel.adminLoadAdverts(session) },
                                onSaveAdvert = { draft, onDone -> advertViewModel.adminSaveAdvert(session, draft, onDone) },
                                onDeleteAdvert = { advertId -> advertViewModel.adminDeleteAdvert(session, advertId) }
                            )
                        }
                    }

                    composable(Routes.PROFILE) {
                        ProfileSettingsScreen(
                            session = session,
                            nowEpoch = nowEpoch,
                            themeMode = themeMode,
                            pdfStylePreset = pdfStylePreset,
                            quoteCount = quotations.size,
                            isSupabaseConfigured = authUiState.isSupabaseConfigured,
                            isSyncing = authUiState.isLoading || authUiState.isUpdatingPaymentSettings,
                            pendingOfflineSyncCount = authUiState.pendingOfflineSyncCount,
                            paymentConfig = authUiState.paymentConfig,
                            onChangeThemeMode = onChangeThemeMode,
                            onChangePdfStylePreset = onChangePdfStylePreset,
                            onSyncProfile = authViewModel::refreshProfile,
                            onRefreshPaymentSettings = authViewModel::refreshSubscriptionSettings,
                            onOpenAdminOwnerSettings = if (session.isAdmin) {
                                {
                                    navController.navigate(Routes.ADMIN_USERS) {
                                        popUpTo(startDestination) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            } else null,
                            onUpdateBranding = { payload ->
                                authViewModel.updateMyBranding(
                                    fullName = payload.fullName,
                                    businessName = payload.businessName,
                                    businessPhone = payload.businessPhone,
                                    businessAddress = payload.businessAddress,
                                    attendantName = payload.attendantName,
                                    contactNumbers = payload.contactNumbers,
                                    contactEmail = payload.contactEmail,
                                    shopNumber = payload.shopNumber,
                                    state = payload.state,
                                    lga = payload.lga,
                                    marketOrPlaza = payload.marketOrPlaza,
                                    productCategories = payload.productCategories,
                                    latitude = payload.latitude,
                                    longitude = payload.longitude,
                                    clearLocationCoordinates = payload.clearLocationCoordinates
                                )
                            },
                            onUpdateLogo = authViewModel::updateMyLogo,
                            onUpdateWhatsappNumber = authViewModel::updateMyWhatsappNumber,
                            onChangePassword = authViewModel::changeMyPassword,
                            onLogout = authViewModel::logout,
                            growthRepository = growthRepository,
                            onOpenPlans = { navController.navigate(Routes.SUBSCRIPTION_PLANS) },
                            onOpenAdverts = { navController.navigate(Routes.ADVERT_SUBSCRIPTIONS) },
                            onOpenAboutUs = { navController.navigate(Routes.ABOUT_US) }
                        )
                    }

                    composable(Routes.ABOUT_US) {
                        AboutUsScreen(
                            repository = growthRepository,
                            session = session,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SUBSCRIPTION_PLANS) {
                        SubscriptionPlansScreen(
                            repository = growthRepository,
                            paymentConfig = authUiState.paymentConfig,
                            session = session,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ADVERT_SUBSCRIPTIONS) {
                        AdvertSubscriptionsScreen(
                            repository = growthRepository,
                            paymentConfig = authUiState.paymentConfig,
                            session = session,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.MERGE_QUOTATIONS) {
                        var activeMergeStyle by remember(pdfStylePreset) { mutableStateOf(pdfStylePreset) }
                        MergeQuotationsScreen(
                            session = session,
                            quotations = quotations,
                            mergedPdfFile = mergedPdfFile,
                            pdfStylePreset = activeMergeStyle,
                            onChangePdfStylePreset = { style ->
                                activeMergeStyle = style
                                onChangePdfStylePreset(style)
                            },
                            onBack = { navController.popBackStack() },
                            onPreviewMergedPdf = { orderedQuotes, title, notes, onReady ->
                                quoteViewModel.generateMergedPdf(
                                    context = context,
                                    orderedQuotes = orderedQuotes,
                                    mergedTitle = title,
                                    mergedNotes = notes,
                                    session = session,
                                    pdfStyle = activeMergeStyle,
                                    onReady = onReady
                                )
                            },
                            onSaveMergedPdf = { orderedQuotes, title, notes ->
                                quoteViewModel.saveMergedPdfToDevice(
                                    context = context,
                                    orderedQuotes = orderedQuotes,
                                    mergedTitle = title,
                                    mergedNotes = notes,
                                    session = session,
                                    pdfStyle = activeMergeStyle
                                )
                            },
                            onPrintMergedPdf = { orderedQuotes, title, notes ->
                                quoteViewModel.printMergedPdf(
                                    context = context,
                                    orderedQuotes = orderedQuotes,
                                    mergedTitle = title,
                                    mergedNotes = notes,
                                    session = session,
                                    pdfStyle = activeMergeStyle
                                )
                            }
                        )
                    }

                    composable(Routes.QUOTE_BUILDER) {
                        QuoteBuilderScreen(
                            session = session,
                            state = builderState,
                            savedCustomers = savedCustomers,
                            savedProjects = projects,
                            availableServices = artisanServices,
                            onBack = { navController.popBackStack() },
                            onSelectTrade = { trade ->
                                if (!session.supportsTrade(trade)) return@QuoteBuilderScreen
                                quoteViewModel.updateBuilder {
                                    it.copy(
                                        selectedTrade = trade,
                                        workerCount = if (it.workCategory == QuoteWorkCategory.MAINTENANCE || it.executionMode == QuoteExecutionMode.MAINTENANCE) 2 else trade.defaultWorkers,
                                        customLaborFee = null
                                    )
                                }
                            },
                            onSelectCustomer = quoteViewModel::selectSavedCustomer,
                            onSelectProject = { proj ->
                                quoteViewModel.selectSavedProject(proj, session.enabledTrades())
                            },
                            onToggleService = quoteViewModel::toggleArtisanService,
                            onUpdateServiceQty = quoteViewModel::updateServiceQuantity,
                            onUpdateState = quoteViewModel::updateBuilder,
                            onEditLineItem = quoteViewModel::updateLineItemOverride,
                            onEditStageDays = quoteViewModel::updateStageDuration,
                            onSave = {
                                quoteViewModel.saveCurrentQuote(
                                    session = session,
                                    authoritativeNowEpoch = nowEpoch,
                                    clockTampered = isClockTampered
                                )
                            },
                            onEditLineItemDetails = quoteViewModel::updateLineItemDetails,
                            onAddCustomLineItem = quoteViewModel::addCustomLineItemToDraft,
                            onRemoveLineItem = quoteViewModel::removeLineItemFromDraft,
                            onResetLineItem = quoteViewModel::resetLineItemOverride,
                            onRestoreExcludedItems = quoteViewModel::restoreAllExcludedItems,
                            onRecalculateFromMeasurements = quoteViewModel::recalculateFromMeasurements,
                            onApplyTotalLength = quoteViewModel::applyTotalLengthToActiveTrade,
                            onQuickCreateCustomer = { name, phone, email, company, address, notes ->
                                quoteViewModel.saveCustomerQuickInBuilder(
                                    ownerUserId = session.userId,
                                    fullName = name,
                                    phone = phone,
                                    email = email,
                                    companyOrLabel = company,
                                    siteAddress = address,
                                    notes = notes
                                )
                            },
                            onQuickCreateProject = { title, address, trade, desc, customerId, startEpoch ->
                                quoteViewModel.createProjectQuickInBuilder(
                                    ownerUserId = session.userId,
                                    title = title,
                                    siteAddress = address,
                                    tradeCategory = trade,
                                    description = desc,
                                    customerId = customerId,
                                    startDateEpoch = startEpoch,
                                    allowedTrades = session.enabledTrades()
                                )
                            },
                            onQuickAddService = { name, trade, desc, unit, price, days, batchQty ->
                                quoteViewModel.addAndSelectQuickServiceInBuilder(
                                    ownerUserId = session.userId,
                                    name = name,
                                    tradeCategory = trade,
                                    description = desc,
                                    unitLabel = unit,
                                    unitPriceNgn = price,
                                    estimatedDays = days,
                                    unitQuantity = batchQty
                                )
                            },
                            onSaveAsCopy = {
                                quoteViewModel.saveCurrentQuote(
                                    session = session,
                                    authoritativeNowEpoch = nowEpoch,
                                    clockTampered = isClockTampered,
                                    saveAsNewCopy = true
                                )
                            },
                            marketRates = marketRates,
                            onSwitchDraftingMode = quoteViewModel::switchDraftingMode,
                            onAddManualRow = quoteViewModel::addManualRow,
                            onUpdateManualRow = quoteViewModel::updateManualRow,
                            onRemoveManualRow = quoteViewModel::removeManualRow,
                            onPickRateForManual = quoteViewModel::addCatalogRateToManual,
                            onPickServiceForManual = quoteViewModel::addCatalogServiceToManual,
                            onGuidedStepChange = quoteViewModel::setGuidedStep,
                            onCompleteGuidedEntry = quoteViewModel::completeGuidedEntry,
                            onEditLineItemDetailsFull = quoteViewModel::updateLineItemDetails,
                            onEditStageDetails = quoteViewModel::updateStageDetails,
                            onQuickCreateProjectWithStatus = { title, address, trade, desc, status, customerId, startEpoch ->
                                quoteViewModel.createProjectQuickInBuilder(
                                    ownerUserId = session.userId,
                                    title = title,
                                    siteAddress = address,
                                    tradeCategory = trade,
                                    description = desc,
                                    customerId = customerId,
                                    startDateEpoch = startEpoch,
                                    status = status,
                                    allowedTrades = session.enabledTrades()
                                )
                            },
                            onQuickAddServiceWithCategory = { name, tradeCatKey, desc, unit, price, days, batchQty ->
                                quoteViewModel.addAndSelectQuickServiceInBuilder(
                                    ownerUserId = session.userId,
                                    name = name,
                                    tradeCategory = builderState.selectedTrade,
                                    description = desc,
                                    unitLabel = unit,
                                    unitPriceNgn = price,
                                    estimatedDays = days,
                                    unitQuantity = batchQty,
                                    tradeCategoryKey = tradeCatKey
                                )
                            },
                            onOpenMarketPicker = { forManual ->
                                marketPickerMode = if (forManual) "MANUAL" else "DRAFT"
                            }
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
                            onUpdateNotes = quoteViewModel::updateSavedQuoteNotes,
                            onUpdateSavedLineItem = { qId, itemId, qty, rate ->
                                quoteViewModel.updateSavedLineItem(qId, itemId, qty, rate)
                            },
                            onDuplicateQuote = { details ->
                                if (quoteViewModel.duplicateQuote(details, session, nowEpoch, isClockTampered)) {
                                    navController.navigate(Routes.QUOTE_BUILDER)
                                }
                            },
                            onGeneratePdf = { quoteViewModel.generatePdfForSelected(context, session, pdfStylePreset) },
                            onPrintPdf = { quoteViewModel.printSelectedQuote(context, session, pdfStylePreset) },
                            pdfStylePreset = pdfStylePreset,
                            onChangePdfStylePreset = { newStyle ->
                                onChangePdfStylePreset(newStyle)
                                quoteViewModel.generatePdfForSelected(context, session, newStyle)
                            },
                            onEditInBuilder = { details ->
                                if (quoteViewModel.openSavedQuoteForEdit(details, session, nowEpoch, isClockTampered)) {
                                    navController.navigate(Routes.QUOTE_BUILDER)
                                }
                            },
                            onUpdateHeaderAndLogistics = quoteViewModel::updateSavedQuoteHeaderAndLogistics,
                            onUpdateSavedLineItemFull = { qId, itemId, name, spec, qty, unit, rate ->
                                quoteViewModel.updateSavedLineItem(
                                    quotationId = qId,
                                    itemId = itemId,
                                    newQuantity = qty,
                                    newUnitPrice = rate,
                                    newName = name,
                                    newSpecification = spec,
                                    newUnit = unit
                                )
                            },
                            onAddSavedLineItem = quoteViewModel::addSavedLineItem,
                            onDeleteSavedLineItem = quoteViewModel::deleteSavedLineItem,
                            onUpdateStageDuration = quoteViewModel::updateSavedStageDuration,
                            savedProjects = projects,
                            savedCustomers = savedCustomers,
                            onUpdateHeaderFull = { qId, title, clientName, phone, address, logisticsFee, workers, startDate, scopeSummary, dimSummary, projectId, customerId ->
                                quoteViewModel.updateSavedQuoteHeaderAndLogistics(
                                    quotationId = qId,
                                    title = title,
                                    clientName = clientName,
                                    clientPhone = phone,
                                    clientAddress = address,
                                    logisticsFee = logisticsFee,
                                    workerCount = workers,
                                    startDateEpoch = startDate,
                                    scopeSummary = scopeSummary,
                                    dimensionSummary = dimSummary,
                                    updateLinks = true,
                                    newProjectId = projectId,
                                    newCustomerId = customerId
                                )
                            },
                            onUpdateSavedLineItemReassigned = { qId, itemId, name, spec, qty, unit, rate, category, stageOrder, stageName ->
                                quoteViewModel.updateSavedLineItem(
                                    quotationId = qId,
                                    itemId = itemId,
                                    newQuantity = qty,
                                    newUnitPrice = rate,
                                    newName = name,
                                    newSpecification = spec,
                                    newUnit = unit,
                                    newCategory = category,
                                    newStageOrder = stageOrder,
                                    newStageName = stageName
                                )
                            },
                            onUpdateStageDetails = quoteViewModel::updateSavedStageDetails,
                            onSavePdf = { quoteViewModel.savePdfToDevice(context, session, pdfStylePreset) },
                            onSharePdf = {
                                quoteViewModel.generatePdfForSelected(context, session, pdfStylePreset) { pdf ->
                                    val shareIntent = QuotePdfGenerator.createShareIntent(
                                        context,
                                        pdf,
                                        selectedQuote?.quotation?.title ?: "Quotation"
                                    )
                                    context.startActivity(
                                        android.content.Intent.createChooser(shareIntent, "Share Quotation PDF")
                                    )
                                }
                            },
                            onOpenMarketPicker = {
                                marketPickerMode = "DETAIL:$quoteId"
                            }
                        )
                    }
                }
            }

            if (marketPickerMode != null) {
                val activeMode = marketPickerMode!!
                MarketMaterialPickerDialog(
                    uiState = directoryUiState,
                    defaultCategory = builderState.selectedTrade.shortTitle,
                    onDismiss = { marketPickerMode = null },
                    onSearch = { query, availOnly, negOnly, sortMode ->
                        directoryViewModel.loadProducts(
                            search = query,
                            availableOnly = availOnly,
                            negotiableOnly = negOnly,
                            sortMode = sortMode
                        )
                    },
                    onChangeSort = directoryViewModel::setSortMode,
                    onSelectProduct = { product ->
                        when {
                            activeMode == "MANUAL" -> quoteViewModel.addMarketProductToManual(product)
                            activeMode == "DRAFT" -> quoteViewModel.addMarketProductToDraft(product)
                            activeMode.startsWith("DETAIL:") -> {
                                val targetQuoteId = activeMode.removePrefix("DETAIL:").toLongOrNull() ?: 0L
                                if (targetQuoteId > 0L) {
                                    quoteViewModel.addSavedLineItemFromMarket(targetQuoteId, product)
                                }
                            }
                        }
                        marketPickerMode = null
                    },
                    onRateProduct = { product ->
                        directoryViewModel.openRatingDialog(
                            targetType = RatingTargetType.PRODUCT,
                            targetId = product.productUid,
                            targetTitle = product.name,
                            targetSubtitle = product.sellerDisplayWithShop,
                            avgRating = product.productAvgRating,
                            ratingCount = product.productRatingCount,
                            session = session
                        )
                    }
                )
            }

            if (marketPickerMode != null && directoryUiState.activeRatingTarget != null) {
                val target = directoryUiState.activeRatingTarget!!
                SubmitRatingDialog(
                    target = target,
                    reviews = directoryUiState.activeTargetReviews,
                    deviceId = directoryUiState.deviceId,
                    defaultRaterName = directoryUiState.savedRaterName,
                    session = session,
                    isLoadingReviews = directoryUiState.isLoadingReviews,
                    isSubmitting = directoryUiState.isSubmittingRating,
                    errorMessage = directoryUiState.errorMessage,
                    onDismiss = directoryViewModel::closeRatingDialog,
                    onSubmit = { name, stars, comment ->
                        directoryViewModel.submitRating(session, name, stars, comment)
                    }
                )
            }
        }
    }
}
