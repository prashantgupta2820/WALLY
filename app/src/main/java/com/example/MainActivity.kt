package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.WallyAiService
import com.example.data.firebase.WallyRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.model.UiState
import com.example.data.model.WallyTransaction
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.data.model.currentMonthKey
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.NotificationPrefsDataStore
import kotlinx.coroutines.launch
import com.example.notifications.WallyNotificationHelper
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.CurrencyPickerDialog
import com.example.ui.components.MonthlyBudgetDialog
import com.example.ui.components.QuickEntryBottomSheet
import com.example.ui.components.QuickPreset
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WallyTheme
import com.example.ui.viewmodel.WallyDashboardData
import com.example.ui.viewmodel.WallyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private object WallyRoutes {
    const val HOME = "wally_home"
    const val INSIGHTS = "wally_insights"
    const val ASSISTANT = "wally_assistant"
    const val SETTINGS = "wally_settings"
}

private data class WallyNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val wallyNavItems = listOf(
    WallyNavItem(
        route = WallyRoutes.HOME,
        label = "Wallet",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    WallyNavItem(
        route = WallyRoutes.INSIGHTS,
        label = "Summary",
        selectedIcon = Icons.Rounded.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTag = "nav_insights"
    ),
    WallyNavItem(
        route = WallyRoutes.ASSISTANT,
        label = "Advisor",
        selectedIcon = Icons.Rounded.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_assistant"
    ),
    WallyNavItem(
        route = WallyRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {

    private var launchNavTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        WallyNotificationHelper.createChannels(this)
        launchNavTarget = intent?.getStringExtra(WallyNotificationHelper.EXTRA_NAV_TARGET)

        enableEdgeToEdge()
        setContent {
            val appPrefsStore = remember { NotificationPrefsDataStore(applicationContext) }
            val themeMode by appPrefsStore.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.SYSTEM
            )
            val themeScope = rememberCoroutineScope()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            WallyTheme(darkTheme = darkTheme) {
                WallyAppRoot(
                    launchNavTarget = launchNavTarget,
                    onConsumeNavTarget = { launchNavTarget = null },
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        themeScope.launch { appPrefsStore.setThemeMode(mode) }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            configureAppCheck(this, intent)
        }
        launchNavTarget = intent.getStringExtra(WallyNotificationHelper.EXTRA_NAV_TARGET)
    }
}

@Composable
private fun WallyAppRoot(
    launchNavTarget: String?,
    onConsumeNavTarget: () -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* authStateFlow updates automatically */ })
    } else {
        key(user.uid) {
            WallyAuthenticatedApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Friend",
                userEmail = user.email,
                launchNavTarget = launchNavTarget,
                onConsumeNavTarget = onConsumeNavTarget,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange
            )
        }
    }
}

@Composable
private fun WallyAuthenticatedApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    launchNavTarget: String?,
    onConsumeNavTarget: () -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WallyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WallyViewModel(
                    repository = WallyRepository(db),
                    aiService = WallyAiService(),
                    prefsStore = NotificationPrefsDataStore(app),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val savingsTipsState by viewModel.savingsTipsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    // Request notification permission nicely once onboarding is complete on Android 13+
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    when (val state = dashboardState) {
        UiState.Loading -> {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Opening your Wally wallet...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        is UiState.Error -> {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Unable to load Wally",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = {
                                signOut(credentialManager, scope)
                            }
                        ) {
                            Text("Switch Account")
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data
            if (data.profile == null || !data.profile.onboardingDone) {
                OnboardingScreen(
                    initialName = viewModel.initialDisplayName,
                    isSaving = isSaving,
                    onComplete = { name, currency, income, goal, hours ->
                        viewModel.completeOnboarding(
                            appContext = appContext,
                            displayName = name,
                            currency = currency,
                            monthlyIncome = income,
                            budgetGoal = goal,
                            reminderIntervalHours = hours
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !WallyNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            } else {
                WallyMainScaffold(
                    data = data,
                    userEmail = userEmail,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    isSaving = isSaving,
                    snackbarHostState = snackbarHostState,
                    chatMessages = chatMessages,
                    isChatSending = isChatSending,
                    chatError = chatError,
                    savingsTipsState = savingsTipsState,
                    launchNavTarget = launchNavTarget,
                    onConsumeNavTarget = onConsumeNavTarget,
                    viewModel = viewModel,
                    onSignOut = { signOut(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun WallyMainScaffold(
    data: WallyDashboardData,
    userEmail: String?,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    isSaving: Boolean,
    snackbarHostState: SnackbarHostState,
    chatMessages: List<com.example.ui.viewmodel.ChatMessage>,
    isChatSending: Boolean,
    chatError: String?,
    savingsTipsState: com.example.ui.viewmodel.AiStreamState,
    launchNavTarget: String?,
    onConsumeNavTarget: () -> Unit,
    viewModel: WallyViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: WallyRoutes.HOME

    var showEntrySheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<WallyTransaction?>(null) }
    var presetForEntry by remember { mutableStateOf<QuickPreset?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }

    // Ensure local notification schedule matches user profile on app launch
    val profile = data.profile
    DisposableEffect(
        profile?.reminderEnabled,
        profile?.reminderIntervalHours,
        profile?.weeklyStatementEnabled,
        profile?.monthlyPromptEnabled
    ) {
        if (profile != null) {
            WallyNotificationHelper.scheduleAll(
                context = appContext,
                reminderEnabled = profile.reminderEnabled,
                reminderIntervalHours = profile.reminderIntervalHours,
                weeklyStatementEnabled = profile.weeklyStatementEnabled,
                monthlyPromptEnabled = profile.monthlyPromptEnabled
            )
        }
        onDispose { }
    }

    // Deep-link handling from notifications
    LaunchedEffect(launchNavTarget) {
        when (launchNavTarget) {
            WallyNotificationHelper.TARGET_QUICK_ENTRY -> {
                editingTx = null
                presetForEntry = null
                showEntrySheet = true
                onConsumeNavTarget()
            }
            WallyNotificationHelper.TARGET_WEEKLY_INSIGHTS -> {
                navController.navigate(WallyRoutes.INSIGHTS) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                onConsumeNavTarget()
            }
            WallyNotificationHelper.TARGET_MONTHLY_BUDGET -> {
                viewModel.resetToCurrentMonth()
                showBudgetDialog = true
                onConsumeNavTarget()
            }
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currencyCode = profile?.currencyCode ?: "USD"
    val currencySymbol = profile?.currencySymbol ?: "$"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        wallyNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == WallyRoutes.HOME || currentRoute == WallyRoutes.INSIGHTS) {
                    FloatingActionButton(
                        onClick = {
                            editingTx = null
                            presetForEntry = null
                            showEntrySheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_quick_entry")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add entry")
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        wallyNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = WallyRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(WallyRoutes.HOME) {
                        HomeDashboardScreen(
                            data = data,
                            onPreviousMonth = { viewModel.selectPreviousMonth() },
                            onNextMonth = { viewModel.selectNextMonth() },
                            onOpenQuickEntry = { preset ->
                                editingTx = null
                                presetForEntry = preset
                                showEntrySheet = true
                            },
                            onEditTransaction = { tx ->
                                editingTx = tx
                                presetForEntry = null
                                showEntrySheet = true
                            },
                            onOpenMonthlyBudgetDialog = { showBudgetDialog = true },
                            onDismissMonthlyBanner = { viewModel.dismissMonthlyBannerForSession() },
                            onOpenWeeklyInsights = { navigateToRoute(WallyRoutes.INSIGHTS) },
                            onOpenAiAssistant = { navigateToRoute(WallyRoutes.ASSISTANT) }
                        )
                    }

                    composable(WallyRoutes.INSIGHTS) {
                        InsightsScreen(
                            data = data,
                            savingsTipsState = savingsTipsState,
                            onRequestAiSavingsTips = { viewModel.generateAiSavingsTips() }
                        )
                    }

                    composable(WallyRoutes.ASSISTANT) {
                        AiAssistantScreen(
                            selectedMonthKey = data.selectedMonthKey,
                            messages = chatMessages,
                            isSending = isChatSending,
                            errorMessage = chatError,
                            onSendMessage = { viewModel.sendChatMessage(it) }
                        )
                    }

                    composable(WallyRoutes.SETTINGS) {
                        SettingsScreen(
                            data = data,
                            userEmail = userEmail,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            onOpenCurrencyPicker = { showCurrencyDialog = true },
                            onOpenMonthlyBudgetDialog = { showBudgetDialog = true },
                            onUpdateNotificationSettings = { remEnabled, remHours, weekly, monthly ->
                                viewModel.updateNotificationSettings(
                                    appContext = appContext,
                                    reminderEnabled = remEnabled,
                                    reminderIntervalHours = remHours,
                                    weeklyStatementEnabled = weekly,
                                    monthlyPromptEnabled = monthly
                                )
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showEntrySheet) {
        QuickEntryBottomSheet(
            currencyCode = currencyCode,
            currencySymbol = currencySymbol,
            editingTransaction = editingTx,
            initialPreset = presetForEntry,
            isSaving = isSaving,
            onDismiss = {
                showEntrySheet = false
                editingTx = null
                presetForEntry = null
            },
            onSave = { existingId, title, amount, entryType, category, note, occurredAtMillis ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    title = title,
                    amount = amount,
                    entryType = entryType,
                    category = category,
                    note = note,
                    occurredAtMillis = occurredAtMillis
                )
            },
            onDelete = { txId ->
                viewModel.deleteTransaction(txId)
            }
        )
    }

    if (showBudgetDialog) {
        val targetMonth = if (launchNavTarget == WallyNotificationHelper.TARGET_MONTHLY_BUDGET) {
            currentMonthKey()
        } else {
            data.selectedMonthKey
        }
        MonthlyBudgetDialog(
            monthKey = targetMonth,
            currencyCode = currencyCode,
            currencySymbol = currencySymbol,
            initialIncome = data.baseMonthlyIncome,
            initialBudgetGoal = data.budgetGoal,
            onDismiss = { showBudgetDialog = false },
            onSave = { income, goal ->
                viewModel.saveMonthlyIncomeAndGoal(
                    monthKey = targetMonth,
                    monthlyIncome = income,
                    budgetGoal = goal
                )
            }
        )
    }

    if (showCurrencyDialog) {
        CurrencyPickerDialog(
            selectedCode = currencyCode,
            onDismiss = { showCurrencyDialog = false },
            onSelect = { option -> viewModel.updateCurrency(option) }
        )
    }
}
