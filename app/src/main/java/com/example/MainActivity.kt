package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdMobRewardedManager
import com.example.audio.BgmMode
import com.example.audio.SoundEngine
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.currency.CurrencyCatalog
import com.example.data.currency.CurrencyState
import com.example.data.currency.LocalCurrencySetter
import com.example.data.currency.LocalCurrencyState
import com.example.data.engine.HonestyEngine
import com.example.data.local.LocalAccountCrypto
import com.example.data.local.LocalPrefsStore
import com.example.data.local.LocalSecurityPrefs
import com.example.data.model.AppLogoStyle
import com.example.data.model.AppThemeStyle
import com.example.data.model.CustomLogoSpec
import com.example.data.model.CustomMascotSpec
import com.example.data.model.CustomThemeSpec
import com.example.data.model.MascotStyle
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repo.EmberRepository
import com.example.protection.EmberBlockerAccessibilityService
import com.example.protection.ProtectionMonitor
import com.example.ui.components.AdMobBannerBar
import com.example.ui.components.ClickVfxHost
import com.example.ui.components.EmberBottomNavBar
import com.example.ui.components.StickerButton
import com.example.ui.components.StickerButtonStyle
import com.example.ui.screens.ArcadeGamesScreen
import com.example.ui.screens.BadgesScreen
import com.example.ui.screens.BuddyScreen
import com.example.ui.screens.CaloriesScreen
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.CustomizeShopScreen
import com.example.ui.screens.DelayGateScreen
import com.example.ui.screens.FreeVsProScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LagModeScreen
import com.example.ui.screens.PinLockGateScreen
import com.example.ui.screens.PreAuthOnboardingFlow
import com.example.ui.screens.ProtectionPermissionsDialog
import com.example.ui.screens.QuestsScreen
import com.example.ui.screens.RanksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.StillWatchingScreen
import com.example.ui.screens.UrgeModeScreen
import com.example.ui.screens.VerdictOutcomeScreen
import com.example.ui.screens.VideoWarningScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.state.EmberViewModel
import com.example.ui.state.OnboardingDraft
import com.example.ui.theme.EmberProtocolTheme
import com.example.ui.theme.LocalLasticPalette
import com.example.util.AppIconManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val externalGateRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobRewardedManager.initialize(this)
        externalGateRoute.value = intent?.getStringExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE)
        setContent {
            val pendingRoute by externalGateRoute.collectAsStateWithLifecycle()
            EmberRoot(
                pendingExternalRoute = pendingRoute,
                onExternalRouteConsumed = { externalGateRoute.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val route = intent.getStringExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE)
        if (!route.isNullOrBlank()) {
            externalGateRoute.value = route
        }
    }
}

@Composable
fun EmberRoot(
    pendingExternalRoute: String?,
    onExternalRouteConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefsStore = remember { LocalPrefsStore(context.applicationContext) }
    val localPrefs by localPrefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalSecurityPrefs())

    val auth = Firebase.auth
    val currentFirebaseUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var onboardingDraft by remember { mutableStateOf(OnboardingDraft()) }

    val resolvedUid = currentFirebaseUser?.uid
        ?: localPrefs.activeLocalUsername.takeIf { it.isNotBlank() }?.let { "local_$it" }
    val isGoogleLinked = currentFirebaseUser != null
    val isGuestAccount = !isGoogleLinked && localPrefs.activeLocalUsername == LocalAccountCrypto.GUEST_USERNAME
    val displayIdentifier = currentFirebaseUser?.email?.takeIf { it.isNotBlank() }
        ?: when {
            isGuestAccount -> "Guest (device only)"
            localPrefs.activeLocalUsername.isNotBlank() -> "@${localPrefs.activeLocalUsername}"
            else -> "Lastic account"
        }

    val preAuthSound = remember { SoundEngine(context.applicationContext) }
    DisposableEffect(preAuthSound) {
        onDispose { preAuthSound.release() }
    }

    if (resolvedUid == null) {
        EmberProtocolTheme(
            themeStyle = AppThemeStyle.fromKey(localPrefs.activeThemeKey),
            customThemeSpec = CustomThemeSpec.decode(localPrefs.customThemeEncoded),
            mascotStyle = MascotStyle.fromKey(localPrefs.activeMascotKey),
            customMascotSpec = CustomMascotSpec.decode(localPrefs.customMascotEncoded),
            logoStyle = AppLogoStyle.fromKey(localPrefs.activeLogoKey),
            customLogoSpec = CustomLogoSpec.decode(localPrefs.customLogoEncoded),
            galleryMascotPath = localPrefs.galleryMascotPath,
            galleryMascotRevision = localPrefs.galleryMascotRevision,
            galleryLogoPath = localPrefs.galleryLogoPath,
            galleryLogoRevision = localPrefs.galleryLogoRevision,
            soundEngine = preAuthSound
        ) {
            ClickVfxHost {
                PreAuthOnboardingFlow(
                    draft = onboardingDraft,
                    onDraftChange = { onboardingDraft = it },
                    onCreateLocalAccount = { username, password, draft ->
                        val today = LocalDate.now().toString()
                        val weekId = HonestyEngine.currentIsoWeekId()
                        if (draft.pinEnabled && draft.pinCode.length == 4) {
                            localPrefsStore.setPin(draft.pinCode)
                        }
                        val initialProfile = UserProfile(
                            nickname = draft.nickname.trim().take(24).ifBlank { username.trim().take(24) },
                            adultConfirmed = true,
                            problemDuration = draft.problemDuration,
                            urgeTriggers = draft.urgeTriggers.toList(),
                            goalsWanted = draft.goalsWanted.toList(),
                            goalDays = draft.goalDays,
                            lastCleanDate = today,
                            dailyXpDate = today,
                            dailyQuestDate = today,
                            caloriesDate = today,
                            weeklyCleanWeekId = weekId,
                            pinEnabled = draft.pinEnabled,
                            onboardingCompleted = false
                        )
                        localPrefsStore.createLocalAccount(username, password, initialProfile)
                    },
                    onSignInLocalAccount = { username, password ->
                        localPrefsStore.signInLocalAccount(username, password)
                    },
                    onContinueAsGuest = { draft ->
                        val today = LocalDate.now().toString()
                        val weekId = HonestyEngine.currentIsoWeekId()
                        if (draft.pinEnabled && draft.pinCode.length == 4) {
                            localPrefsStore.setPin(draft.pinCode)
                        }
                        val initialProfile = UserProfile(
                            nickname = draft.nickname.trim().take(24).ifBlank { "Guest" },
                            adultConfirmed = true,
                            problemDuration = draft.problemDuration,
                            urgeTriggers = draft.urgeTriggers.toList(),
                            goalsWanted = draft.goalsWanted.toList(),
                            goalDays = draft.goalDays,
                            lastCleanDate = today,
                            dailyXpDate = today,
                            dailyQuestDate = today,
                            caloriesDate = today,
                            weeklyCleanWeekId = weekId,
                            pinEnabled = draft.pinEnabled,
                            onboardingCompleted = false
                        )
                        localPrefsStore.enterGuestAccount(initialProfile)
                    },
                    onAuthSuccess = { /* Flow/AuthStateListener updates resolvedUid */ }
                )
            }
        }
    } else {
        key(resolvedUid) {
            AuthenticatedEmberShell(
                currentUserId = resolvedUid,
                userEmail = displayIdentifier,
                isGoogleLinked = isGoogleLinked,
                isGuestAccount = isGuestAccount,
                localPrefsStore = localPrefsStore,
                pendingMigrationLocalUsername = localPrefs.pendingMigrationLocalUsername,
                onboardingDraft = onboardingDraft,
                pendingExternalRoute = pendingExternalRoute,
                onExternalRouteConsumed = onExternalRouteConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedEmberShell(
    currentUserId: String,
    userEmail: String,
    isGoogleLinked: Boolean,
    isGuestAccount: Boolean,
    localPrefsStore: LocalPrefsStore,
    pendingMigrationLocalUsername: String,
    onboardingDraft: OnboardingDraft,
    pendingExternalRoute: String?,
    onExternalRouteConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLinkingGoogle by remember { mutableStateOf(false) }

    val viewModel: EmberViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val prefs = LocalPrefsStore(app)
                val repo = EmberRepository(db, Firebase.auth, prefs)
                val sound = SoundEngine(app)
                EmberViewModel(repo, prefs, sound, currentUserId)
            }
        }
    )

    DisposableEffect(viewModel) {
        viewModel.soundEngine.setBgmMode(BgmMode.CHILL)
        onDispose { viewModel.soundEngine.release() }
    }

    // Refresh Android Accessibility/Overlay status, exact 24h streak, and audio lifecycle
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    ProtectionMonitor.refreshPermissions(context)
                    viewModel.soundEngine.onAppForegroundChanged(true)
                    viewModel.refreshDailyState()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    viewModel.soundEngine.onAppForegroundChanged(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(currentUserId, isGoogleLinked, pendingMigrationLocalUsername) {
        if (isGoogleLinked && pendingMigrationLocalUsername.isNotBlank()) {
            viewModel.migrateLocalAccountIfNeeded(pendingMigrationLocalUsername, userEmail)
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val urges by viewModel.urgesState.collectAsStateWithLifecycle()
    val meals by viewModel.mealsState.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val buddyLinks by viewModel.buddyLinksState.collectAsStateWithLifecycle()
    val localPrefs by viewModel.localPrefsState.collectAsStateWithLifecycle()
    val pinUnlocked by viewModel.pinUnlocked.collectAsStateWithLifecycle()
    val activeUrge by viewModel.activeUrge.collectAsStateWithLifecycle()
    val lastOutcome by viewModel.lastOutcome.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val chestRewardDialog by viewModel.chestRewardDialog.collectAsStateWithLifecycle()
    val protection by ProtectionMonitor.state.collectAsStateWithLifecycle()

    // Request POST_NOTIFICATIONS once after onboarding if not yet granted (Android 13+)
    var promptedNotifThisSession by remember(currentUserId) { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val loadedProfile = (profileState as? UiState.Success)?.data
    LaunchedEffect(currentUserId, loadedProfile != null) {
        if (profileState is UiState.Success) {
            viewModel.ensureProfileInitialized(onboardingDraft, userEmail)
        }
    }

    LaunchedEffect(currentUserId, loadedProfile?.onboardingCompleted) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            loadedProfile?.onboardingCompleted == true &&
            !promptedNotifThisSession &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            promptedNotifThisSession = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val highContrast = loadedProfile?.highContrast ?: false
    val reduceMotion = loadedProfile?.reduceMotion ?: false
    val activeTheme = AppThemeStyle.fromKey(localPrefs.activeThemeKey)
    val customThemeSpec = CustomThemeSpec.decode(localPrefs.customThemeEncoded)
    val activeMascot = MascotStyle.fromKey(localPrefs.activeMascotKey)
    val customMascotSpec = CustomMascotSpec.decode(localPrefs.customMascotEncoded)
    val activeLogo = AppLogoStyle.fromKey(localPrefs.activeLogoKey)
    val customLogoSpec = CustomLogoSpec.decode(localPrefs.customLogoEncoded)

    // Apply real Android home-screen launcher icon & app name whenever logo or stealth toggle changes
    LaunchedEffect(activeLogo, loadedProfile?.neutralAppIcon) {
        if (loadedProfile != null) {
            AppIconManager.applyLogo(
                context = context,
                selectedLogo = activeLogo,
                neutralStealthEnabled = loadedProfile.neutralAppIcon
            )
        }
    }

    // Keep ProtectionMonitor hydrated from persisted background blocker evidence
    LaunchedEffect(
        localPrefs.blockedSessionOpened,
        localPrefs.blockedDeclinedAll,
        localPrefs.blockedDeclineStartMs,
        localPrefs.blockedWatchPassUntilMs
    ) {
        ProtectionMonitor.syncFromPrefs(
            blockedOpened = localPrefs.blockedSessionOpened,
            declinedAll = localPrefs.blockedDeclinedAll,
            declineStartMs = localPrefs.blockedDeclineStartMs,
            watchPassUntilMs = localPrefs.blockedWatchPassUntilMs
        )
    }

    val currencyState = androidx.compose.runtime.remember(
        localPrefs.currencyOverride,
        localPrefs.currencyRatesJson,
        localPrefs.currencyRatesFetchedMs
    ) {
        CurrencyState(
            selectedOverride = localPrefs.currencyOverride,
            detectedCode = CurrencyCatalog.detectCurrencyCode(),
            rates = CurrencyCatalog.decodeRatesJson(localPrefs.currencyRatesJson),
            lastFetchedMs = localPrefs.currencyRatesFetchedMs
        )
    }

    CompositionLocalProvider(
        LocalCurrencyState provides currencyState,
        LocalCurrencySetter provides { code -> viewModel.setCurrencyPreference(code) }
    ) {
        EmberProtocolTheme(
            highContrast = highContrast,
            reduceMotion = reduceMotion,
            themeStyle = activeTheme,
            customThemeSpec = customThemeSpec,
            mascotStyle = activeMascot,
            customMascotSpec = customMascotSpec,
            logoStyle = activeLogo,
            customLogoSpec = customLogoSpec,
            galleryMascotPath = localPrefs.galleryMascotPath,
            galleryMascotRevision = localPrefs.galleryMascotRevision,
            galleryLogoPath = localPrefs.galleryLogoPath,
            galleryLogoRevision = localPrefs.galleryLogoRevision,
            soundEngine = viewModel.soundEngine
        ) {
            ClickVfxHost {
                val pal = LocalLasticPalette.current
        when (val state = profileState) {
            UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = pal.accent)
                }
            }

            is UiState.Error -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Could not load your account", style = MaterialTheme.typography.headlineMedium, color = pal.heading)
                        Text(state.message, style = MaterialTheme.typography.bodyMedium, color = pal.secondary)
                        StickerButton(
                            text = "Retry",
                            onClick = { viewModel.ensureProfileInitialized(onboardingDraft, userEmail) },
                            style = StickerButtonStyle.PRIMARY_BLACK,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                val profile = state.data
                when {
                    profile == null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = pal.accent)
                        }
                    }

                    profile.pinEnabled && localPrefs.pinHash.isNotEmpty() && !pinUnlocked -> {
                        PinLockGateScreen(
                            cooldownUntilMs = localPrefs.cooldownUntilMs,
                            onVerifyPin = { attempt -> viewModel.verifyPin(attempt) }
                        )
                    }

                    !profile.onboardingCompleted -> {
                        LaunchedEffect(pinUnlocked) {
                            if (!pinUnlocked) {
                                viewModel.unlockPinBypassForNoPin()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 560.dp)) {
                                FreeVsProScreen(
                                    isStandaloneTab = false,
                                    currentProActive = profile.proActive,
                                    currentPlan = profile.proPlan,
                                    soundEngine = viewModel.soundEngine,
                                    onSelectPlan = { plan, active -> viewModel.finishFreeVsPro(plan, active) },
                                    onRestorePurchase = { viewModel.finishFreeVsPro(profile.proPlan, profile.proActive) },
                                    onStayFree = { viewModel.finishFreeVsPro("free", false) }
                                )
                            }
                        }
                    }

                    else -> {
                        LaunchedEffect(pinUnlocked) {
                            if (!pinUnlocked) {
                                viewModel.unlockPinBypassForNoPin()
                            }
                        }

                var showPermissionWizard by remember { mutableStateOf(false) }

                // Prompt user once right after onboarding if Incognito Blocker permission hasn't been granted yet
                LaunchedEffect(profile.onboardingCompleted, localPrefs.permissionWizardDismissed, protection.accessibilitySettingEnabled) {
                    if (profile.onboardingCompleted &&
                        !localPrefs.permissionWizardDismissed &&
                        !protection.accessibilitySettingEnabled
                    ) {
                        showPermissionWizard = true
                    }
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: "home"

                // Deep-link from AccessibilityService / Notification
                LaunchedEffect(pendingExternalRoute) {
                    if (!pendingExternalRoute.isNullOrBlank()) {
                        if (pendingExternalRoute == "check_in") {
                            localPrefsStore.clearPendingCheckInFlag()
                        }
                        navController.navigate(pendingExternalRoute) {
                            launchSingleTop = true
                        }
                        onExternalRouteConsumed()
                    }
                }

                // If user closed a flagged browser and background activity launch was blocked by Android,
                // open the Honesty Check-In automatically the moment Lastic comes back to the foreground.
                LaunchedEffect(localPrefs.pendingCheckInAfterClose, profile.onboardingCompleted) {
                    if (localPrefs.pendingCheckInAfterClose &&
                        profile.onboardingCompleted &&
                        currentRoute != "check_in" &&
                        currentRoute != "verdict"
                    ) {
                        localPrefsStore.clearPendingCheckInFlag()
                        navController.navigate("check_in") {
                            launchSingleTop = true
                        }
                    }
                }

                val mainTabs = setOf("home", "shop", "arcade", "quests", "ranks", "calories", "stats", "badges", "buddy", "settings", "pro")
                val showBottomBar = currentRoute in mainTabs

                val buddyNicknames = remember(buddyLinks, currentUserId) {
                    buddyLinks.filter { it.status == "active" }
                        .map { if (it.ownerUid == currentUserId) it.buddyNickname else it.ownerNickname }
                        .toSet()
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = slideInVertically { it } + fadeIn(tween(200)),
                            exit = slideOutVertically { it } + fadeOut(tween(150))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (!profile.proActive) {
                                    AdMobBannerBar(modifier = Modifier.fillMaxWidth())
                                }
                                EmberBottomNavBar(
                                    currentRoute = currentRoute,
                                    onNavigate = { dest ->
                                        viewModel.soundEngine.playTap()
                                        navController.navigate(dest) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }
                    },
                    snackbarHost = {
                        if (statusBanner != null) {
                            Snackbar(
                                modifier = Modifier.padding(12.dp),
                                action = {
                                    TextButton(onClick = { viewModel.clearBanner() }) {
                                        Text("OK", color = pal.accent)
                                    }
                                }
                            ) {
                                Text(statusBanner ?: "")
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = "home",
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = {
                                    if (reduceMotion) fadeIn(tween(1))
                                    else fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))
                                },
                                exitTransition = {
                                    if (reduceMotion) fadeOut(tween(1))
                                    else fadeOut(tween(150))
                                },
                                popEnterTransition = {
                                    if (reduceMotion) fadeIn(tween(1))
                                    else fadeIn(tween(200)) + scaleIn(initialScale = 0.97f, animationSpec = tween(200))
                                },
                                popExitTransition = {
                                    if (reduceMotion) fadeOut(tween(1))
                                    else fadeOut(tween(150))
                                }
                            ) {
                                composable("home") {
                                    HomeScreen(
                                        profile = profile,
                                        localPrefs = localPrefs,
                                        protection = protection,
                                        activeUrge = activeUrge,
                                        soundEngine = viewModel.soundEngine,
                                        onUrgeButtonClick = {
                                            viewModel.soundEngine.playTap()
                                            viewModel.startOrResumeUrgeMode()
                                            navController.navigate("urge_mode") { launchSingleTop = true }
                                        },
                                        onOpenDelayGateTest = {
                                            viewModel.soundEngine.playTap()
                                            navController.navigate("delay_gate") { launchSingleTop = true }
                                        },
                                        onOpenProtectionSettings = {
                                            navController.navigate("settings") {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onOpenPermissionWizard = { showPermissionWizard = true },
                                        onOpenShop = {
                                            navController.navigate("shop") {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onOpenArcade = {
                                            navController.navigate("arcade") {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onOpenPro = {
                                            navController.navigate("pro") {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                         onClaimDailyBonus = { viewModel.claimDailyBonus() },
                                         onWatchBonusCoinsAd = { viewModel.claimBonusCoinsFromAd(15) },
                                         onExtendGoal = { nextDays ->
                                             viewModel.updateProfile { it.copy(goalDays = nextDays) }
                                         },
                                         onResumeCheckIn = {
                                             if (activeUrge.resumePromptPending) {
                                                 navController.navigate("check_in") { launchSingleTop = true }
                                             } else {
                                                 navController.navigate("urge_mode") { launchSingleTop = true }
                                             }
                                         }
                                     )
                                 }

                                 composable("shop") {
                                     CustomizeShopScreen(
                                         localPrefs = localPrefs,
                                         isProActive = profile.proActive,
                                         soundEngine = viewModel.soundEngine,
                                         onSelectOrUnlockMascot = { style, isNew -> viewModel.selectOrUnlockMascot(style, isNew) },
                                         onSelectOrUnlockTheme = { style, isNew -> viewModel.selectOrUnlockTheme(style, isNew) },
                                         onSelectOrUnlockLogo = { style, isNew -> viewModel.selectOrUnlockLogo(style, isNew) },
                                         onBuyMascotWithCoins = { style, onOk -> viewModel.buyMascotWithCoins(style, onOk) },
                                         onBuyThemeWithCoins = { style -> viewModel.buyThemeWithCoins(style) },
                                         onBuyLogoWithCoins = { style, onOk -> viewModel.buyLogoWithCoins(style, onOk) },
                                         onBuyCustomPart = { key, label, cost, onOk ->
                                             viewModel.buyCustomPartWithCoins(key, label, cost, onOk)
                                         },
                                         onBuyCoinPack = { pack -> viewModel.purchaseCoinPack(pack) },
                                         onWatchAdForMascot = { style, onOk -> viewModel.recordWatchedAdForMascot(style, onOk) },
                                         onWatchAdForTheme = { style -> viewModel.recordWatchedAdForTheme(style) },
                                         onWatchAdForLogo = { style, onOk -> viewModel.recordWatchedAdForLogo(style, onOk) },
                                         onWatchBonusCoinsAd = { viewModel.claimBonusCoinsFromAd(15) },
                                         onSaveCustomMascot = { spec, isNew -> viewModel.saveCustomMascot(spec, isNew) },
                                         onSaveCustomTheme = { spec -> viewModel.saveCustomTheme(spec) },
                                         onSaveCustomLogo = { spec -> viewModel.saveCustomLogo(spec) },
                                         onUploadGalleryMascotUri = { uri -> viewModel.uploadGalleryMascot(context, uri) },
                                         onUploadGalleryLogoUri = { uri -> viewModel.uploadGalleryLogo(context, uri) },
                                         onOpenArcade = {
                                             navController.navigate("arcade") {
                                                 popUpTo("home") { saveState = true }
                                                 launchSingleTop = true
                                                 restoreState = true
                                             }
                                         },
                                         onOpenPro = {
                                             navController.navigate("pro") {
                                                 popUpTo("home") { saveState = true }
                                                 launchSingleTop = true
                                                 restoreState = true
                                             }
                                         }
                                     )
                                 }

                                 composable("arcade") {
                                     ArcadeGamesScreen(
                                         localPrefs = localPrefs,
                                         isProActive = profile.proActive,
                                         soundEngine = viewModel.soundEngine,
                                         onConsumePlay = { onAllowed, onLimit ->
                                             viewModel.tryConsumeArcadePlay(profile.proActive, onAllowed, onLimit)
                                         },
                                         onSubmitWin = { key, scoreOrMs, coins, xp ->
                                             viewModel.submitArcadeWin(key, scoreOrMs, coins, xp)
                                         },
                                         onWatchBonusCoinsAd = { viewModel.claimBonusCoinsFromAd(15) },
                                         onGrantExtraGamesAd = { viewModel.grantExtraArcadeGamesFromAd() },
                                         onDoubleArcadeCoins = { extra -> viewModel.claimDoubleArcadeCoins(extra) },
                                         onOpenShop = {
                                             navController.navigate("shop") {
                                                 popUpTo("home") { saveState = true }
                                                 launchSingleTop = true
                                                 restoreState = true
                                             }
                                         },
                                         onOpenPro = {
                                             navController.navigate("pro") {
                                                 popUpTo("home") { saveState = true }
                                                 launchSingleTop = true
                                                 restoreState = true
                                             }
                                         }
                                     )
                                 }

                                composable("urge_mode") {
                                    UrgeModeScreen(
                                        activeUrge = activeUrge,
                                        proActive = profile.proActive,
                                        soundEngine = viewModel.soundEngine,
                                        onSelectTile = { viewModel.selectUrgeTile(it) },
                                        onCompleteTileActivity = { viewModel.completeUrgeActivity() },
                                        onOpenWorkout = { navController.navigate("workout") },
                                        onOpenPro = { navController.navigate("pro") },
                                        onGoToCheckIn = { navController.navigate("check_in") },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("workout") {
                                    WorkoutScreen(
                                        activeUrge = activeUrge,
                                        soundEngine = viewModel.soundEngine,
                                        onCompleteTask = { key -> viewModel.completeWorkoutTask(key) },
                                        onGoToCheckIn = { navController.navigate("check_in") },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("delay_gate") {
                                    DelayGateScreen(
                                        delaySeconds = profile.delaySeconds.toInt(),
                                        soundEngine = viewModel.soundEngine,
                                        strictMathGuardEnabled = profile.proActive && localPrefs.strictMathGuard,
                                        onGoBackSafe = {
                                            navController.navigate("home") {
                                                popUpTo("home") { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        },
                                        onContinueToLagMode = {
                                            navController.navigate("lag_mode") { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable("lag_mode") {
                                    LagModeScreen(
                                        soundEngine = viewModel.soundEngine,
                                        streakDays = loadedProfile?.streakDays ?: localPrefs.cachedStreakDays,
                                        onClosedSafe = {
                                            navController.navigate("check_in") { launchSingleTop = true }
                                        },
                                        onSimulateVideoWarning = {
                                            navController.navigate("video_warning") { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable("video_warning") {
                                    VideoWarningScreen(
                                        streakDays = loadedProfile?.streakDays ?: localPrefs.cachedStreakDays,
                                        onCloseTab = {
                                            navController.navigate("check_in") { launchSingleTop = true }
                                        },
                                        onKeepWatching = {
                                            navController.navigate("still_watching") { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable("still_watching") {
                                    StillWatchingScreen(
                                        streakDays = loadedProfile?.streakDays ?: localPrefs.cachedStreakDays,
                                        onCloseBetterThanThis = {
                                            navController.navigate("check_in") { launchSingleTop = true }
                                        },
                                        onContinueAnywayToCheckIn = {
                                            navController.navigate("check_in") { launchSingleTop = true }
                                        }
                                    )
                                }

                                composable("check_in") {
                                    CheckInScreen(
                                        onSubmitClaim = { claim ->
                                            viewModel.submitCheckIn(claim) {
                                                navController.navigate("verdict") {
                                                    popUpTo("home") { inclusive = false }
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    )
                                }

                                composable("verdict") {
                                    val outcome = lastOutcome
                                    LaunchedEffect(outcome) {
                                        if (outcome == null) {
                                            navController.navigate("home") {
                                                popUpTo("home") { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                    if (outcome != null) {
                                        VerdictOutcomeScreen(
                                            outcome = outcome,
                                            profile = profile,
                                            soundEngine = viewModel.soundEngine,
                                            onDoneToHome = {
                                                navController.navigate("home") {
                                                    popUpTo("home") { inclusive = true }
                                                    launchSingleTop = true
                                                }
                                            },
                                            onAppealCaughtLie = { viewModel.appealLastCaughtLie() },
                                            onOpenSupport = {
                                                navController.navigate("settings") { launchSingleTop = true }
                                            }
                                        )
                                    } else {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = pal.accent)
                                        }
                                    }
                                }

                                composable("quests") {
                                    QuestsScreen(
                                        profile = profile,
                                        chestRewardDialog = chestRewardDialog,
                                        onDismissChestDialog = { viewModel.dismissChestDialog() },
                                        onClaimDailyQuest = { viewModel.claimDailyQuest(it) },
                                        onClaimWeeklyChest = { viewModel.claimWeeklyChest() }
                                    )
                                }

                                composable("ranks") {
                                    RanksScreen(
                                        profile = profile,
                                        leaderboard = leaderboard,
                                        buddyNicknames = buddyNicknames,
                                        onOpenLeaderboardSettings = { navController.navigate("settings") }
                                    )
                                }

                                composable("calories") {
                                    CaloriesScreen(
                                        profile = profile,
                                        meals = meals,
                                        onEnableCalories = {
                                            viewModel.updateProfile { it.copy(caloriesEnabled = true) }
                                        },
                                        onLogMeal = { label, cal -> viewModel.logMeal(label, cal) },
                                        onFlagEatingSupport = { viewModel.flagEatingSupportAndDisableCalories() }
                                    )
                                }

                                composable("stats") {
                                    StatsScreen(
                                        profile = profile,
                                        urges = urges,
                                        onOpenPro = { navController.navigate("pro") }
                                    )
                                }

                                composable("badges") {
                                    BadgesScreen(profile = profile)
                                }

                                composable("buddy") {
                                    BuddyScreen(
                                        profile = profile,
                                        buddyLinks = buddyLinks,
                                        onCreateInvite = { viewModel.createBuddyInvite() },
                                        onAcceptInvite = { viewModel.acceptBuddyInvite(it) },
                                        onUpdateToggles = { link, s, l, m, w ->
                                            viewModel.updateBuddyToggles(link, s, l, m, w)
                                        },
                                        onDisconnect = { viewModel.disconnectBuddy(it) }
                                    )
                                }

                                composable("settings") {
                                    SettingsScreen(
                                        profile = profile,
                                        userEmail = userEmail,
                                        isGoogleLinked = isGoogleLinked,
                                        isGuestAccount = isGuestAccount,
                                        isLinkingGoogle = isLinkingGoogle,
                                        onLinkGoogleAccount = {
                                            val localUser = localPrefs.activeLocalUsername
                                            isLinkingGoogle = true
                                            scope.launch {
                                                localPrefsStore.setPendingGoogleLinkMigration(localUser)
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {
                                                        isLinkingGoogle = false
                                                    },
                                                    onAuthError = { msg ->
                                                        isLinkingGoogle = false
                                                        scope.launch { localPrefsStore.setPendingGoogleLinkMigration("") }
                                                        viewModel.showBanner(msg)
                                                    },
                                                    scope = scope,
                                                    onAuthCancelled = {
                                                        isLinkingGoogle = false
                                                        scope.launch { localPrefsStore.setPendingGoogleLinkMigration("") }
                                                    }
                                                )
                                            }
                                        },
                                        onUpgradeGuestToLocalAccount = { username, password ->
                                            val res = localPrefsStore.upgradeGuestToLocalAccount(username, password)
                                            if (res.isSuccess) {
                                                viewModel.showBanner("Guest progress saved as @${res.getOrNull()}!")
                                            }
                                            res
                                        },
                                        protection = protection,
                                        soundEngine = viewModel.soundEngine,
                                        bgmEnabled = localPrefs.bgmEnabled,
                                        bgmVolume = localPrefs.bgmVolume,
                                        onSetBgmEnabled = { viewModel.setBgmEnabled(it) },
                                        onSetBgmVolume = { viewModel.setBgmVolume(it) },
                                        strictMathGuard = localPrefs.strictMathGuard,
                                        onToggleStrictMathGuard = { viewModel.setStrictMathGuard(it) },
                                        onOpenPermissionWizard = { showPermissionWizard = true },
                                        onOpenShop = {
                                            navController.navigate("shop") {
                                                popUpTo("home") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        onUpdateProfile = { viewModel.updateProfile(it) },
                                        onSetPin = { viewModel.setPinCode(it) },
                                        onOpenPro = { navController.navigate("pro") },
                                        onSignOut = {
                                            scope.launch {
                                                localPrefsStore.signOutLocalAccount()
                                                signOutUser(credentialManager, scope)
                                            }
                                        },
                                        onDeleteMyData = {
                                            viewModel.deleteAllMyData {
                                                scope.launch {
                                                    localPrefsStore.signOutLocalAccount()
                                                    signOutUser(credentialManager, scope)
                                                }
                                            }
                                        }
                                    )
                                }

                                composable("pro") {
                                    FreeVsProScreen(
                                        isStandaloneTab = true,
                                        currentProActive = profile.proActive,
                                        currentPlan = profile.proPlan,
                                        soundEngine = viewModel.soundEngine,
                                        onSelectPlan = { plan, active ->
                                            viewModel.updateProfile { it.copy(proPlan = plan, proActive = active) }
                                        },
                                        onRestorePurchase = {
                                            viewModel.updateProfile { it }
                                        },
                                        onStayFree = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                        if (showPermissionWizard) {
                            ProtectionPermissionsDialog(
                                protection = protection,
                                onDismiss = {
                                    showPermissionWizard = false
                                    viewModel.dismissPermissionWizard()
                                },
                                onOpenSettings = {
                                    navController.navigate("settings") {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}
}
}

