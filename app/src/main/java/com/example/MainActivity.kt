package com.example

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.midnightAppBackground
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Account
import com.example.data.model.Bill
import com.example.data.model.Debt
import com.example.data.model.Goal
import com.example.data.model.HabitRoutine
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.repository.WalletRepository
import com.example.ui.accounts.AccountsScreen
import com.example.ui.ads.rememberAdMobBannerController
import com.example.ui.ads.rememberHomeNativeAd
import com.example.ui.auth.AuthScreen
import com.example.ui.bills.BillsScreen
import com.example.ui.chat.ChatBotScreen
import com.example.ui.debts.DebtsScreen
import com.example.ui.dialogs.AddAccountDialog
import com.example.ui.dialogs.AddBillDialog
import com.example.ui.dialogs.AddGoalDialog
import com.example.ui.dialogs.AddTransactionDialog
import com.example.ui.goals.GoalsScreen
import com.example.ui.habits.HabitsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.motion.bounceClick
import com.example.ui.motion.neonGlow
import com.example.ui.reports.ReportsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.statements.StatementsScreen
import com.example.ui.subscription.FreeLimitReachedDialog
import com.example.ui.subscription.PremiumMembershipScreen
import com.example.ui.subscription.SubscriptionStatusScreen
import com.example.ui.subscription.SubscriptionViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.AppTheme
import com.example.ui.theme.MyWalletTheme
import com.example.ui.theme.PremiumBlue
import com.example.ui.theme.PremiumPink
import com.example.ui.theme.PureWhite
import com.example.util.AppCurrency
import com.example.util.AppLanguage
import com.example.util.LimitedFeatureType
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLanguage
import com.example.util.StringKeys
import com.example.util.SubscriptionConfig
import com.example.util.appString
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class Screen {
    HOME,
    ACCOUNTS,
    REPORTS,
    PREMIUM_MEMBERSHIP,
    // Working Sub-screens
    SETTINGS,
    TRANSACTIONS,
    GOALS,
    BILLS,
    DEBTS,
    HABITS,
    CHATBOT,
    SUBSCRIPTION_STATUS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install logging for uncaught exceptions
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("MyWallet", "Uncaught exception on thread ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        // App Check intent wiring before setContent
        try {
            configureAppCheck(this, intent)
        } catch (e: Throwable) {
            Log.e("MainActivity", "Error during configureAppCheck", e)
        }

        // EdgeToEdge invocation
        try {
            enableEdgeToEdge()
        } catch (t: Throwable) {
            Log.w("MainActivity", "enableEdgeToEdge error", t)
        }

        // Initialize AdMob User Messaging Platform (UMP) consent only when ads are enabled
        if (com.example.ui.ads.AdMobConfig.ADS_ENABLED) {
            try {
                com.example.ui.ads.AdMobConsentManager.requestConsentIfRequired(this)
            } catch (t: Throwable) {
                Log.w("MainActivity", "AdMob consent request error", t)
            }
        }

        // Ensure Guest Mode never persists across app exits
        WalletRepository.resetGuestSession()

        setContent {
            val systemDark = isSystemInDarkTheme()
            val context = LocalContext.current
            val prefs = remember {
                context.getSharedPreferences("wallet_prefs", Context.MODE_PRIVATE).also {
                    it.edit().remove("guest_mode_enabled").apply()
                }
            }
            val savedThemeId = remember {
                val existing = prefs.getString("selected_theme", null)
                if (existing == null) {
                    prefs.edit().putString("selected_theme", AppTheme.CYBER_NEON.id).apply()
                    AppTheme.CYBER_NEON.id
                } else {
                    existing
                }
            }
            var currentTheme by remember { mutableStateOf(AppTheme.fromId(savedThemeId)) }
            var isDarkTheme by remember { mutableStateOf(currentTheme.isDark) }
            val savedLangCode = remember { prefs.getString("selected_language", AppLanguage.ENGLISH.code) ?: AppLanguage.ENGLISH.code }
            var appLanguage by remember { mutableStateOf(AppLanguage.fromCode(savedLangCode)) }
            val savedCurrencyCode = remember { prefs.getString("selected_currency", AppCurrency.BDT.code) ?: AppCurrency.BDT.code }
            var appCurrency by remember { mutableStateOf(AppCurrency.fromCode(savedCurrencyCode)) }

            var isGuestMode by remember { mutableStateOf(false) }

            MyWalletTheme(appTheme = currentTheme, darkTheme = isDarkTheme) {
                CompositionLocalProvider(
                    LocalAppLanguage provides appLanguage,
                    LocalAppCurrency provides appCurrency
                ) {
                    var showSplash by remember { mutableStateOf(true) }

                    val auth = remember {
                        try {
                            Firebase.auth
                        } catch (e: Throwable) {
                            Log.e("MainActivity", "Firebase Auth init error", e)
                            null
                        }
                    }

                    var currentUser by remember { mutableStateOf(auth?.currentUser) }

                    DisposableEffect(auth) {
                        if (auth != null) {
                            val authListener = FirebaseAuth.AuthStateListener { fbAuth ->
                                currentUser = fbAuth.currentUser
                            }
                            auth.addAuthStateListener(authListener)
                            onDispose {
                                auth.removeAuthStateListener(authListener)
                            }
                        } else {
                            onDispose { }
                        }
                    }

                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "splashCrossfade"
                    ) { isSplash ->
                        if (isSplash) {
                            SplashScreen(onSplashFinished = { showSplash = false })
                        } else if (currentUser == null && !isGuestMode) {
                            AuthScreen(
                                currentLanguage = appLanguage,
                                onAuthSuccess = {
                                    val user = Firebase.auth.currentUser ?: auth?.currentUser
                                    Log.d("MainActivity", "Google sign-in succeeded, entering Dashboard directly: ${user?.uid}")
                                    WalletRepository.resetGuestSession()
                                    isGuestMode = false
                                    prefs.edit()
                                        .remove("guest_mode_enabled")
                                        .putString("selected_theme", currentTheme.id)
                                        .apply()
                                    currentUser = user
                                },
                                onExploreAsGuest = {
                                    WalletRepository.resetGuestSession()
                                    isGuestMode = true
                                    prefs.edit()
                                        .remove("guest_mode_enabled")
                                        .putString("selected_theme", currentTheme.id)
                                        .apply()
                                },
                                onToggleDarkTheme = { dark ->
                                    isDarkTheme = dark
                                    currentTheme = if (dark) AppTheme.CYBER_NEON else AppTheme.FROSTED_PEARL
                                    prefs.edit().putString("selected_theme", currentTheme.id).apply()
                                },
                                onToggleLanguage = { newLang ->
                                    appLanguage = newLang
                                    prefs.edit().putString("selected_language", newLang.code).apply()
                                }
                            )
                        } else {
                            // Direct navigation into MainWalletApp with strictly NO PIN verification screen
                            MainWalletApp(
                                currentUserId = currentUser?.uid ?: "guest_local",
                                isDarkTheme = isDarkTheme,
                                currentTheme = currentTheme,
                                appLanguage = appLanguage,
                                currentCurrency = appCurrency,
                                onToggleDarkTheme = { dark ->
                                    isDarkTheme = dark
                                    currentTheme = if (dark) AppTheme.CYBER_NEON else AppTheme.FROSTED_PEARL
                                    prefs.edit().putString("selected_theme", currentTheme.id).apply()
                                },
                                onSelectTheme = { theme ->
                                    currentTheme = theme
                                    isDarkTheme = theme.isDark
                                    prefs.edit().putString("selected_theme", theme.id).apply()
                                },
                                onToggleLanguage = { newLang ->
                                    appLanguage = newLang
                                    prefs.edit().putString("selected_language", newLang.code).apply()
                                },
                                onSelectCurrency = { newCurr ->
                                    appCurrency = newCurr
                                    prefs.edit().putString("selected_currency", newCurr.code).apply()
                                },
                                onSignOut = {
                                    signOut(this@MainActivity) {
                                        WalletRepository.resetGuestSession()
                                        isGuestMode = false
                                        prefs.edit().remove("guest_mode_enabled").apply()
                                        currentUser = null
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            WalletRepository.resetGuestSession()
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainWalletApp(
    currentUserId: String,
    isDarkTheme: Boolean,
    currentTheme: AppTheme = AppTheme.CYBER_NEON,
    appLanguage: AppLanguage,
    currentCurrency: AppCurrency = LocalAppCurrency.current,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectTheme: (AppTheme) -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit,
    onSelectCurrency: (AppCurrency) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val repository = remember(currentUserId) { WalletRepository(context) }

    val userProfile by remember(repository) { repository.observeUserProfile() }.collectAsStateWithLifecycle(initialValue = null)
    val accounts by remember(repository) { repository.observeAccounts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val transactions by remember(repository) { repository.observeTransactions() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val goals by remember(repository) { repository.observeGoals() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val bills by remember(repository) { repository.observeBills() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val debts by remember(repository) { repository.observeDebts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val habits by remember(repository) { repository.observeHabits() }.collectAsStateWithLifecycle(initialValue = emptyList())

    val prefs = remember { context.getSharedPreferences("wallet_prefs", Context.MODE_PRIVATE) }

    // Robust theme persistence: prioritize active/saved preference and synchronize to Firestore
    LaunchedEffect(userProfile) {
        val remoteTheme = userProfile?.themeMode
        val localThemeId = prefs.getString("selected_theme", currentTheme.id) ?: currentTheme.id
        val localTheme = AppTheme.fromId(localThemeId)
        if (currentTheme != localTheme) {
            onSelectTheme(localTheme)
        }
        if (userProfile != null && remoteTheme != localTheme.id) {
            try {
                repository.saveUserProfile(userProfile!!.copy(themeMode = localTheme.id))
            } catch (_: Exception) {}
        }
    }

    val latestUserProfile by rememberUpdatedState(userProfile)
    val latestCurrentCurrency by rememberUpdatedState(currentCurrency)
    val latestAppLanguage by rememberUpdatedState(appLanguage)
    val latestCurrentTheme by rememberUpdatedState(currentTheme)
    val latestOnSelectTheme by rememberUpdatedState(onSelectTheme)

    val onSelectThemeAndPersist: (AppTheme) -> Unit = remember(prefs, coroutineScope, repository) {
        { theme ->
            latestOnSelectTheme(theme)
            prefs.edit().putString("selected_theme", theme.id).apply()
            coroutineScope.launch {
                try {
                    val current = latestUserProfile ?: UserProfile()
                    repository.saveUserProfile(current.copy(themeMode = theme.id))
                } catch (t: Throwable) {
                    android.util.Log.w("MainActivity", "Failed to sync theme to Firestore", t)
                }
            }
        }
    }

    val subscriptionViewModel: SubscriptionViewModel = viewModel(
        key = "sub_$currentUserId",
        factory = SubscriptionViewModel.Factory(context, currentUserId)
    )
    val subscriptionState by subscriptionViewModel.subscriptionState.collectAsStateWithLifecycle()
    val redemptionState by subscriptionViewModel.redemptionState.collectAsStateWithLifecycle()
    val isSubscriptionRefreshing by subscriptionViewModel.isRefreshing.collectAsStateWithLifecycle()
    val adminIssuedCodes by subscriptionViewModel.adminIssuedCodes.collectAsStateWithLifecycle()
    val adminActionMessage by subscriptionViewModel.adminActionMessage.collectAsStateWithLifecycle()

    val isGuestUser = currentUserId == "guest_local"
    val hasUnlimitedAccess = subscriptionState.hasUnlimitedAccess()
    val latestHasUnlimitedAccess by rememberUpdatedState(hasUnlimitedAccess)
    val latestAccountsSize by rememberUpdatedState(accounts.size)
    val latestTransactionsSize by rememberUpdatedState(transactions.size)
    val latestGoalsSize by rememberUpdatedState(goals.size)
    val latestBillsSize by rememberUpdatedState(bills.size)
    val latestDebtsSize by rememberUpdatedState(debts.size)
    val latestHabitsSize by rememberUpdatedState(habits.size)

    LaunchedEffect(isGuestUser) {
        if (isGuestUser) {
            val isBn = latestAppLanguage == AppLanguage.BANGLADESH
            snackbarHostState.showSnackbar(
                if (isBn) "গেস্ট মোড: কোনো হিসাব সেভ হবে না — অ্যাপ থেকে বের হলে সব মুছে যাবে।"
                else "Guest mode: Entries are not saved and will clear when you exit the app."
            )
        }
    }

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var subscriptionOriginScreen by remember { mutableStateOf(Screen.HOME) }
    var returnToMembershipFromStatus by remember { mutableStateOf(false) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val homeNativeAd = if (com.example.ui.ads.AdMobConfig.ADS_ENABLED) rememberHomeNativeAd() else null
    val bannerController = if (com.example.ui.ads.AdMobConfig.ADS_ENABLED) rememberAdMobBannerController() else null

    val onNavigateHome = remember { { currentScreen = Screen.HOME } }
    val onNavigateAccounts = remember { { currentScreen = Screen.ACCOUNTS } }
    val onNavigateReports = remember { { currentScreen = Screen.REPORTS } }
    val onNavigateSettings: () -> Unit = remember {
        {
            if (currentScreen != Screen.SETTINGS) {
                subscriptionOriginScreen = currentScreen
            }
            currentScreen = Screen.SETTINGS
        }
    }
    val onNavigateTransactions = remember { { currentScreen = Screen.TRANSACTIONS } }
    val onNavigateGoals = remember { { currentScreen = Screen.GOALS } }
    val onNavigateBills = remember { { currentScreen = Screen.BILLS } }
    val onNavigateDebts = remember { { currentScreen = Screen.DEBTS } }
    val onNavigateHabits = remember { { currentScreen = Screen.HABITS } }
    val onNavigateChatbot = remember { { currentScreen = Screen.CHATBOT } }
    val onNavigatePremiumMembership: () -> Unit = remember {
        {
            if (currentScreen != Screen.SUBSCRIPTION_STATUS && currentScreen != Screen.PREMIUM_MEMBERSHIP) {
                subscriptionOriginScreen = currentScreen
            }
            returnToMembershipFromStatus = false
            currentScreen = Screen.PREMIUM_MEMBERSHIP
        }
    }
    val onNavigateSubscriptionStatus: () -> Unit = remember {
        {
            returnToMembershipFromStatus = currentScreen == Screen.PREMIUM_MEMBERSHIP
            if (currentScreen != Screen.PREMIUM_MEMBERSHIP && currentScreen != Screen.SUBSCRIPTION_STATUS) {
                subscriptionOriginScreen = currentScreen
            }
            currentScreen = Screen.SUBSCRIPTION_STATUS
        }
    }
    val onNavigateBackFromSubScreen: () -> Unit = remember {
        {
            when (currentScreen) {
                Screen.SUBSCRIPTION_STATUS -> {
                    currentScreen = if (returnToMembershipFromStatus) {
                        returnToMembershipFromStatus = false
                        Screen.PREMIUM_MEMBERSHIP
                    } else {
                        subscriptionOriginScreen
                    }
                }
                Screen.SETTINGS -> currentScreen = subscriptionOriginScreen
                else -> currentScreen = Screen.HOME
            }
        }
    }

    // Dialog states
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    var transactionDialogType by remember { mutableStateOf(TransactionType.SPENT) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var limitReachedFeature by remember { mutableStateOf<LimitedFeatureType?>(null) }

    val onOpenAddAccountDialog = remember {
        {
            if (!latestHasUnlimitedAccess && latestAccountsSize >= SubscriptionConfig.MAX_FREE_ACCOUNTS) {
                limitReachedFeature = LimitedFeatureType.ACCOUNTS
            } else {
                showAddAccountDialog = true
            }
        }
    }
    val onOpenAddTransactionWithType: (TransactionType) -> Unit = remember {
        { type ->
            if (!latestHasUnlimitedAccess && latestTransactionsSize >= SubscriptionConfig.MAX_FREE_TRANSACTIONS) {
                limitReachedFeature = LimitedFeatureType.TRANSACTIONS
            } else {
                transactionDialogType = type
                showAddTransactionDialog = true
            }
        }
    }
    val onOpenAddSpentTransaction = remember {
        {
            if (!latestHasUnlimitedAccess && latestTransactionsSize >= SubscriptionConfig.MAX_FREE_TRANSACTIONS) {
                limitReachedFeature = LimitedFeatureType.TRANSACTIONS
            } else {
                transactionDialogType = TransactionType.SPENT
                showAddTransactionDialog = true
            }
        }
    }
    val onOpenAddGoalDialog = remember {
        {
            if (!latestHasUnlimitedAccess && latestGoalsSize >= SubscriptionConfig.MAX_FREE_GOALS) {
                limitReachedFeature = LimitedFeatureType.GOALS
            } else {
                showAddGoalDialog = true
            }
        }
    }
    val onOpenAddBillDialog = remember {
        {
            if (!latestHasUnlimitedAccess && latestBillsSize >= SubscriptionConfig.MAX_FREE_BILLS) {
                limitReachedFeature = LimitedFeatureType.BILLS
            } else {
                showAddBillDialog = true
            }
        }
    }

    val onUpdateAccountCallback: (Account) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { updated ->
            coroutineScope.launch {
                try {
                    repository.updateAccount(updated)
                    snackbarHostState.showSnackbar("Account \"${updated.name}\" updated")
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error updating account", e)
                    snackbarHostState.showSnackbar("Failed to update account: ${e.message}")
                }
            }
        }
    }

    val onDeleteAccountCallback: (Account) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { acc ->
            coroutineScope.launch {
                try {
                    repository.deleteAccount(acc.id)
                    snackbarHostState.showSnackbar("Account \"${acc.name}\" deleted")
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error deleting account", e)
                    snackbarHostState.showSnackbar("Failed to delete account: ${e.message}")
                }
            }
        }
    }

    val onSaveProfileCallback: (String, String) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { name, avatar ->
            coroutineScope.launch {
                repository.saveUserProfile(
                    UserProfile(
                        displayName = name,
                        photoUrl = avatar,
                        currency = latestCurrentCurrency.code,
                        language = latestAppLanguage.code,
                        themeMode = latestCurrentTheme.id
                    )
                )
                snackbarHostState.showSnackbar("Profile & theme saved")
            }
        }
    }

    val onLinkPhoneCallback: (String) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { phone ->
            coroutineScope.launch {
                try {
                    repository.linkPhoneNumberToCurrentUser(phone)
                    snackbarHostState.showSnackbar("Mobile number $phone verified & linked successfully!")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Failed to link phone: ${e.message}")
                }
            }
        }
    }

    val onDeleteTransactionCallback: (Transaction) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { txn ->
            coroutineScope.launch {
                try {
                    repository.deleteTransaction(txn)
                    snackbarHostState.showSnackbar("Transaction deleted")
                } catch (t: Throwable) {
                    Log.e("MainActivity", "Error deleting transaction", t)
                    snackbarHostState.showSnackbar("Could not delete: ${t.localizedMessage ?: "Unknown error"}")
                }
            }
        }
    }

    val onAdjustGoalSavingsCallback: (Goal, Double, String?) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { goal, delta, accId ->
            coroutineScope.launch {
                repository.adjustGoalSavings(goal, delta, accId)
                snackbarHostState.showSnackbar("Goal updated")
            }
        }
    }

    val onDeleteGoalCallback: (Goal) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { goal ->
            coroutineScope.launch {
                repository.deleteGoal(goal.id)
                snackbarHostState.showSnackbar("Goal removed")
            }
        }
    }

    val onToggleBillPaidCallback: (Bill, String?) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { bill, accId ->
            coroutineScope.launch {
                repository.toggleBillPaid(bill, accId)
                snackbarHostState.showSnackbar(if (!bill.isPaid) "Bill marked as paid" else "Bill reopened")
            }
        }
    }

    val onDeleteBillCallback: (Bill) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { bill ->
            coroutineScope.launch {
                repository.deleteBill(bill.id)
                snackbarHostState.showSnackbar("Bill removed")
            }
        }
    }

    val onAddDebtCallback: (Debt, String?) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { newDebt, accId ->
            if (!latestHasUnlimitedAccess && latestDebtsSize >= SubscriptionConfig.MAX_FREE_DEBTS) {
                limitReachedFeature = LimitedFeatureType.DEBTS
            } else {
                coroutineScope.launch {
                    val isBn = latestAppLanguage == AppLanguage.BANGLA
                    try {
                        repository.addDebt(newDebt, accId)
                        snackbarHostState.showSnackbar(if (isBn) "হিসাব সফলভাবে সংরক্ষিত হয়েছে" else "Debt record saved")
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                    }
                }
            }
        }
    }

    val onRecordRepaymentCallback: (Debt, Double, String?) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { debt, repayAmt, accId ->
            coroutineScope.launch {
                val isBn = latestAppLanguage == AppLanguage.BANGLA
                try {
                    repository.recordDebtRepayment(debt, repayAmt, accId)
                    snackbarHostState.showSnackbar(if (isBn) "পরিশোধ রেকর্ড সফল হয়েছে" else "Payment recorded")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                }
            }
        }
    }

    val onDeleteDebtCallback: (Debt) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { debt ->
            coroutineScope.launch {
                val isBn = latestAppLanguage == AppLanguage.BANGLA
                try {
                    repository.deleteDebt(debt.id)
                    snackbarHostState.showSnackbar(if (isBn) "হিসাব মুছে ফেলা হয়েছে" else "Debt record deleted")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                }
            }
        }
    }

    val onAddHabitCallback: (HabitRoutine) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { newHabit ->
            if (!latestHasUnlimitedAccess && latestHabitsSize >= SubscriptionConfig.MAX_FREE_HABITS) {
                limitReachedFeature = LimitedFeatureType.HABITS
            } else {
                coroutineScope.launch {
                    val isBn = latestAppLanguage == AppLanguage.BANGLA
                    try {
                        repository.addHabit(newHabit)
                        snackbarHostState.showSnackbar(if (isBn) "নতুন রুটিন সংরক্ষিত হয়েছে" else "Routine saved")
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                    }
                }
            }
        }
    }

    val onMarkHabitCompletedCallback: (HabitRoutine, String?, String?) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { habit, compDate, costAccId ->
            coroutineScope.launch {
                val isBn = latestAppLanguage == AppLanguage.BANGLA
                try {
                    repository.markHabitCompleted(habit, compDate, costAccId)
                    snackbarHostState.showSnackbar(
                        if (isBn) "রুটিন সম্পন্ন হয়েছে এবং পরবর্তী তারিখ সেট করা হয়েছে!"
                        else "Routine completed and next due date scheduled"
                    )
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                }
            }
        }
    }

    val onDeleteHabitCallback: (HabitRoutine) -> Unit = remember(coroutineScope, repository, snackbarHostState) {
        { habit ->
            coroutineScope.launch {
                val isBn = latestAppLanguage == AppLanguage.BANGLA
                try {
                    repository.deleteHabit(habit.id)
                    snackbarHostState.showSnackbar(if (isBn) "রুটিন মুছে ফেলা হয়েছে" else "Routine deleted")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(if (isBn) "ব্যর্থ হয়েছে: ${e.message}" else "Failed: ${e.message}")
                }
            }
        }
    }

    // System BackHandler returns to origin screen or Home from any tab or sub-screen
    BackHandler(enabled = currentScreen != Screen.HOME) {
        onNavigateBackFromSubScreen()
    }

    val isSubScreen = currentScreen == Screen.SETTINGS ||
            currentScreen == Screen.TRANSACTIONS ||
            currentScreen == Screen.GOALS ||
            currentScreen == Screen.BILLS ||
            currentScreen == Screen.DEBTS ||
            currentScreen == Screen.HABITS ||
            currentScreen == Screen.CHATBOT ||
            currentScreen == Screen.SUBSCRIPTION_STATUS

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (currentScreen != Screen.HOME) {
                TopAppBar(
                    title = {
                        Text(
                            text = when (currentScreen) {
                                Screen.HOME -> appString(StringKeys.APP_NAME)
                                Screen.ACCOUNTS -> appString(StringKeys.ACCOUNTS)
                                Screen.REPORTS -> appString(StringKeys.REPORTS)
                                Screen.SETTINGS -> appString(StringKeys.SETTINGS)
                                Screen.TRANSACTIONS -> appString(StringKeys.STATEMENTS)
                                Screen.GOALS -> appString(StringKeys.GOALS)
                                Screen.BILLS -> appString(StringKeys.BILLS)
                                Screen.DEBTS -> appString(StringKeys.DEBTS)
                                Screen.HABITS -> appString(StringKeys.HABITS)
                                Screen.CHATBOT -> appString(StringKeys.CHATBOT)
                                Screen.PREMIUM_MEMBERSHIP -> appString(StringKeys.PREMIUM_MEMBERSHIP)
                                Screen.SUBSCRIPTION_STATUS -> appString(StringKeys.SUBSCRIPTION_STATUS)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    navigationIcon = {
                        if (isSubScreen) {
                            IconButton(onClick = onNavigateBackFromSubScreen) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        if (!isSubScreen) {
                            IconButton(
                                onClick = onNavigateSettings,
                                modifier = Modifier.bounceClick(scaleDown = 0.9f)
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        bottomBar = {
            if (!isSubScreen) {
                val navBorderBrush = remember(isDarkTheme) {
                    Brush.linearGradient(
                        if (isDarkTheme) listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.5f),
                            Color(0xFF1E293B).copy(alpha = 0.3f),
                            Color(0xFF0052FE).copy(alpha = 0.5f)
                        ) else listOf(
                            Color.White,
                            Color(0xFFBFDBFE),
                            Color(0xFF93C5FD)
                        )
                    )
                }
                // Ultra-Premium Floating Glassmorphic Pill Island Navigation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.2.dp,
                                brush = navBorderBrush,
                                shape = RoundedCornerShape(28.dp)
                            )
                            .testTag("bottom_navigation_bar"),
                        shape = RoundedCornerShape(28.dp),
                        color = if (isDarkTheme) Color(0xFF09142E) else Color.White,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Home
                            PremiumBottomNavItem(
                                selected = currentScreen == Screen.HOME,
                                onClick = onNavigateHome,
                                icon = Icons.Default.AccountBalanceWallet,
                                label = appString(StringKeys.HOME)
                            )

                            // 2. Accounts
                            PremiumBottomNavItem(
                                selected = currentScreen == Screen.ACCOUNTS,
                                onClick = onNavigateAccounts,
                                icon = Icons.Default.CreditCard,
                                label = appString(StringKeys.ACCOUNTS)
                            )

                            // 3. Reports
                            PremiumBottomNavItem(
                                selected = currentScreen == Screen.REPORTS,
                                onClick = onNavigateReports,
                                icon = Icons.Default.BarChart,
                                label = appString(StringKeys.REPORTS)
                            )

                            // 4. Premium Membership
                            PremiumBottomNavItem(
                                selected = currentScreen == Screen.PREMIUM_MEMBERSHIP,
                                onClick = onNavigatePremiumMembership,
                                icon = Icons.Default.WorkspacePremium,
                                label = appString(StringKeys.PREMIUM)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .midnightAppBackground(isDark = isDarkTheme)
                .padding(innerPadding)
        ) {
            AnimatedContent(
                modifier = Modifier.clipToBounds(),
                targetState = currentScreen,
                transitionSpec = {
                    val isForward = targetState.ordinal >= initialState.ordinal
                    val enterOffset: (Int) -> Int = { fullWidth ->
                        if (isForward) (fullWidth * 0.06f).toInt() else -(fullWidth * 0.06f).toInt()
                    }
                    val exitOffset: (Int) -> Int = { fullWidth ->
                        if (isForward) -(fullWidth * 0.04f).toInt() else (fullWidth * 0.04f).toInt()
                    }
                    (slideInHorizontally(
                        animationSpec = tween(160, easing = FastOutSlowInEasing),
                        initialOffsetX = enterOffset
                    ) + fadeIn(animationSpec = tween(150, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(115, easing = FastOutSlowInEasing),
                                targetOffsetX = exitOffset
                            ) + fadeOut(animationSpec = tween(105, easing = FastOutSlowInEasing))
                        )
                        .using(SizeTransform(clip = false))
                },
                label = "screenTransition"
            ) { screen ->
                saveableStateHolder.SaveableStateProvider(screen.name) {
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        userProfile = userProfile,
                        accounts = accounts,
                        transactions = transactions,
                        bills = bills,
                        debts = debts,
                        habits = habits,
                        preloadedNativeAd = homeNativeAd,
                        bannerController = bannerController,
                        onAddAccountClicked = onOpenAddAccountDialog,
                        onUpdateAccount = onUpdateAccountCallback,
                        onDeleteAccount = onDeleteAccountCallback,
                        onAddTransactionClicked = onOpenAddTransactionWithType,
                        onViewAllStatementsClicked = onNavigateTransactions,
                        onViewBillsClicked = onNavigateBills,
                        onViewGoalsClicked = onNavigateGoals,
                        onViewDebtsClicked = onNavigateDebts,
                        onViewHabitsClicked = onNavigateHabits,
                        onOpenAiAdvisor = onNavigateChatbot,
                        onOpenSettings = onNavigateSettings,
                        onToggleLanguage = onToggleLanguage,
                        currentCurrency = currentCurrency,
                        onSelectCurrency = onSelectCurrency
                    )
                    Screen.ACCOUNTS -> AccountsScreen(
                        accounts = accounts,
                        onAddAccountClicked = onOpenAddAccountDialog,
                        onUpdateAccount = onUpdateAccountCallback,
                        onDeleteAccount = onDeleteAccountCallback
                    )
                    Screen.REPORTS -> ReportsScreen(
                        transactions = transactions,
                        onOpenAiAdvisor = onNavigateChatbot
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        userProfile = userProfile,
                        currentDarkTheme = isDarkTheme,
                        currentTheme = currentTheme,
                        currentLanguage = appLanguage,
                        currentCurrency = currentCurrency,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onSelectTheme = onSelectThemeAndPersist,
                        onToggleLanguage = onToggleLanguage,
                        onSelectCurrency = onSelectCurrency,
                        onSaveProfile = onSaveProfileCallback,
                        onSignOut = onSignOut,
                        onOpenGoals = onNavigateGoals,
                        onOpenBills = onNavigateBills,
                        onOpenDebts = onNavigateDebts,
                        onOpenHabits = onNavigateHabits,
                        onLinkPhoneNumber = onLinkPhoneCallback,
                        subscriptionState = subscriptionState,
                        onOpenPremiumMembership = onNavigatePremiumMembership,
                        onOpenSubscriptionStatus = onNavigateSubscriptionStatus
                    )
                    Screen.TRANSACTIONS -> StatementsScreen(
                        transactions = transactions,
                        onAddTransactionClicked = onOpenAddSpentTransaction,
                        onDeleteTransactionClicked = onDeleteTransactionCallback
                    )
                    Screen.GOALS -> GoalsScreen(
                        goals = goals,
                        accounts = accounts,
                        onAddGoalClicked = onOpenAddGoalDialog,
                        onAdjustSavings = onAdjustGoalSavingsCallback,
                        onDeleteGoal = onDeleteGoalCallback
                    )
                    Screen.BILLS -> BillsScreen(
                        bills = bills,
                        accounts = accounts,
                        onAddBillClicked = onOpenAddBillDialog,
                        onToggleBillPaid = onToggleBillPaidCallback,
                        onDeleteBill = onDeleteBillCallback
                    )
                    Screen.DEBTS -> DebtsScreen(
                        debts = debts,
                        accounts = accounts,
                        canAddMore = hasUnlimitedAccess || debts.size < SubscriptionConfig.MAX_FREE_DEBTS,
                        onLimitReached = { limitReachedFeature = LimitedFeatureType.DEBTS },
                        onAddDebt = onAddDebtCallback,
                        onRecordRepayment = onRecordRepaymentCallback,
                        onDeleteDebt = onDeleteDebtCallback
                    )
                    Screen.HABITS -> HabitsScreen(
                        habits = habits,
                        accounts = accounts,
                        canAddMore = hasUnlimitedAccess || habits.size < SubscriptionConfig.MAX_FREE_HABITS,
                        onLimitReached = { limitReachedFeature = LimitedFeatureType.HABITS },
                        onAddHabit = onAddHabitCallback,
                        onMarkCompleted = onMarkHabitCompletedCallback,
                        onDeleteHabit = onDeleteHabitCallback
                    )
                    Screen.CHATBOT -> ChatBotScreen(
                        accounts = accounts,
                        transactions = transactions,
                        goals = goals,
                        bills = bills
                    )
                    Screen.PREMIUM_MEMBERSHIP -> PremiumMembershipScreen(
                        subscriptionState = subscriptionState,
                        redemptionState = redemptionState,
                        verifiedEmail = subscriptionViewModel.verifiedEmail,
                        userId = currentUserId,
                        isAdmin = subscriptionViewModel.isAdmin,
                        adminIssuedCodes = adminIssuedCodes,
                        adminActionMessage = adminActionMessage,
                        onRedeemCode = subscriptionViewModel::redeemActivationCode,
                        onResetRedemptionFeedback = subscriptionViewModel::resetRedemptionFeedback,
                        onIssueAdminCode = subscriptionViewModel::issueCodeForGmail,
                        onOpenSubscriptionStatus = onNavigateSubscriptionStatus,
                        onRequireGoogleSignIn = onSignOut
                    )
                    Screen.SUBSCRIPTION_STATUS -> SubscriptionStatusScreen(
                        subscriptionState = subscriptionState,
                        verifiedEmail = subscriptionViewModel.verifiedEmail,
                        userId = currentUserId,
                        isRefreshing = isSubscriptionRefreshing,
                        onRefreshFromServer = subscriptionViewModel::refreshFromServer,
                        onOpenPremiumMembership = onNavigatePremiumMembership,
                        onRequireGoogleSignIn = onSignOut
                    )
                }
                }
            }
        }
    }

    // Modal Dialogs with clear feedback
    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onConfirm = { account ->
                showAddAccountDialog = false
                if (!latestHasUnlimitedAccess && latestAccountsSize >= SubscriptionConfig.MAX_FREE_ACCOUNTS) {
                    limitReachedFeature = LimitedFeatureType.ACCOUNTS
                } else {
                    coroutineScope.launch {
                        try {
                            repository.addAccount(account)
                            snackbarHostState.showSnackbar("Account \"${account.name}\" created")
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Failed to add account", e)
                            snackbarHostState.showSnackbar("Could not add account: ${e.message}")
                        }
                    }
                }
            }
        )
    }

    if (showAddTransactionDialog) {
        AddTransactionDialog(
            accounts = accounts,
            initialType = transactionDialogType,
            onDismiss = { showAddTransactionDialog = false },
            onConfirm = { txn ->
                showAddTransactionDialog = false
                if (!latestHasUnlimitedAccess && latestTransactionsSize >= SubscriptionConfig.MAX_FREE_TRANSACTIONS) {
                    limitReachedFeature = LimitedFeatureType.TRANSACTIONS
                } else {
                    coroutineScope.launch {
                        repository.addTransaction(txn)
                        snackbarHostState.showSnackbar("Transaction \"${txn.title}\" recorded")
                    }
                }
            },
            onNeedAddAccount = {
                showAddTransactionDialog = false
                onOpenAddAccountDialog()
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { goal ->
                showAddGoalDialog = false
                if (!latestHasUnlimitedAccess && latestGoalsSize >= SubscriptionConfig.MAX_FREE_GOALS) {
                    limitReachedFeature = LimitedFeatureType.GOALS
                } else {
                    coroutineScope.launch {
                        repository.addGoal(goal)
                        snackbarHostState.showSnackbar("Goal \"${goal.title}\" created")
                    }
                }
            }
        )
    }

    if (showAddBillDialog) {
        AddBillDialog(
            onDismiss = { showAddBillDialog = false },
            onConfirm = { bill ->
                showAddBillDialog = false
                if (!latestHasUnlimitedAccess && latestBillsSize >= SubscriptionConfig.MAX_FREE_BILLS) {
                    limitReachedFeature = LimitedFeatureType.BILLS
                } else {
                    coroutineScope.launch {
                        repository.addBill(bill)
                        snackbarHostState.showSnackbar("Bill \"${bill.title}\" added")
                    }
                }
            }
        )
    }

    if (limitReachedFeature != null) {
        val activeLimitFeature = limitReachedFeature!!
        FreeLimitReachedDialog(
            feature = activeLimitFeature,
            isGuest = isGuestUser,
            onDismiss = { limitReachedFeature = null },
            onPrimaryAction = {
                limitReachedFeature = null
                if (isGuestUser) {
                    onSignOut()
                } else {
                    onNavigatePremiumMembership()
                }
            }
        )
    }
}

/**
 * Ultra-Premium Bottom Navigation Item with animated glowing capsule,
 * spring bounce interaction, and neon micro-dot indicator.
 */
@Composable
private fun androidx.compose.foundation.layout.RowScope.PremiumBottomNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String
) {
    val isDark = LocalAppTheme.current.isDark
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1.0f,
        animationSpec = tween(150, easing = FastOutSlowInEasing),
        label = "navScale"
    )

    val activeGradient = remember(isDark) {
        if (isDark) {
            Brush.horizontalGradient(listOf(Color(0xFF0052FE), Color(0xFF0284C7), Color(0xFF00E5FF)))
        } else {
            Brush.horizontalGradient(listOf(Color(0xFF0052FE), Color(0xFF0284C7)))
        }
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .bounceClick(scaleDown = 0.94f) { onClick() }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (selected) {
                // Active Glowing Capsule Pill
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(58.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(activeGradient, shape = RoundedCornerShape(17.dp))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                // Inactive Muted Icon
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(58.dp)
                        .height(34.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Text Label
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    if (isDark) Color(0xFF38BDF8) else Color(0xFF0052FE)
                } else {
                    if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                },
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            // Active Glowing Micro-dot indicator
            if (selected) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF38BDF8) else Color(0xFF0052FE))
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

private fun signOut(context: Context, onComplete: () -> Unit) {
    val credentialManager = try {
        CredentialManager.create(context)
    } catch (t: Throwable) {
        Log.e("Auth", "Failed to get CredentialManager for sign out", t)
        null
    }
    try {
        Firebase.auth.signOut()
    } catch (t: Throwable) {
        Log.e("Auth", "Failed to sign out from Firebase", t)
    }
    CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
        try {
            credentialManager?.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.e("Auth", "Failed to clear credential state", e)
        } finally {
            onComplete()
        }
    }
}
