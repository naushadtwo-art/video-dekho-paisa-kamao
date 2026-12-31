package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.example.data.AdMobManager
import com.example.data.AppUpdateChecker
import com.example.data.ConnectivityObserver
import com.example.data.DeviceSecurityChecker
import com.example.data.LocalRewardsStorage
import com.example.data.PromoMediaGenerator
import com.example.data.ServerRewardsRepository
import com.example.data.ShareAndInstallHelper
import com.example.data.SocialPlatform
import com.example.data.computeDeviceHash
import com.example.data.formatLoggedInAccountLabel
import com.example.data.signOutUser
import com.example.model.AdOwnerType
import com.example.model.MainTab
import com.example.model.VideoItem
import com.example.ui.RewardsViewModel
import com.example.ui.components.AppDisabledScreen
import com.example.ui.components.AppUpdateRequiredScreen
import com.example.ui.components.AutoCompanyAdScreen
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.InstallGuideDialog
import com.example.ui.components.OfflineScreen
import com.example.ui.components.OwnerControlPanelDialog
import com.example.ui.components.OwnerPinDialog
import com.example.ui.components.SettingsDialog
import com.example.model.YouTubeSearchUiState
import com.example.ui.components.YouTubePlayerOverlay
import com.example.ui.components.VideoCommentsDialog
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.screens.AccountBlockedScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.ServerSyncGateScreen
import com.example.ui.screens.BrandPartnerScreen
import com.example.ui.screens.CompanyAdScreen
import com.example.ui.screens.DeviceLockedScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PromotionScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubmitVideoScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.VideoDekhoTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        val initialStorage = LocalRewardsStorage(applicationContext)
        AdMobManager.initialize(
            context = applicationContext,
            interstitialAdUnitId = initialStorage.loadAdMobInterstitialId(),
            rewardedAdUnitId = initialStorage.loadAdMobRewardedId(),
        )
        enableEdgeToEdge()
        val initialRefCode = intent?.data?.getQueryParameter("ref").orEmpty()
        setContent {
            VideoDekhoTheme {
                VideoDekhoApp(initialRefCode = initialRefCode)
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val destinations = listOf(
    NavDestination(
        tab = MainTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    NavDestination(
        tab = MainTab.VIDEOS,
        labelRes = R.string.nav_videos,
        selectedIcon = Icons.Rounded.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
    ),
    NavDestination(
        tab = MainTab.WALLET,
        labelRes = R.string.nav_wallet,
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
    ),
)

private fun isFirebaseReady(context: Context): Boolean = runCatching {
    if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context) != null
    } else {
        true
    }
}.getOrDefault(false)

private fun safeCurrentUser(context: Context): FirebaseUser? =
    if (isFirebaseReady(context)) runCatching { Firebase.auth.currentUser }.getOrNull() else null

@Composable
private fun VideoDekhoApp(initialRefCode: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val storage = remember(context) { LocalRewardsStorage(context) }
    val firebaseReady = remember(context) { isFirebaseReady(context) }
    val serverRepo = remember(context, firebaseReady) {
        if (firebaseReady) ServerRewardsRepository.createOrNull(context) else null
    }
    val deviceHash = remember(context) { computeDeviceHash(context) }
    val viewModel: RewardsViewModel = viewModel(
        factory = RewardsViewModel.factory(
            storage = storage,
            serverRepo = serverRepo,
            deviceHash = deviceHash,
            securityInspector = { DeviceSecurityChecker.inspect(context) },
        ),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val homeListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val isOnline by ConnectivityObserver.observeOnlineStatus(context)
        .collectAsStateWithLifecycle(initialValue = ConnectivityObserver.isCurrentlyOnline(context))

    var availableUpdateTag by rememberSaveable { mutableStateOf<String?>(null) }
    var updatePopupDismissed by rememberSaveable { mutableStateOf(false) }
    var updateCheckedThisLaunch by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        viewModel.setOnlineStatus(isOnline)
        if (isOnline && !updateCheckedThisLaunch) {
            updateCheckedThisLaunch = true
            val newerTag = AppUpdateChecker.checkLatestReleaseUpdate()
            if (newerTag != null) {
                availableUpdateTag = newerTag
            }
        }
    }

    LaunchedEffect(initialRefCode) {
        if (initialRefCode.isNotBlank()) {
            viewModel.setPendingReferrerCode(initialRefCode)
        }
    }

    LaunchedEffect(uiState.admobInterstitialId, uiState.admobRewardedId) {
        AdMobManager.updateAdUnitIds(
            context = context,
            interstitialAdUnitId = uiState.admobInterstitialId,
            rewardedAdUnitId = uiState.admobRewardedId,
        )
    }

    var currentUser by remember { mutableStateOf(safeCurrentUser(context)) }
    val isVerifiedOwner = currentUser?.email?.trim().equals(ServerRewardsRepository.ADMIN_EMAIL, ignoreCase = true)
    var showLoginPromptForWithdrawal by remember { mutableStateOf(false) }
    var showOwnerAdminScreen by rememberSaveable { mutableStateOf(false) }
    var showCompanyAdPage by rememberSaveable { mutableStateOf(false) }
    var showBrandPartnerPage by rememberSaveable { mutableStateOf(false) }
    var showSubmitVideoPage by rememberSaveable { mutableStateOf(false) }
    var showPromotionPage by rememberSaveable { mutableStateOf(false) }
    var selectedAdOwnerTypeName by rememberSaveable { mutableStateOf(AdOwnerType.SELF.name) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showOwnerPinDialog by rememberSaveable { mutableStateOf(false) }
    var showOwnerControlDialog by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, currentUser?.uid) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    isAppForeground = true
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    viewModel.updateUserPresence(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(currentUser?.uid, isAppForeground, isOnline) {
        if (currentUser == null || !isOnline || !isAppForeground) return@LaunchedEffect
        while (true) {
            serverRepo?.updateUserPresence(true)
            delay(ServerRewardsRepository.PRESENCE_HEARTBEAT_MS)
        }
    }

    // Track Verified Account Auth state changes cleanly
    DisposableEffect(firebaseReady) {
        if (!firebaseReady) return@DisposableEffect onDispose {}
        val auth = runCatching { Firebase.auth }.getOrNull() ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            currentUser = user
            if (user == null) {
                viewModel.resetSessionOnSignOut()
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // Sync server user ID profile once signed in with Google; open Home page directly
    LaunchedEffect(currentUser?.uid, isVerifiedOwner) {
        if (!isVerifiedOwner) {
            showOwnerAdminScreen = false
            showOwnerControlDialog = false
        }
        if (currentUser != null) {
            showLoginPromptForWithdrawal = false
            viewModel.onAuthenticatedSessionStarted()
        } else {
            showOwnerAdminScreen = false
            showCompanyAdPage = false
            showBrandPartnerPage = false
            showSubmitVideoPage = false
            showPromotionPage = false
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val message = uiState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearToast()
    }

    val requireSignInThenRun: (() -> Unit) -> Unit = { action ->
        if (currentUser == null) {
            showLoginPromptForWithdrawal = true
        } else {
            action()
        }
    }

    val activity = remember(context) { context as? ComponentActivity }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    val watchVideoWithInterstitial: (VideoItem) -> Unit = { video ->
        if (viewModel.canStartVideoNow()) {
            if (uiState.activeCompanyAd != null && !uiState.autoAdCompletedOnce) {
                viewModel.startWatchingVideo(video)
            } else {
                AdMobManager.showInterstitialAd(
                    activity = activity,
                    adUnitId = uiState.admobInterstitialId,
                    onFinished = { viewModel.openVideoAfterInterstitial(video) },
                )
            }
        }
    }

    val watchRewardedAd: () -> Unit = {
        val sessionToken = viewModel.beginRewardedAdSession()
        if (sessionToken != null) {
            AdMobManager.showRewardedAd(
                activity = activity,
                adUnitId = uiState.admobRewardedId,
                onUserEarnedReward = { viewModel.onRewardedAdEarnedReward(sessionToken) },
                onClosedWithoutReward = { viewModel.onRewardedAdClosedWithoutReward(sessionToken) },
                onAdUnavailable = { viewModel.onRewardedAdUnavailable(sessionToken) },
            )
        }
    }

    BackHandler(enabled = !uiState.isAppEnabled || uiState.isUpdateRequired) {
        // Blocked while app is globally disabled or requires a mandatory APK update
    }

    val activeYouTubeVideo = uiState.activeYouTubeVideo

    Box(modifier = Modifier.fillMaxSize()) {
        if (!uiState.isAppEnabled) {
            AppDisabledScreen(
                onOpenOwnerPinPrompt = { showOwnerPinDialog = true },
            )
        } else if (uiState.isUpdateRequired) {
            AppUpdateRequiredScreen(
                onOpenOwnerPinPrompt = { showOwnerPinDialog = true },
                onUpdateClick = {
                    if (!ShareAndInstallHelper.openAppDownloadLink(context)) {
                        viewModel.showInfoToast("Download link kholne ke liye browser install karein.")
                    }
                },
            )
        } else if (activeYouTubeVideo != null) {
            val relatedYouTubeVideos = (uiState.youtubeSearchState as? YouTubeSearchUiState.Success)
                ?.videos
                .orEmpty()
                .ifEmpty { uiState.youtubeFeedVideos }
            YouTubePlayerOverlay(
                video = activeYouTubeVideo,
                relatedVideos = relatedYouTubeVideos,
                userCoins = uiState.userCoins,
                onSelectVideo = viewModel::openYouTubeVideo,
                onAwardWatchCoinStep = viewModel::awardYouTubeWatchCoins,
                onSessionFinished = viewModel::finishYouTubeWatchSession,
                onClose = viewModel::closeYouTubePlayer,
            )
        } else {
            Crossfade(
                targetState = uiState.showSplash,
                animationSpec = tween(durationMillis = 380),
                label = "launchSplash",
            ) { splashActive ->
                when {
                    splashActive -> {
                        SplashScreen(onFinished = viewModel::dismissSplash)
                    }

                    // 100% Online check: show "Internet Chalu Karo" when disconnected
                    !uiState.isOnline -> {
                        OfflineScreen(
                            onRetryClick = {
                                viewModel.setOnlineStatus(ConnectivityObserver.isCurrentlyOnline(context))
                            },
                        )
                    }

                    // Account Block security stop screen (Admin blocked accounts only)
                    currentUser != null && uiState.isAccountBlocked -> {
                        AccountBlockedScreen(
                            reason = uiState.blockReason,
                            onSignOut = {
                                signOutUser(credentialManager, scope) { currentUser = null }
                            },
                        )
                    }

                    currentUser != null && uiState.deviceLockedToOtherAccount -> {
                        DeviceLockedScreen(
                            onSignOut = {
                                signOutUser(credentialManager, scope) { currentUser = null }
                            },
                        )
                    }

                    // Mandatory Google / Email Login Gate (no guest skip allowed)
                    currentUser == null || showLoginPromptForWithdrawal -> {
                        AuthGateScreen(
                            allowDismiss = false,
                            onAuthSuccess = {
                                currentUser = safeCurrentUser(context)
                                showLoginPromptForWithdrawal = false
                                viewModel.onLoginCompletedOpenHome()
                                viewModel.onAuthenticatedSessionStarted()
                            },
                        )
                    }

                    // Strict Server Sync Gate: never silently fall back to local mode
                    serverRepo == null || !uiState.isAuthReady || uiState.serverSyncError != null -> {
                        ServerSyncGateScreen(
                            isLoading = serverRepo != null && uiState.isServerSyncInProgress && uiState.serverSyncError == null,
                            errorMessage = when {
                                serverRepo == null -> "Server configuration nahi mili (Firebase config missing). Sahi config ke sath app build karein."
                                else -> uiState.serverSyncError
                            },
                            onRetry = { viewModel.retryServerSync() },
                            onSignOut = {
                                signOutUser(credentialManager, scope) { currentUser = null }
                            },
                        )
                    }

            // Active Company Ad gate (only when a real business ad is active)
            uiState.showAutoCompanyAd && uiState.activeCompanyAd != null -> {
                BackHandler {
                    viewModel.dismissAutoCompanyAd()
                }
                AutoCompanyAdScreen(
                    activeAd = uiState.activeCompanyAd,
                    onAdFinishedAutoPlayVideo = viewModel::onAutoCompanyAdCompleted,
                )
            }

            else -> androidx.compose.runtime.key(currentUser?.uid) {
                BackHandler(
                    enabled = (isVerifiedOwner && showOwnerAdminScreen) || showCompanyAdPage || showBrandPartnerPage || showSubmitVideoPage || showPromotionPage,
                ) {
                    showOwnerAdminScreen = false
                    showCompanyAdPage = false
                    showBrandPartnerPage = false
                    showSubmitVideoPage = false
                    showPromotionPage = false
                }

                BackHandler(
                    enabled = !(isVerifiedOwner && showOwnerAdminScreen) && !showCompanyAdPage && !showBrandPartnerPage && !showSubmitVideoPage && !showPromotionPage && uiState.selectedTab != MainTab.HOME,
                ) {
                    viewModel.selectTab(MainTab.HOME)
                }

                BackHandler(
                    enabled = !(isVerifiedOwner && showOwnerAdminScreen) && !showCompanyAdPage && !showBrandPartnerPage && !showSubmitVideoPage && !showPromotionPage && uiState.selectedTab == MainTab.HOME,
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastBackPressMs <= 2000L) {
                        activity?.finish()
                    } else {
                        lastBackPressMs = now
                        viewModel.showInfoToast("App band karne ke liye dobara Back dabayein")
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!useNavRail && !(isVerifiedOwner && showOwnerAdminScreen) && !showCompanyAdPage && !showBrandPartnerPage && !showSubmitVideoPage && !showPromotionPage) {
                                Column(
                                    modifier = Modifier
                                        .background(Color.Black)
                                        .windowInsetsPadding(WindowInsets.navigationBars),
                                ) {
                                    NavigationBar(
                                        modifier = Modifier.testTag("bottom_navigation_bar"),
                                        containerColor = Color.Black,
                                        tonalElevation = 6.dp,
                                    ) {
                                        destinations.forEach { dest ->
                                            val selected = uiState.selectedTab == dest.tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(dest.tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = stringResource(dest.labelRes),
                                                    )
                                                },
                                                label = { Text(text = stringResource(dest.labelRes), maxLines = 1) },
                                                modifier = Modifier.testTag("nav_item_${dest.tab.name.lowercase()}"),
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = Color.Black,
                                                    selectedTextColor = Color.White,
                                                    indicatorColor = GoldBright,
                                                    unselectedIconColor = Color(0xFF9CA3AF),
                                                    unselectedTextColor = Color(0xFFD1D5DB),
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (isVerifiedOwner && showOwnerAdminScreen) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                        .statusBarsPadding(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF141414))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = { showOwnerAdminScreen = false },
                                            modifier = Modifier.testTag("owner_admin_back_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = stringResource(R.string.cd_back),
                                                tint = Color.White,
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.owner_panel_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = {
                                                viewModel.clearOwnerPanelFeedback()
                                                showOwnerControlDialog = true
                                            },
                                            modifier = Modifier.testTag("owner_admin_app_switch_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = GoldBright,
                                            )
                                            Spacer(modifier = Modifier.padding(2.dp))
                                            Text(
                                                text = "App ON/OFF",
                                                color = GoldBright,
                                            )
                                        }
                                    }
                                    AdminScreen(
                                        adminState = uiState.adminState,
                                        realVideos = uiState.adminState.allVideosForAdmin.ifEmpty { uiState.videos },
                                        companyAds = uiState.companyAds,
                                        admobBannerId = uiState.admobBannerId,
                                        admobInterstitialId = uiState.admobInterstitialId,
                                        admobRewardedId = uiState.admobRewardedId,
                                        onSaveAdMobIds = viewModel::updateAdMobIds,
                                        onSetupPin = viewModel::setupAdminPin,
                                        onUnlockWithPin = viewModel::unlockAdminWithPin,
                                        onChangePassword = viewModel::changeAdminPassword,
                                        onLockPanel = viewModel::lockAdminPanel,
                                        onSaveSettings = viewModel::saveAdminPayoutSettings,
                                        onWithdrawClick = {
                                            requireSignInThenRun { viewModel.withdrawAdminEarnings() }
                                        },
                                        onApproveUserRequest = { req ->
                                            viewModel.approveUserWithdrawalRequest(req.id, req.userId)
                                        },
                                        onRejectUserRequest = { req ->
                                            viewModel.rejectUserWithdrawalRequest(req.id, req.userId)
                                        },
                                        onAddRealVideo = { title, artist, category, url ->
                                            requireSignInThenRun {
                                                viewModel.publishRealVideo(title, artist, category, url)
                                            }
                                        },
                                        onDeleteRealVideo = { videoId ->
                                            requireSignInThenRun {
                                                viewModel.deleteRealVideo(videoId)
                                            }
                                        },
                                        onToggleVideoActive = { videoId, active ->
                                            requireSignInThenRun {
                                                viewModel.toggleRealVideoActive(videoId, active)
                                            }
                                        },
                                        onPublishCompanyAd = { name, tagline, contact, plan, coins, mediaUrl, placement, durationDays ->
                                            requireSignInThenRun {
                                                viewModel.publishRealCompanyAd(
                                                    companyName = name,
                                                    tagline = tagline,
                                                    contactOrUrl = contact,
                                                    planLabel = plan,
                                                    rewardCoinsPerView = coins,
                                                    mediaUrl = mediaUrl,
                                                    placement = placement,
                                                    durationDays = durationDays,
                                                )
                                            }
                                        },
                                        onDeleteCompanyAd = { adId ->
                                            requireSignInThenRun {
                                                viewModel.deleteRealCompanyAd(adId)
                                            }
                                        },
                                        onToggleAdActive = { adId, active ->
                                            requireSignInThenRun {
                                                viewModel.toggleCompanyAdActive(adId, active)
                                            }
                                        },
                                        onReviewVideoSubmission = { item, approve ->
                                            requireSignInThenRun {
                                                viewModel.reviewVideoSubmission(item, approve)
                                            }
                                        },
                                        onApproveAdForPayment = { item ->
                                            requireSignInThenRun {
                                                viewModel.approveAdForPayment(item)
                                            }
                                        },
                                        onReviewAdSubmission = { item, approve, placement, mediaUrl ->
                                            requireSignInThenRun {
                                                viewModel.reviewAdSubmission(
                                                    item = item,
                                                    approve = approve,
                                                    placement = placement,
                                                    mediaUrl = mediaUrl,
                                                )
                                            }
                                        },
                                        onMarkFakeUtrAd = { item ->
                                            requireSignInThenRun {
                                                viewModel.markFakeUtrAd(item)
                                            }
                                        },
                                        onToggleUserBlocked = { userId, blocked ->
                                            requireSignInThenRun {
                                                viewModel.toggleUserBlocked(userId, blocked)
                                            }
                                        },
                                        onDismissWithdrawalBanner = viewModel::clearAdminWithdrawalBanner,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else if (showPromotionPage) {
                                PromotionScreen(
                                    referralCode = uiState.referralCode,
                                    shareCount = uiState.shareCount,
                                    referralsCompletedCount = uiState.referralsCompletedCount,
                                    onBack = { showPromotionPage = false },
                                    onSharedReward = { channel -> viewModel.onAppSharedReward(channel) },
                                    onShowMessage = viewModel::showInfoToast,
                                )
                            } else if (showSubmitVideoPage) {
                                SubmitVideoScreen(
                                    onBack = { showSubmitVideoPage = false },
                                    onSubmitToServer = { title, name, phone, cat, url ->
                                        viewModel.submitVideoForApproval(title, name, phone, cat, url)
                                    },
                                    myAdSubmissions = uiState.myAdSubmissions,
                                    onSubmitAdForReview = { name, mobile, company, adType, message, mediaSummary ->
                                        viewModel.submitAdContentForReview(
                                            submitterName = name,
                                            contactNumber = mobile,
                                            companyName = company,
                                            adType = adType,
                                            messageText = message,
                                            mediaSummary = mediaSummary,
                                        )
                                    },
                                    onSubmitPaymentUtr = { subId, company, plan, utr ->
                                        viewModel.submitAdPaymentUtr(
                                            submissionId = subId,
                                            companyName = company,
                                            planLabel = plan,
                                            utrNumber = utr,
                                        )
                                    },
                                    onShowMessage = viewModel::showInfoToast,
                                )
                            } else if (showBrandPartnerPage) {
                                BrandPartnerScreen(
                                    totalAppVideoViews = uiState.totalAppVideoViews,
                                    onBack = { showBrandPartnerPage = false },
                                    onShowMessage = viewModel::showInfoToast,
                                    onSubmitAdToServer = { name, phone, plan, tagline, utr ->
                                        viewModel.submitAdForApproval(
                                            companyName = name,
                                            contactNumber = phone,
                                            planLabel = plan,
                                            tagline = tagline,
                                            utrNumber = utr,
                                            mediaSummary = "Brand Package Inquiry",
                                            requireUtr = false,
                                        )
                                    },
                                )
                            } else if (showCompanyAdPage) {
                                CompanyAdScreen(
                                    onBack = { showCompanyAdPage = false },
                                    onShowMessage = viewModel::showInfoToast,
                                    initialAdOwnerType = AdOwnerType.entries.firstOrNull { it.name == selectedAdOwnerTypeName }
                                        ?: AdOwnerType.SELF,
                                    myAdSubmissions = uiState.myAdSubmissions,
                                    onSubmitAdForReview = { name, mobile, company, adType, message, mediaSummary ->
                                        viewModel.submitAdContentForReview(
                                            submitterName = name,
                                            contactNumber = mobile,
                                            companyName = company,
                                            adType = adType,
                                            messageText = message,
                                            mediaSummary = mediaSummary,
                                        )
                                    },
                                    onSubmitAdPaymentUtr = { subId, company, plan, utr ->
                                        viewModel.submitAdPaymentUtr(
                                            submissionId = subId,
                                            companyName = company,
                                            planLabel = plan,
                                            utrNumber = utr,
                                        )
                                    },
                                )
                            } else {
                            if (useNavRail) {
                                NavigationRail(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .statusBarsPadding()
                                        .testTag("navigation_rail"),
                                    containerColor = Color.Black,
                                ) {
                                    destinations.forEach { dest ->
                                        val selected = uiState.selectedTab == dest.tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                )
                                            },
                                            label = { Text(text = stringResource(dest.labelRes), maxLines = 1) },
                                            modifier = Modifier.testTag("rail_item_${dest.tab.name.lowercase()}"),
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = Color.Black,
                                                selectedTextColor = Color.White,
                                                indicatorColor = GoldBright,
                                                unselectedIconColor = Color(0xFF9CA3AF),
                                                unselectedTextColor = Color(0xFFD1D5DB),
                                            ),
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                // Pure Black top bar + Pure White "Video Dekho Paisa Kamao" title
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black)
                                        .statusBarsPadding(),
                                ) {
                                    BrandHeaderBar(
                                        balanceCoins = uiState.userCoins,
                                        onWalletClick = { viewModel.selectTab(MainTab.WALLET) },
                                        isLoggedIn = currentUser != null,
                                        onLoginClick = { showLoginPromptForWithdrawal = true },
                                        onSettingsClick = { showSettingsDialog = true },
                                        totalUsersCount = uiState.totalUsersCount,
                                        onlineUsersCount = uiState.onlineUsersCount,
                                    )
                                }

                                Crossfade(
                                    targetState = uiState.selectedTab,
                                    animationSpec = tween(durationMillis = 220),
                                    label = "tabTransition",
                                    modifier = Modifier.weight(1f),
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> HomeScreen(
                                            uiState = uiState,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectCategory,
                                            onWatchCompanyAd = viewModel::launchCompanyAdManually,
                                            onWatchRewardedAd = watchRewardedAd,
                                            onReferFriendWhatsApp = {
                                                val ok = ShareAndInstallHelper.shareToWhatsApp(context, uiState.referralCode)
                                                if (ok) viewModel.onAppSharedReward("WhatsApp")
                                                else viewModel.showInfoToast("Share app open nahi hua — dobara koshish karein.")
                                            },
                                            onShareAllApps = {
                                                val ok = ShareAndInstallHelper.shareToAllApps(context, uiState.referralCode)
                                                if (ok) viewModel.onAppSharedReward("Social Share")
                                                else viewModel.showInfoToast("Share menu open nahi hua — dobara koshish karein.")
                                            },
                                            onOpenInstallGuide = viewModel::openInstallDialog,
                                            onInstallAppDirect = {
                                                val msg = ShareAndInstallHelper.requestAddToHomeScreen(context)
                                                viewModel.showInfoToast(msg)
                                            },
                                            onOpenCompanyAdPage = { showCompanyAdPage = true },
                                            onOpenBrandPartnerPage = { showBrandPartnerPage = true },
                                            onOpenAdFormWithType = { ownerType ->
                                                selectedAdOwnerTypeName = ownerType.name
                                                showCompanyAdPage = true
                                            },
                                            onOpenSubmitVideoPage = { showSubmitVideoPage = true },
                                            onSharePublishedApp = {
                                                val ok = ShareAndInstallHelper.sharePublishedAppAll(context, uiState.referralCode)
                                                if (ok) viewModel.onAppSharedReward("Publish Share")
                                                else viewModel.showInfoToast("Share menu open nahi hua — dobara koshish karein.")
                                            },
                                            onWatchVideo = watchVideoWithInterstitial,
                                            onToggleLikeVideo = viewModel::toggleLikeVideo,
                                            onToggleSubscribeChannel = viewModel::toggleSubscribeChannel,
                                            onShareVideo = { video ->
                                                ShareAndInstallHelper.shareVideo(
                                                    context = context,
                                                    videoTitle = video.title,
                                                    videoUrl = video.videoUrl,
                                                    referralCode = uiState.referralCode,
                                                )
                                            },
                                            onShareVideoToPlatform = { video, platform ->
                                                val ok = PromoMediaGenerator.shareVideoToPlatform(
                                                    context = context,
                                                    platform = platform,
                                                    videoTitle = video.title,
                                                    videoUrl = video.videoUrl,
                                                    referralCode = uiState.referralCode,
                                                )
                                                if (ok) {
                                                    viewModel.onAppSharedReward(platform.label)
                                                    if (platform == SocialPlatform.INSTAGRAM || platform == SocialPlatform.YOUTUBE) {
                                                        viewModel.showInfoToast("Video + App Link copy ho gaya! ${platform.label} pe paste karein.")
                                                    }
                                                } else {
                                                    viewModel.showInfoToast("${platform.label} open nahi hua — dobara koshish karein.")
                                                }
                                            },
                                            onOpenPromotionPage = { showPromotionPage = true },
                                            onShowMessage = viewModel::showInfoToast,
                                            onSharedPromoReward = { channel -> viewModel.onAppSharedReward(channel) },
                                            onOpenComments = viewModel::openCommentsForVideo,
                                            onSeeAllVideos = { viewModel.selectTab(MainTab.VIDEOS) },
                                            onOpenWallet = { viewModel.selectTab(MainTab.WALLET) },
                                            onYouTubeSearchQueryChange = viewModel::updateYouTubeSearchQuery,
                                            onYouTubeSearchSubmit = { viewModel.searchYouTubeVideos() },
                                            onYouTubeSearchClear = viewModel::clearYouTubeSearch,
                                            onOpenYouTubeVideo = viewModel::openYouTubeVideo,
                                            onLoadMoreVideos = { viewModel.loadMoreFeedVideos() },
                                            onSelectHomeCategory = viewModel::selectHomeFeedCategory,
                                            onRetryFeed = viewModel::retryFeedLoad,
                                            onRetryLoadMoreFeed = { viewModel.loadMoreFeedVideos(forceRetry = true) },
                                            onSubmitAdForReview = { name, mobile, company, adType, message, mediaSummary ->
                                                viewModel.submitAdContentForReview(
                                                    submitterName = name,
                                                    contactNumber = mobile,
                                                    companyName = company,
                                                    adType = adType,
                                                    messageText = message,
                                                    mediaSummary = mediaSummary,
                                                )
                                            },
                                            onSubmitAdPaymentUtr = { subId, company, plan, utr ->
                                                viewModel.submitAdPaymentUtr(
                                                    submissionId = subId,
                                                    companyName = company,
                                                    planLabel = plan,
                                                    utrNumber = utr,
                                                )
                                            },
                                            listState = homeListState,
                                        )

                                        MainTab.VIDEOS -> VideosScreen(
                                            uiState = uiState,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectCategory,
                                            onWatchVideo = watchVideoWithInterstitial,
                                            onToggleLikeVideo = viewModel::toggleLikeVideo,
                                            onToggleSubscribeChannel = viewModel::toggleSubscribeChannel,
                                            onShareVideo = { video ->
                                                ShareAndInstallHelper.shareVideo(
                                                    context = context,
                                                    videoTitle = video.title,
                                                    videoUrl = video.videoUrl,
                                                    referralCode = uiState.referralCode,
                                                )
                                            },
                                            onShareVideoToPlatform = { video, platform ->
                                                val ok = PromoMediaGenerator.shareVideoToPlatform(
                                                    context = context,
                                                    platform = platform,
                                                    videoTitle = video.title,
                                                    videoUrl = video.videoUrl,
                                                    referralCode = uiState.referralCode,
                                                )
                                                if (ok) {
                                                    viewModel.onAppSharedReward(platform.label)
                                                    if (platform == SocialPlatform.INSTAGRAM || platform == SocialPlatform.YOUTUBE) {
                                                        viewModel.showInfoToast("Video + App Link copy ho gaya! ${platform.label} pe paste karein.")
                                                    }
                                                } else {
                                                    viewModel.showInfoToast("${platform.label} open nahi hua — dobara koshish karein.")
                                                }
                                            },
                                            onOpenComments = viewModel::openCommentsForVideo,
                                            onWatchCompanyAd = viewModel::launchCompanyAdManually,
                                            onWatchRewardedAd = watchRewardedAd,
                                            onOpenCompanyAdPage = { showCompanyAdPage = true },
                                            onOpenSubmitVideoPage = { showSubmitVideoPage = true },
                                            onYouTubeSearchQueryChange = viewModel::updateYouTubeSearchQuery,
                                            onYouTubeSearchSubmit = { viewModel.searchYouTubeVideos() },
                                            onYouTubeSearchClear = viewModel::clearYouTubeSearch,
                                            onOpenYouTubeVideo = viewModel::openYouTubeVideo,
                                        )

                                        MainTab.WALLET -> WalletScreen(
                                            uiState = uiState,
                                            onUserWithdrawUpi = { upi ->
                                                requireSignInThenRun {
                                                    viewModel.submitUserUpiWithdrawal(upi)
                                                }
                                            },
                                            loggedInAccountLabel = formatLoggedInAccountLabel(currentUser),
                                            onSignOutClick = {
                                                if (currentUser != null) {
                                                    signOutUser(
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onBeforeSignOut = { serverRepo?.updateUserPresence(false) },
                                                    ) { currentUser = null }
                                                } else {
                                                    showLoginPromptForWithdrawal = true
                                                }
                                            },
                                        )

                                        else -> HomeScreen(
                                            uiState = uiState,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onWatchCompanyAd = viewModel::launchCompanyAdManually,
                                            onWatchRewardedAd = watchRewardedAd,
                                            onShareAllApps = {
                                                val ok = ShareAndInstallHelper.shareToAllApps(context, uiState.referralCode)
                                                if (ok) viewModel.onAppSharedReward("Social Share")
                                            },
                                            onWatchVideo = watchVideoWithInterstitial,
                                            onToggleLikeVideo = viewModel::toggleLikeVideo,
                                            onToggleSubscribeChannel = viewModel::toggleSubscribeChannel,
                                            onShareVideo = { video ->
                                                ShareAndInstallHelper.shareVideo(
                                                    context = context,
                                                    videoTitle = video.title,
                                                    videoUrl = video.videoUrl,
                                                    referralCode = uiState.referralCode,
                                                )
                                            },
                                            onShowMessage = viewModel::showInfoToast,
                                            onSharedPromoReward = { channel -> viewModel.onAppSharedReward(channel) },
                                            onOpenComments = viewModel::openCommentsForVideo,
                                            onYouTubeSearchQueryChange = viewModel::updateYouTubeSearchQuery,
                                            onYouTubeSearchSubmit = { viewModel.searchYouTubeVideos() },
                                            onYouTubeSearchClear = viewModel::clearYouTubeSearch,
                                            onOpenYouTubeVideo = viewModel::openYouTubeVideo,
                                            onLoadMoreVideos = viewModel::loadMoreFeedVideos,
                                            onSubmitAdForReview = { name, mobile, company, adType, message, mediaSummary ->
                                                viewModel.submitAdContentForReview(
                                                    submitterName = name,
                                                    contactNumber = mobile,
                                                    companyName = company,
                                                    adType = adType,
                                                    messageText = message,
                                                    mediaSummary = mediaSummary,
                                                )
                                            },
                                            onSubmitAdPaymentUtr = { subId, company, plan, utr ->
                                                viewModel.submitAdPaymentUtr(
                                                    submissionId = subId,
                                                    companyName = company,
                                                    planLabel = plan,
                                                    utrNumber = utr,
                                                )
                                            },
                                            listState = homeListState,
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
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 12.dp),
    )
    }

    if (uiState.isAppEnabled && uiState.showInstallDialog) {
        InstallGuideDialog(
            referralLink = ShareAndInstallHelper.buildReferralLink(uiState.referralCode),
            onAddToHomeScreen = {
                val msg = ShareAndInstallHelper.requestAddToHomeScreen(context)
                viewModel.showInfoToast(msg)
            },
            onSharePdfGuide = {
                val ok = ShareAndInstallHelper.generateAndShareInstallPdf(context, uiState.referralCode)
                if (ok) viewModel.onAppSharedReward("PDF Guide")
                else viewModel.showInfoToast("PDF banane me dikkat aayi.")
            },
            onSharePhotoGuide = {
                val ok = ShareAndInstallHelper.generateAndShareInstallPhoto(context, uiState.referralCode)
                if (ok) viewModel.onAppSharedReward("Photo Guide")
                else viewModel.showInfoToast("Photo banane me dikkat aayi.")
            },
            onDismiss = viewModel::closeInstallDialog,
        )
    }

    val isAppInteractive = uiState.isAppEnabled && !uiState.isUpdateRequired

    val activeVideo = uiState.activeVideo
    if (isAppInteractive && activeVideo != null && !uiState.showAutoCompanyAd && !showLoginPromptForWithdrawal) {
        VideoPlayerDialog(
            video = activeVideo,
            coinsBlockedBySecurity = uiState.coinsBlockedBySecurity,
            securityBlockMessage = uiState.securityBlockMessage,
            onClaimReward = viewModel::completeActiveVideoReward,
            onDismiss = viewModel::closePlayer,
        )
    }

    val commentVideo = uiState.activeCommentVideo
    if (isAppInteractive && commentVideo != null) {
        VideoCommentsDialog(
            video = commentVideo,
            comments = uiState.videoComments[commentVideo.id].orEmpty(),
            onPostComment = { text ->
                requireSignInThenRun { viewModel.submitComment(commentVideo, text) }
            },
            onDismiss = viewModel::closeCommentsDialog,
        )
    }

    if (isAppInteractive && showSettingsDialog) {
        SettingsDialog(
            accountLabel = formatLoggedInAccountLabel(currentUser),
            isVerifiedOwner = isVerifiedOwner,
            onOpenOwnerControl = {
                showSettingsDialog = false
                showOwnerAdminScreen = true
            },
            onDismiss = { showSettingsDialog = false },
        )
    }

    if (showOwnerPinDialog) {
        OwnerPinDialog(
            onPinMatched = {
                showOwnerPinDialog = false
                viewModel.clearOwnerPanelFeedback()
                showOwnerControlDialog = true
            },
            onDismiss = {
                showOwnerPinDialog = false
            },
        )
    }

    if (showOwnerControlDialog) {
        OwnerControlPanelDialog(
            isAppEnabled = uiState.isAppEnabled,
            isUpdating = uiState.isUpdatingAppEnabled,
            feedbackMessage = uiState.ownerPanelFeedback,
            onToggleAppEnabled = viewModel::setGlobalAppEnabled,
            minRequiredVersionCode = uiState.minRequiredVersionCode,
            onRequireMinVersionCode = viewModel::setRequiredMinVersionCode,
            onDismiss = {
                viewModel.clearOwnerPanelFeedback()
                showOwnerControlDialog = false
            },
        )
    }

    val latestTagForPopup = availableUpdateTag
    if (isAppInteractive && latestTagForPopup != null && !updatePopupDismissed) {
        AlertDialog(
            onDismissRequest = { updatePopupDismissed = true },
            containerColor = Color(0xFF141414),
            titleContentColor = GoldHighlight,
            textContentColor = Color(0xFFE5E7EB),
            modifier = Modifier.testTag("auto_update_dialog"),
            title = {
                Text(
                    text = stringResource(R.string.auto_update_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.auto_update_dialog_message, latestTagForPopup),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!AppUpdateChecker.openUpdateWebsite(context)) {
                            viewModel.showInfoToast("Update website kholne ke liye browser install karein.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier.testTag("auto_update_now_button"),
                ) {
                    Text(
                        text = stringResource(R.string.auto_update_dialog_confirm),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { updatePopupDismissed = true },
                    modifier = Modifier.testTag("auto_update_later_button"),
                ) {
                    Text(
                        text = stringResource(R.string.auto_update_dialog_later),
                        color = Color(0xFFD1D5DB),
                    )
                }
            },
        )
    }
}
