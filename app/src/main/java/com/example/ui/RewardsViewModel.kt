package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceBindResult
import com.example.data.LocalRewardsStorage
import com.example.data.SecurityCheckResult
import com.example.data.ServerRewardsRepository
import com.example.data.ServerUserPresenceDoc
import com.example.data.YouTubeSearchRepository
import com.example.data.YouTubeSearchResponse
import com.example.data.computeSha256Hash
import com.example.model.AdPlacement
import com.example.model.AdSubmissionItem
import com.example.model.AdminPayoutSettings
import com.example.model.AdminState
import com.example.model.AdminWithdrawalRecord
import com.example.model.DUPLICATE_PAN_ERROR
import com.example.model.HomeFeedCategory
import com.example.model.MainTab
import com.example.model.ManagedUserRecord
import com.example.model.RewardTransaction
import com.example.model.RevenueSplitCalculator
import com.example.model.RewardsUiState
import com.example.model.TransactionType
import com.example.model.UserWithdrawalRecord
import com.example.model.VideoCategory
import com.example.model.VideoComment
import com.example.model.VideoItem
import com.example.model.VideoSubmissionItem
import com.example.model.WithdrawalStatus
import com.example.model.YouTubeSearchUiState
import com.example.model.YouTubeVideoResult
import com.example.model.YouTubeWatchCoinPolicy
import com.example.model.doHolderNamesMatch
import com.example.model.isPlausibleRealUtr
import com.example.model.isValidHolderName
import com.example.model.isValidPanNumber
import com.example.model.maskPanNumber
import com.example.model.maskUpiId
import com.example.model.normalizeHolderName
import com.example.model.normalizePanNumber
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RewardsViewModel(
    private val storage: LocalRewardsStorage? = null,
    private val serverRepo: ServerRewardsRepository? = null,
    private val deviceHash: String = "",
    private val securityInspector: () -> SecurityCheckResult = { SecurityCheckResult() },
    private val youtubeSearchRepo: YouTubeSearchRepository = YouTubeSearchRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<RewardsUiState> = _uiState.asStateFlow()

    private var serverBound = false
    private var serverStreamsJob: Job? = null
    private var youtubeSearchJob: Job? = null
    private var feedLoadJob: Job? = null
    private var defaultFeedQueryIndex = 0
    private var liveFeedLoadedOnce = false
    private val curatedFeedQueries = listOf(
        HomeFeedCategory.ALL.searchQuery,
        "hindi comedy show",
        "new hindi songs",
        "hindi news live",
        "cricket highlights",
        "hindi full movies",
    )
    private val rewardedClaimLock = Any()
    private var activeRewardedAdToken: String? = null
    private val ownerSettlementLock = Mutex()
    private var ytGrossCounter: Int = storage?.loadYtGrossCoinsCounter() ?: 0
    private var activeYtVideoId: String? = null
    private var activeYtSessionUserCoins: Int = 0
    private var activeYtSessionOwnerCoins: Int = 0
    private var latestPresenceEntries: List<ServerUserPresenceDoc> = emptyList()
    private var adminSyncedTotalUsers: Long = 0L

    init {
        refreshSecurityCheck()
        startCooldownTicker()
        observePublicRealCatalogs()
    }

    private fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))

    private fun safeCurrentUser(): FirebaseUser? =
        runCatching { Firebase.auth.currentUser }.getOrNull()

    private fun observePublicRealCatalogs() {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            repo.observeRealVideos().collect { realVideos ->
                _uiState.update { state ->
                    val mergedAll = realVideos.map { v -> v.copy(isWatched = state.watchedVideoIds.contains(v.id)) }
                    val activeReal = mergedAll.filter { it.active }
                    state.copy(
                        videos = activeReal,
                        adminState = state.adminState.copy(allVideosForAdmin = mergedAll),
                    )
                }
            }
        }
        viewModelScope.launch {
            repo.observeCompanyAds().collect { realAds ->
                _uiState.update { it.copy(companyAds = realAds) }
            }
        }
        viewModelScope.launch {
            repo.observePublicStats().collect { (videoViews, adViews) ->
                _uiState.update { state ->
                    state.copy(
                        totalAppVideoViews = maxOf(state.totalAppVideoViews, videoViews),
                        totalAppAdViews = maxOf(state.totalAppAdViews, adViews),
                    )
                }
            }
        }
        viewModelScope.launch {
            repo.observeAppSettings().collect { settings ->
                storage?.saveAppEnabled(settings.appEnabled)
                storage?.saveMinVersionCode(settings.minVersionCode)
                _uiState.update {
                    it.copy(
                        isAppEnabled = settings.appEnabled,
                        minRequiredVersionCode = settings.minVersionCode,
                    )
                }
            }
        }
    }

    private fun startCooldownTicker() {
        viewModelScope.launch {
            var lastDate = todayDateKey()
            while (true) {
                val now = System.currentTimeMillis()
                val cur = _uiState.value
                val currentDate = todayDateKey(now)
                val dateChanged = currentDate != lastDate
                if (dateChanged) {
                    lastDate = currentDate
                    storage?.loadRewardedAdsWatchedToday(currentDate)
                }

                val rewardedUntilMs = cur.rewardedCooldownUntilEpochMs
                val rewardedRemSec = if (rewardedUntilMs > now) {
                    ((rewardedUntilMs - now + 999L) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }

                if (rewardedRemSec != cur.rewardedCooldownRemainingSec || dateChanged) {
                    _uiState.update { state ->
                        state.copy(
                            cooldownRemainingSec = 0L,
                            cooldownUntilEpochMs = 0L,
                            rewardedCooldownRemainingSec = rewardedRemSec,
                            rewardedCooldownUntilEpochMs = if (rewardedRemSec == 0L) 0L else state.rewardedCooldownUntilEpochMs,
                            rewardedAdsWatchedToday = if (dateChanged) 0 else state.rewardedAdsWatchedToday,
                        )
                    }
                    if (rewardedRemSec == 0L && rewardedUntilMs > 0L) {
                        storage?.saveRewardedCooldownUntil(0L)
                    }
                }
                recalculateLiveUserCounts(now)
                delay(1000L)
            }
        }
    }

    private fun recalculateLiveUserCounts(nowMs: Long = System.currentTimeMillis()) {
        val online = latestPresenceEntries.count { doc ->
            val ageMs = nowMs - doc.lastSeenMs
            doc.online && ageMs in -60_000L..ServerRewardsRepository.ONLINE_WINDOW_MS
        }.toLong()
        val total = maxOf(adminSyncedTotalUsers, latestPresenceEntries.size.toLong())
        _uiState.update { state ->
            if (state.totalUsersCount == total && state.onlineUsersCount == online) {
                state
            } else {
                state.copy(
                    totalUsersCount = total,
                    onlineUsersCount = online,
                )
            }
        }
    }

    fun updateUserPresence(online: Boolean) {
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) return
        viewModelScope.launch {
            repo.updateUserPresence(online)
        }
    }

    fun setOnlineStatus(online: Boolean) {
        _uiState.update { state ->
            if (state.isOnline == online) state else state.copy(isOnline = online)
        }
    }

    fun refreshSecurityCheck(): SecurityCheckResult {
        val result = securityInspector()
        _uiState.update { state ->
            state.copy(
                isVpnDetected = result.isVpnDetected,
                isFakeDeviceDetected = result.isFakeDeviceDetected,
                securityBlockMessage = result.reason,
            )
        }
        return result
    }

    private fun buildInitialState(): RewardsUiState {
        val base = RewardsUiState()
        val s = storage ?: return base
        s.migrateToRealModeIfNeeded()

        val loadedOpens = s.loadAdminOpens(0) + 1
        val loadedAds = s.loadAdminAds(0)
        val loadedTodayAdmob = s.loadTodayAdmobEarning()
        val loadedTodayCompany = s.loadTodayCompanyAdEarning()
        val loadedCompGross = s.loadCompanyAdGross()
        val loadedCompMalik70 = s.loadCompanyAdMalik70()
        val loadedCompCust30 = s.loadCompanyAdCustomer30()
        val loadedVidGross = s.loadVideoGross()
        val loadedVidMalik70 = s.loadVideoMalik70()
        val loadedVidCust30 = s.loadVideoCustomer30()
        val loadedTodayEarn = maxOf(s.loadAdminTodayEarning(0), loadedTodayAdmob + loadedTodayCompany + loadedVidMalik70)
        val loadedTotalEarn = maxOf(s.loadAdminTotalEarning(0), loadedTodayEarn, loadedCompMalik70 + loadedVidMalik70)
        val loadedAvailable = maxOf(s.loadAdminAvailable(0), loadedTotalEarn)
        val loadedBannerId = s.loadAdMobBannerId()
        val loadedInterstitialId = s.loadAdMobInterstitialId()
        val loadedRewardedId = s.loadAdMobRewardedId()
        val loadedLocalVideoViews = s.loadLocalVideoViews()
        val loadedLocalAdViews = s.loadLocalAdViews()
        val loadedPayout = s.loadPayoutSettings()
        val loadedAdminWd = s.loadAdminWithdrawals(emptyList())
        val loadedUserCoins = if (serverRepo == null) 0 else 0
        val loadedUserUpi = ""
        val loadedUserTx = emptyList<RewardTransaction>()
        val loadedUserWd = emptyList<UserWithdrawalRecord>()
        val loadedOwnerQueue = s.loadOwnerApprovalQueue()
        val now = System.currentTimeMillis()
        s.saveCooldownUntil(0L)
        val validCooldown = 0L
        val remSec = 0L
        val recentCount = 0
        val loadedRefCode = s.getOrCreateReferralCode()
        val loadedPendingRef = s.loadPendingReferrerCode()
        val loadedRefSelfClaimed = s.isReferralRewardClaimedForSelf()
        val loadedShareCount = s.loadShareCount()
        val loadedRefCompleted = s.loadReferralsCompleted()
        val loadedLiked = s.loadLikedVideoIds()
        val loadedSubscribed = s.loadSubscribedChannels()
        val loadedWatched = s.loadWatchedVideoIds()
        val loadedAppEnabled = s.loadAppEnabled(true)
        val loadedMinVersionCode = s.loadMinVersionCode(1)
        val todayDate = todayDateKey(now)
        val loadedRewardedToday = s.loadRewardedAdsWatchedToday(todayDate)
        val loadedRewardedCooldownUntil = s.loadRewardedCooldownUntil()
        val validRewardedCooldown = if (loadedRewardedCooldownUntil > now) loadedRewardedCooldownUntil else 0L
        val rewardedRemSec = if (validRewardedCooldown > now) {
            ((validRewardedCooldown - now + 999L) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }
        s.clearDualAccountBlock()

        s.saveAdminStats(loadedOpens, loadedAds, loadedTodayEarn, loadedTotalEarn, loadedAvailable)

        return base.copy(
            isAppEnabled = loadedAppEnabled,
            minRequiredVersionCode = loadedMinVersionCode,
            isAccountBlocked = false,
            blockReason = "",
            userCoins = loadedUserCoins,
            userUpiId = loadedUserUpi,
            userWithdrawals = loadedUserWd,
            transactions = loadedUserTx,
            videosWatchedCount = 0,
            adsWatchedCount = 0,
            rewardedAdsWatchedToday = loadedRewardedToday,
            rewardedCooldownUntilEpochMs = validRewardedCooldown,
            rewardedCooldownRemainingSec = rewardedRemSec,
            totalAppVideoViews = loadedLocalVideoViews.toLong(),
            totalAppAdViews = loadedLocalAdViews.toLong(),
            cooldownUntilEpochMs = validCooldown,
            cooldownRemainingSec = remSec,
            recentVideosInLastMinute = recentCount,
            referralCode = loadedRefCode,
            pendingReferrerCode = loadedPendingRef,
            referralRewardClaimedForSelf = loadedRefSelfClaimed,
            shareCount = loadedShareCount,
            referralsCompletedCount = loadedRefCompleted,
            watchedVideoIds = loadedWatched,
            likedVideoIds = loadedLiked,
            subscribedChannels = loadedSubscribed,
            videos = base.videos.map { v -> v.copy(isWatched = loadedWatched.contains(v.id)) },
            admobBannerId = loadedBannerId,
            admobInterstitialId = loadedInterstitialId,
            admobRewardedId = loadedRewardedId,
            tasks = base.tasks.map { task ->
                if (task.id == "task_goal_1000") {
                    task.copy(currentProgress = loadedUserCoins.coerceAtMost(task.targetProgress))
                } else {
                    task
                }
            },
            adminState = AdminState(
                hasPinConfigured = s.hasAdminPin(),
                isUnlocked = false,
                todayAppOpens = loadedOpens,
                todayAdsWatched = loadedAds,
                todayAdmobEarningRupees = loadedTodayAdmob,
                todayCompanyAdEarningRupees = loadedTodayCompany,
                companyAdGrossRupees = loadedCompGross,
                companyAdMalik70Rupees = loadedCompMalik70,
                companyAdCustomer30Rupees = loadedCompCust30,
                videoGrossRupees = loadedVidGross,
                videoMalik70Rupees = loadedVidMalik70,
                videoCustomer30Rupees = loadedVidCust30,
                todayEarningRupees = loadedTodayEarn,
                totalEarningRupees = loadedTotalEarn,
                availableBalanceRupees = loadedAvailable,
                payoutSettings = loadedPayout,
                withdrawalHistory = loadedAdminWd,
                pendingUserRequests = loadedOwnerQueue,
            ),
        )
    }

    fun updateAdMobIds(
        bannerId: String,
        interstitialId: String,
        rewardedId: String = _uiState.value.admobRewardedId,
    ) {
        val cleanBanner = bannerId.trim().ifBlank { "ca-app-pub-4921129563955917/2372802760" }
        val cleanInterstitial = interstitialId.trim().ifBlank { "ca-app-pub-4921129563955917/4839799954" }
        val cleanRewarded = rewardedId.trim().ifBlank { "ca-app-pub-4921129563955917/2488134639" }
        storage?.saveAdMobIds(cleanBanner, cleanInterstitial, cleanRewarded)
        _uiState.update { state ->
            state.copy(
                admobBannerId = cleanBanner,
                admobInterstitialId = cleanInterstitial,
                admobRewardedId = cleanRewarded,
                toastMessage = "AdMob IDs save ho gayi! (Banner, Interstitial & Rewarded)",
            )
        }
    }

    fun resetSessionOnSignOut() {
        serverStreamsJob?.cancel()
        serverStreamsJob = null
        serverBound = false
        latestPresenceEntries = emptyList()
        adminSyncedTotalUsers = 0L
        storage?.clearDualAccountBlock()
        _uiState.update { state ->
            state.copy(
                isAuthReady = false,
                isServerSyncInProgress = false,
                serverSyncError = null,
                serverSyncStatus = "Login Required",
                deviceLockedToOtherAccount = false,
                isAccountBlocked = false,
                blockReason = "",
                userCoins = 0,
                userUpiId = "",
                videosWatchedCount = 0,
                adsWatchedCount = 0,
                totalUsersCount = 0L,
                onlineUsersCount = 0L,
                transactions = emptyList(),
                userWithdrawals = emptyList(),
                myAdSubmissions = emptyList(),
                activeVideo = null,
                pendingVideoAfterAd = null,
                showAutoCompanyAd = false,
                adminState = state.adminState.copy(
                    isUnlocked = false,
                    pinError = null,
                    withdrawalSuccessBanner = null,
                ),
            )
        }
    }

    fun onLoginCompletedOpenHome() {
        _uiState.update { state ->
            state.copy(
                showSplash = false,
                showAutoCompanyAd = false,
                selectedTab = MainTab.HOME,
                deviceLockedToOtherAccount = false,
                isAccountBlocked = false,
                blockReason = "",
            )
        }
    }

    fun retryServerSync() {
        serverBound = false
        _uiState.update {
            it.copy(
                isAuthReady = false,
                isServerSyncInProgress = true,
                serverSyncError = null,
                serverSyncStatus = "Server Se Jud Raha Hai…",
            )
        }
        onAuthenticatedSessionStarted(forceRetry = true)
    }

    /**
     * Called after Verified Account Google Sign-In. Strictly binds and syncs the user's
     * profile, coins, and wallet from the server. Never silently falls back to local mode.
     */
    fun onAuthenticatedSessionStarted(forceRetry: Boolean = false) {
        if (serverBound && !forceRetry) return
        val uid = safeCurrentUser()?.uid.orEmpty()
        if (uid.isBlank()) {
            _uiState.update {
                it.copy(
                    isAuthReady = false,
                    isServerSyncInProgress = false,
                    serverSyncStatus = "Login Required",
                    serverSyncError = "Google / Email account se login nahi hua hai. Kripya pehle login karein.",
                )
            }
            return
        }
        val repo = serverRepo ?: run {
            serverBound = false
            _uiState.update {
                it.copy(
                    isAuthReady = false,
                    isServerSyncInProgress = false,
                    deviceLockedToOtherAccount = false,
                    isAccountBlocked = false,
                    showAutoCompanyAd = false,
                    serverSyncStatus = "Server Config Missing",
                    serverSyncError = "Server configuration nahi mili (Firebase config missing). Sahi config ke sath app build karein.",
                    toastMessage = "Server config missing hai — local mode band kar diya gaya hai.",
                )
            }
            return
        }
        if (deviceHash.isBlank()) {
            serverBound = false
            _uiState.update {
                it.copy(
                    isAuthReady = false,
                    isServerSyncInProgress = false,
                    serverSyncStatus = "Device Error",
                    serverSyncError = "Device ID verify nahi ho paya. App band karke dobara kholein.",
                )
            }
            return
        }

        serverBound = true
        storage?.clearDualAccountBlock()
        loadDefaultFeedIfNeeded()
        _uiState.update {
            it.copy(
                isAuthReady = false,
                isServerSyncInProgress = true,
                serverSyncError = null,
                serverSyncStatus = "Server Se Jud Raha Hai…",
            )
        }

        serverStreamsJob?.cancel()
        serverStreamsJob = viewModelScope.launch {
            when (val result = repo.bindDeviceAndEnsureUser(deviceHash)) {
                is DeviceBindResult.DualAccountBlocked -> {
                    _uiState.update {
                        it.copy(
                            isAuthReady = true,
                            isServerSyncInProgress = false,
                            serverSyncError = null,
                            deviceLockedToOtherAccount = false,
                            isAccountBlocked = false,
                            blockReason = "",
                            showAutoCompanyAd = false,
                            serverSyncStatus = "Server Verified",
                        )
                    }
                }
                is DeviceBindResult.LockedToOtherAccount -> {
                    _uiState.update {
                        it.copy(
                            isAuthReady = true,
                            isServerSyncInProgress = false,
                            serverSyncError = null,
                            deviceLockedToOtherAccount = true,
                            isAccountBlocked = false,
                            blockReason = "",
                            showAutoCompanyAd = false,
                            serverSyncStatus = "Account Locked",
                            toastMessage = "Is account ko lock kar diya gaya hai!",
                        )
                    }
                }
                is DeviceBindResult.Bound -> {
                    val profile = result.profile
                    _uiState.update { state ->
                        state.copy(
                            isAuthReady = true,
                            isServerSyncInProgress = false,
                            serverSyncError = null,
                            deviceLockedToOtherAccount = false,
                            isAccountBlocked = profile.blocked,
                            blockReason = if (profile.blocked) profile.blockReason else "",
                            userCoins = profile.userCoins.toInt(),
                            videosWatchedCount = profile.videosWatchedCount.toInt(),
                            adsWatchedCount = profile.adsWatchedCount.toInt(),
                            userUpiId = profile.userUpiId,
                            showAutoCompanyAd = if (profile.blocked) false else state.showAutoCompanyAd,
                            serverSyncStatus = "Server Verified",
                            tasks = state.tasks.map { task ->
                                if (task.id == "task_goal_1000") {
                                    task.copy(currentProgress = profile.userCoins.toInt().coerceAtMost(task.targetProgress))
                                } else task
                            },
                        )
                    }
                    observeServerStreams(repo, this)
                    grantPendingReferralRewardOnLogin(repo, profile.userCoins.toInt())
                }
                is DeviceBindResult.Error -> {
                    serverBound = false
                    _uiState.update { state ->
                        state.copy(
                            isAuthReady = false,
                            isServerSyncInProgress = false,
                            deviceLockedToOtherAccount = false,
                            isAccountBlocked = false,
                            serverSyncStatus = "Server Sync Error",
                            serverSyncError = result.message,
                            toastMessage = "Server se nahi jud paya: ${result.message}",
                        )
                    }
                }
            }
        }
    }

    private fun observeServerStreams(repo: ServerRewardsRepository, scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch {
            repo.observeUserProfile()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    serverBound = false
                    _uiState.update {
                        it.copy(
                            isAuthReady = false,
                            isServerSyncInProgress = false,
                            serverSyncStatus = "Server Sync Error",
                            serverSyncError = repo.formatServerSyncError(
                                error = error,
                                documentPath = "users/${safeCurrentUser()?.uid.orEmpty()}",
                            ),
                        )
                    }
                }
                .collect { profile ->
                    if (profile == null) return@collect
                    _uiState.update { state ->
                        state.copy(
                            userCoins = profile.userCoins.toInt(),
                            videosWatchedCount = profile.videosWatchedCount.toInt(),
                            adsWatchedCount = profile.adsWatchedCount.toInt(),
                            isAccountBlocked = profile.blocked,
                            blockReason = if (profile.blocked) profile.blockReason else "",
                            userUpiId = profile.userUpiId,
                            serverSyncError = null,
                            serverSyncStatus = "Server Verified",
                            tasks = state.tasks.map { task ->
                                if (task.id == "task_goal_1000") {
                                    task.copy(currentProgress = profile.userCoins.toInt().coerceAtMost(task.targetProgress))
                                } else task
                            },
                        )
                    }
                }
        }

        scope.launch {
            repo.observeWatchedVideoIds()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { watchedIds ->
                    _uiState.update { state ->
                        state.copy(
                            watchedVideoIds = watchedIds,
                            videos = state.videos.map { it.copy(isWatched = watchedIds.contains(it.id)) },
                        )
                    }
                }
        }

        scope.launch {
            repo.observeTransactions()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(toastMessage = "Wallet history server se load nahi hui: ${fsErr?.localizedMessage ?: error.localizedMessage ?: "Network error"}")
                    }
                }
                .collect { txs ->
                    _uiState.update { it.copy(transactions = txs) }
                }
        }

        scope.launch {
            repo.observeMyWithdrawalRequests()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(toastMessage = "Withdrawal list server se load nahi hui: ${fsErr?.localizedMessage ?: error.localizedMessage ?: "Network error"}")
                    }
                }
                .collect { reqs ->
                    _uiState.update { it.copy(userWithdrawals = reqs) }
                }
        }

        scope.launch {
            repo.observeMyAdSubmissions()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { mySubs ->
                    _uiState.update { it.copy(myAdSubmissions = mySubs) }
                }
        }

        scope.launch {
            flushPendingOwnerCoinEvents(repo)
        }

        scope.launch {
            repo.observeUserPresenceEntries()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { entries ->
                    latestPresenceEntries = entries
                    recalculateLiveUserCounts()
                }
        }

        scope.launch {
            repo.observeRegisteredUsersCount()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { exactTotal ->
                    adminSyncedTotalUsers = exactTotal
                    recalculateLiveUserCounts()
                }
        }

        if (repo.isVerifiedOwnerAdmin()) {
            scope.launch {
                repo.syncRegisteredUsersCountForAdmin()
            }
            scope.launch {
                repo.observeUnsettledOwnerCoinEventIds()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { eventIds ->
                        if (eventIds.isNotEmpty()) {
                            ownerSettlementLock.withLock {
                                repo.settleOwnerCoinEvents(eventIds)
                            }
                        }
                    }
            }
            scope.launch {
                repo.observeAllWithdrawalRequestsForAdmin()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { allReqs ->
                        storage?.saveOwnerApprovalQueue(allReqs)
                        _uiState.update { state ->
                            state.copy(adminState = state.adminState.copy(pendingUserRequests = allReqs))
                        }
                    }
            }
            scope.launch {
                repo.observeVideoSubmissionsForAdmin()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { submissions ->
                        _uiState.update { state ->
                            state.copy(adminState = state.adminState.copy(pendingVideoSubmissions = submissions))
                        }
                    }
            }
            scope.launch {
                repo.observeAdSubmissionsForAdmin()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { submissions ->
                        _uiState.update { state ->
                            state.copy(adminState = state.adminState.copy(pendingAdSubmissions = submissions))
                        }
                    }
            }
            scope.launch {
                repo.observeAllUsersForAdmin()
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { users ->
                        _uiState.update { state ->
                            state.copy(adminState = state.adminState.copy(managedUsers = users))
                        }
                    }
            }
        }
    }

    private suspend fun flushPendingOwnerCoinEvents(repo: ServerRewardsRepository) {
        if (safeCurrentUser() == null) return
        val pending = storage?.loadPendingOwnerCoinEvents().orEmpty()
        for (item in pending) {
            val res = repo.recordOwnerRoyaltyCoins(
                ownerCoins = item.ownerCoins,
                userCoins = item.userCoins,
                sourceType = item.sourceType,
                eventId = item.id,
            )
            if (res.isSuccess) {
                storage?.removePendingOwnerCoinEvent(item.id)
            }
        }
    }

    private fun dispatchOwnerCoinSplit(
        ownerCoins: Int,
        userCoins: Int,
        sourceType: String,
    ) {
        if (ownerCoins <= 0) return
        val eventId = UUID.randomUUID().toString().replace("-", "")
        storage?.enqueuePendingOwnerCoinEvent(
            ownerCoins = ownerCoins,
            userCoins = userCoins,
            sourceType = sourceType,
            eventId = eventId,
        )
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) return
        viewModelScope.launch {
            val res = repo.recordOwnerRoyaltyCoins(
                ownerCoins = ownerCoins,
                userCoins = userCoins,
                sourceType = sourceType,
                eventId = eventId,
            )
            if (res.isSuccess) {
                storage?.removePendingOwnerCoinEvent(eventId)
            }
        }
    }

    fun dismissSplash() {
        _uiState.update { state ->
            state.copy(
                showSplash = false,
                showAutoCompanyAd = false,
            )
        }
    }

    fun dismissAutoCompanyAd() {
        _uiState.update { state ->
            state.copy(
                showAutoCompanyAd = false,
                pendingVideoAfterAd = null,
            )
        }
    }

    /**
     * Triggered when an active real Company Ad finishes.
     * If no Company Ad is active, closes cleanly without awarding fake AdMob coins.
     */
    fun onAutoCompanyAdCompleted() {
        val currentState = _uiState.value
        val activeAd = currentState.activeCompanyAd
        if (activeAd == null) {
            _uiState.update { state ->
                val nextVideo = state.pendingVideoAfterAd
                state.copy(
                    showAutoCompanyAd = false,
                    autoAdCompletedOnce = true,
                    pendingVideoAfterAd = null,
                    activeVideo = nextVideo ?: state.activeVideo,
                )
            }
            return
        }

        val sec = refreshSecurityCheck()
        val grossPerAdView = if (activeAd.adminRevenuePerView > 0) {
            activeAd.adminRevenuePerView
        } else {
            RewardsUiState.GROSS_RUPEES_PER_AD_VIEW
        }
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(grossPerAdView)
        val grossCoins = if (sec.isSuspicious || currentState.isAccountBlocked) {
            0
        } else {
            activeAd.rewardCoinsPerView.coerceIn(RewardsUiState.REWARDED_AD_COINS, 250)
        }
        val (ownerCoins, awardCoins) = RevenueSplitCalculator.splitCoins7030(grossCoins)
        val companyIncrementRupees = malik70Rupees
        val ownerRevenueAdded = malik70Rupees

        val repo = serverRepo
        val firebaseUser = safeCurrentUser()
        if (awardCoins > 0 && (repo == null || firebaseUser == null)) {
            _uiState.update { state ->
                val nextVideo = state.pendingVideoAfterAd
                state.copy(
                    showAutoCompanyAd = false,
                    autoAdCompletedOnce = true,
                    pendingVideoAfterAd = null,
                    activeVideo = nextVideo ?: state.activeVideo,
                    toastMessage = "Server se login/connection nahi hai — coin add nahi hua.",
                )
            }
            return
        }

        if (ownerCoins > 0 && repo != null && firebaseUser != null) {
            dispatchOwnerCoinSplit(
                ownerCoins = ownerCoins,
                userCoins = awardCoins,
                sourceType = "AD",
            )
        }

        val closeAdAndContinue: (String?) -> Unit = { msg ->
            _uiState.update { state ->
                val nextVideo = state.pendingVideoAfterAd
                state.copy(
                    showAutoCompanyAd = false,
                    autoAdCompletedOnce = true,
                    pendingVideoAfterAd = null,
                    activeVideo = nextVideo ?: state.activeVideo,
                    toastMessage = msg,
                )
            }
        }

        if (awardCoins <= 0 || repo == null || firebaseUser == null) {
            closeAdAndContinue(sec.reason.ifBlank { "Ad view record ho gaya!" })
            return
        }

        closeAdAndContinue(null)
        viewModelScope.launch {
            repo.incrementPublicStats(addVideoView = false, addAdView = true)
            val adIdKey = activeAd.id.ifBlank { "company" }
            val result = repo.claimUniqueVideoReward(
                videoId = "ad_${adIdKey}_${System.currentTimeMillis() / 86_400_000L}",
                title = activeAd.companyName,
                coins = awardCoins,
                isAd = true,
                currentCoins = currentState.userCoins,
                currentVideosWatched = currentState.videosWatchedCount,
                currentAdsWatched = currentState.adsWatchedCount,
            )
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        val newAds = state.adminState.todayAdsWatched + 1
                        val newTodayCompany = state.adminState.todayCompanyAdEarningRupees + companyIncrementRupees
                        val newCompGross = state.adminState.companyAdGrossRupees + grossPerAdView
                        val newCompMalik70 = state.adminState.companyAdMalik70Rupees + malik70Rupees
                        val newCompCust30 = state.adminState.companyAdCustomer30Rupees + customer30Rupees
                        val newTodayEarn = state.adminState.todayEarningRupees + ownerRevenueAdded
                        val newTotalEarn = state.adminState.totalEarningRupees + ownerRevenueAdded
                        val newAvailable = state.adminState.availableBalanceRupees + ownerRevenueAdded

                        state.copy(
                            totalAppAdViews = state.totalAppAdViews + 1,
                            tasks = state.tasks.map { task ->
                                if (task.id == "task_watch_real_ad") {
                                    task.copy(currentProgress = (task.currentProgress + 1).coerceAtMost(task.targetProgress))
                                } else task
                            },
                            adminState = state.adminState.copy(
                                todayAdsWatched = newAds,
                                todayCompanyAdEarningRupees = newTodayCompany,
                                companyAdGrossRupees = newCompGross,
                                companyAdMalik70Rupees = newCompMalik70,
                                companyAdCustomer30Rupees = newCompCust30,
                                todayEarningRupees = newTodayEarn,
                                totalEarningRupees = newTotalEarn,
                                availableBalanceRupees = newAvailable,
                            ),
                            toastMessage = "Company Ad bonus server par save hua: +$awardCoins Coins!",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            toastMessage = "Coin server par save nahi hua: ${err.localizedMessage ?: "Server error"}",
                        )
                    }
                },
            )
        }
    }

    /**
     * Enforces 30-second cooldown and single-flight guard before opening Rewarded Ad.
     * No daily limit — user can watch unlimited rewarded ads.
     * Returns a single-use session token when allowed, or null (with clear Hindi toast) when blocked.
     */
    fun beginRewardedAdSession(nowMs: Long = System.currentTimeMillis()): String? {
        synchronized(rewardedClaimLock) {
            val state = _uiState.value
            if (state.isAccountBlocked) {
                _uiState.update { it.copy(toastMessage = "Account block hai — reward band hai.") }
                return null
            }
            val todayDate = todayDateKey(nowMs)
            val watchedToday = storage?.loadRewardedAdsWatchedToday(todayDate)
                ?: state.rewardedAdsWatchedToday
            val cooldownUntil = state.rewardedCooldownUntilEpochMs
            if (cooldownUntil > nowMs) {
                val remSec = ((cooldownUntil - nowMs + 999L) / 1000L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        rewardedCooldownRemainingSec = remSec,
                        toastMessage = "Agla ad $remSec second baad khulega",
                    )
                }
                return null
            }
            if (state.isRewardedAdInProgress && activeRewardedAdToken != null) {
                return null
            }
            val token = UUID.randomUUID().toString()
            activeRewardedAdToken = token
            _uiState.update {
                it.copy(
                    rewardedAdsWatchedToday = watchedToday,
                    isRewardedAdInProgress = true,
                )
            }
            return token
        }
    }

    /**
     * Credited strictly from Google Mobile Ads SDK `onUserEarnedReward` callback
     * only after the user watches the complete RewardedAd.
     * Rules enforced: unlimited ads/day, +20 coins once per ad, 30s cooldown, history entry saved.
     */
    fun onRewardedAdEarnedReward(
        sessionToken: String? = null,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val todayDate = todayDateKey(nowMs)
        val stateBefore: RewardsUiState
        val currentTodayCount: Int
        synchronized(rewardedClaimLock) {
            stateBefore = _uiState.value
            if (sessionToken != null && activeRewardedAdToken != sessionToken) {
                return
            }
            currentTodayCount = storage?.loadRewardedAdsWatchedToday(todayDate)
                ?: stateBefore.rewardedAdsWatchedToday
            if (stateBefore.rewardedCooldownUntilEpochMs > nowMs) {
                activeRewardedAdToken = null
                val remSec = ((stateBefore.rewardedCooldownUntilEpochMs - nowMs + 999L) / 1000L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isRewardedAdInProgress = false,
                        rewardedCooldownRemainingSec = remSec,
                        toastMessage = "Agla ad $remSec second baad khulega",
                    )
                }
                return
            }
            activeRewardedAdToken = null
        }

        val sec = refreshSecurityCheck()
        val grossPerAdView = RewardsUiState.GROSS_RUPEES_PER_AD_VIEW
        val (malik70Rupees, _) = RevenueSplitCalculator.split7030(grossPerAdView)
        val grossCoins = if (sec.isSuspicious || stateBefore.isAccountBlocked) {
            0
        } else {
            RewardsUiState.REWARDED_AD_COINS
        }
        val (ownerCoins, awardCoins) = RevenueSplitCalculator.splitCoins7030(grossCoins)
        val earnedAny = grossCoins > 0
        val newTodayCount = if (earnedAny) currentTodayCount + 1 else currentTodayCount
        val newCooldownUntil = if (earnedAny) {
            nowMs + RewardsUiState.REWARDED_AD_COOLDOWN_MS
        } else {
            stateBefore.rewardedCooldownUntilEpochMs
        }
        val newCooldownRemSec = if (earnedAny) {
            RewardsUiState.REWARDED_AD_COOLDOWN_MS / 1000L
        } else {
            stateBefore.rewardedCooldownRemainingSec
        }

        val repo = serverRepo
        val firebaseUser = safeCurrentUser()
        if (awardCoins <= 0) {
            _uiState.update {
                it.copy(
                    isRewardedAdInProgress = false,
                    toastMessage = sec.reason.ifBlank { "Account block hai — reward band hai." },
                )
            }
            return
        }
        if (repo == null || firebaseUser == null) {
            _uiState.update {
                it.copy(
                    isRewardedAdInProgress = false,
                    toastMessage = "Server se login/connection nahi hai — coin add nahi hua.",
                )
            }
            return
        }

        if (earnedAny) {
            storage?.saveRewardedAdsWatchedToday(todayDate, newTodayCount)
            storage?.saveRewardedCooldownUntil(newCooldownUntil)
        }
        if (ownerCoins > 0) {
            dispatchOwnerCoinSplit(
                ownerCoins = ownerCoins,
                userCoins = awardCoins,
                sourceType = "AD",
            )
        }

        _uiState.update {
            it.copy(
                isRewardedAdInProgress = false,
                rewardedAdsWatchedToday = newTodayCount,
                rewardedCooldownUntilEpochMs = newCooldownUntil,
                rewardedCooldownRemainingSec = newCooldownRemSec,
            )
        }

        viewModelScope.launch {
            repo.incrementPublicStats(addVideoView = false, addAdView = true)
            val result = repo.claimUniqueVideoReward(
                videoId = "rewarded_${todayDate}_${nowMs}_${UUID.randomUUID().toString().take(8)}",
                title = "Rewarded Ad Bonus",
                coins = awardCoins,
                isAd = true,
                currentCoins = stateBefore.userCoins,
                currentVideosWatched = stateBefore.videosWatchedCount,
                currentAdsWatched = stateBefore.adsWatchedCount,
            )
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        val newAds = state.adminState.todayAdsWatched + 1
                        val newTodayAdmob = state.adminState.todayAdmobEarningRupees + malik70Rupees
                        val newTodayEarn = state.adminState.todayEarningRupees + malik70Rupees
                        val newTotalEarn = state.adminState.totalEarningRupees + malik70Rupees
                        val newAvailable = state.adminState.availableBalanceRupees + malik70Rupees

                        state.copy(
                            totalAppAdViews = state.totalAppAdViews + 1,
                            tasks = state.tasks.map { task ->
                                if (task.id == "task_watch_real_ad") {
                                    task.copy(currentProgress = (task.currentProgress + 1).coerceAtMost(task.targetProgress))
                                } else task
                            },
                            adminState = state.adminState.copy(
                                todayAdsWatched = newAds,
                                todayAdmobEarningRupees = newTodayAdmob,
                                todayEarningRupees = newTodayEarn,
                                totalEarningRupees = newTotalEarn,
                                availableBalanceRupees = newAvailable,
                            ),
                            toastMessage = "Reward ad se $awardCoins coin server par save hue!",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            toastMessage = "Coin server par save nahi hua: ${err.localizedMessage ?: "Server error"}",
                        )
                    }
                },
            )
        }
    }

    fun onRewardedAdClosedWithoutReward(sessionToken: String? = null) {
        synchronized(rewardedClaimLock) {
            if (sessionToken != null && activeRewardedAdToken != sessionToken) return
            activeRewardedAdToken = null
        }
        _uiState.update {
            it.copy(
                isRewardedAdInProgress = false,
                toastMessage = "Ad beech me band kar diya — poora ad dekhne par hi coin milenge.",
            )
        }
    }

    fun onRewardedAdUnavailable(sessionToken: String? = null) {
        synchronized(rewardedClaimLock) {
            if (sessionToken != null && activeRewardedAdToken != sessionToken) return
            activeRewardedAdToken = null
        }
        _uiState.update {
            it.copy(
                isRewardedAdInProgress = false,
                toastMessage = RewardsUiState.REWARDED_AD_UNAVAILABLE_MESSAGE,
            )
        }
    }

    fun launchCompanyAdManually() {
        if (_uiState.value.activeCompanyAd != null) {
            _uiState.update { it.copy(showAutoCompanyAd = true) }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectCategory(category: VideoCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateYouTubeSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                youtubeSearchQuery = query,
                youtubeSearchState = if (query.isBlank()) YouTubeSearchUiState.Idle else state.youtubeSearchState,
            )
        }
    }

    fun clearYouTubeSearch() {
        youtubeSearchJob?.cancel()
        youtubeSearchJob = null
        _uiState.update {
            it.copy(
                youtubeSearchQuery = "",
                youtubeSearchState = YouTubeSearchUiState.Idle,
            )
        }
    }

    fun searchYouTubeVideos(queryOverride: String? = null) {
        val rawQuery = (queryOverride ?: _uiState.value.youtubeSearchQuery).trim()
        if (rawQuery.isEmpty()) {
            _uiState.update {
                it.copy(
                    youtubeSearchQuery = "",
                    youtubeSearchState = YouTubeSearchUiState.Error(
                        query = "",
                        message = "Pehle search box me koi video ka naam likho.",
                        canRetry = false,
                    ),
                )
            }
            return
        }

        youtubeSearchJob?.cancel()
        _uiState.update {
            it.copy(
                youtubeSearchQuery = rawQuery,
                youtubeSearchState = YouTubeSearchUiState.Loading(rawQuery),
                loadMoreErrorMessage = null,
            )
        }
        youtubeSearchJob = viewModelScope.launch {
            when (val response = youtubeSearchRepo.searchVideos(rawQuery, maxResults = YouTubeSearchRepository.DEFAULT_MAX_RESULTS)) {
                is YouTubeSearchResponse.Success -> {
                    _uiState.update { state ->
                        val mergedFeed = (response.videos + state.youtubeFeedVideos)
                            .distinctBy { it.videoId }
                        state.copy(
                            youtubeSearchState = if (response.videos.isEmpty()) {
                                YouTubeSearchUiState.Empty(rawQuery)
                            } else {
                                YouTubeSearchUiState.Success(rawQuery, response.videos)
                            },
                            youtubeFeedVideos = if (response.videos.isNotEmpty()) mergedFeed else state.youtubeFeedVideos,
                            youtubeNextPageToken = response.nextPageToken,
                        )
                    }
                }
                is YouTubeSearchResponse.Error -> {
                    _uiState.update {
                        it.copy(
                            youtubeSearchState = YouTubeSearchUiState.Error(
                                query = rawQuery,
                                message = response.message,
                                canRetry = response.canRetry,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun loadDefaultFeedIfNeeded() {
        if (liveFeedLoadedOnce || safeCurrentUser() == null) return
        liveFeedLoadedOnce = true
        fetchCategoryFeed(_uiState.value.selectedHomeFeedCategory)
    }

    fun selectHomeFeedCategory(category: HomeFeedCategory) {
        youtubeSearchJob?.cancel()
        youtubeSearchJob = null
        defaultFeedQueryIndex = 0
        _uiState.update {
            it.copy(
                selectedHomeFeedCategory = category,
                youtubeSearchQuery = "",
                youtubeSearchState = YouTubeSearchUiState.Idle,
                youtubeNextPageToken = "",
                loadMoreErrorMessage = null,
            )
        }
        fetchCategoryFeed(category)
    }

    fun retryFeedLoad() {
        val current = _uiState.value
        val activeSearch = current.youtubeSearchState
        if (activeSearch is YouTubeSearchUiState.Error && activeSearch.query.isNotBlank()) {
            searchYouTubeVideos(activeSearch.query)
            return
        }
        if (current.loadMoreErrorMessage != null) {
            loadMoreFeedVideos(forceRetry = true)
            return
        }
        liveFeedLoadedOnce = true
        fetchCategoryFeed(current.selectedHomeFeedCategory)
    }

    private fun fetchCategoryFeed(category: HomeFeedCategory) {
        if (safeCurrentUser() == null) {
            _uiState.update {
                it.copy(
                    isInitialFeedLoading = false,
                    feedErrorMessage = "Naye YouTube videos dekhne ke liye pehle Google se login karein.",
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isInitialFeedLoading = true,
                feedErrorMessage = null,
                loadMoreErrorMessage = null,
            )
        }
        feedLoadJob?.cancel()
        feedLoadJob = viewModelScope.launch {
            when (
                val response = youtubeSearchRepo.searchVideos(
                    query = category.searchQuery,
                    maxResults = YouTubeSearchRepository.DEFAULT_MAX_RESULTS,
                )
            ) {
                is YouTubeSearchResponse.Success -> {
                    _uiState.update { state ->
                        val nextVideos = if (response.videos.isNotEmpty()) {
                            response.videos.distinctBy { it.videoId }
                        } else {
                            state.youtubeFeedVideos
                        }
                        state.copy(
                            youtubeFeedVideos = nextVideos,
                            youtubeNextPageToken = response.nextPageToken,
                            isInitialFeedLoading = false,
                            feedErrorMessage = if (response.videos.isEmpty()) {
                                "Abhi is category ke naye videos nahi mile. Dobara koshish karo."
                            } else {
                                null
                            },
                        )
                    }
                }
                is YouTubeSearchResponse.Error -> {
                    _uiState.update {
                        it.copy(
                            isInitialFeedLoading = false,
                            feedErrorMessage = response.message,
                        )
                    }
                }
            }
        }
    }

    fun loadMoreFeedVideos(forceRetry: Boolean = false) {
        val current = _uiState.value
        if (current.isLoadingMoreFeed || current.isInitialFeedLoading) return
        if (!forceRetry && current.loadMoreErrorMessage != null) return
        if (safeCurrentUser() == null) return

        val activeSearch = current.youtubeSearchState
        val pageToken = current.youtubeNextPageToken
        val isSearchPagination = activeSearch is YouTubeSearchUiState.Success

        if (isSearchPagination && pageToken.isBlank()) {
            return
        }

        val activeQuery = if (isSearchPagination) {
            (activeSearch as YouTubeSearchUiState.Success).query
        } else if (pageToken.isNotBlank()) {
            if (current.selectedHomeFeedCategory == HomeFeedCategory.ALL && defaultFeedQueryIndex > 0) {
                curatedFeedQueries[defaultFeedQueryIndex % curatedFeedQueries.size]
            } else {
                current.selectedHomeFeedCategory.searchQuery
            }
        } else if (current.selectedHomeFeedCategory == HomeFeedCategory.ALL && current.feedErrorMessage == null) {
            defaultFeedQueryIndex = (defaultFeedQueryIndex + 1) % curatedFeedQueries.size
            curatedFeedQueries[defaultFeedQueryIndex]
        } else {
            return
        }

        _uiState.update { it.copy(isLoadingMoreFeed = true, loadMoreErrorMessage = null) }
        feedLoadJob?.cancel()
        feedLoadJob = viewModelScope.launch {
            when (
                val response = youtubeSearchRepo.searchVideos(
                    query = activeQuery,
                    maxResults = YouTubeSearchRepository.DEFAULT_MAX_RESULTS,
                    pageToken = pageToken,
                )
            ) {
                is YouTubeSearchResponse.Success -> {
                    _uiState.update { state ->
                        val updatedSearchState = if (state.youtubeSearchState is YouTubeSearchUiState.Success) {
                            val mergedSearch = (state.youtubeSearchState.videos + response.videos)
                                .distinctBy { it.videoId }
                            state.youtubeSearchState.copy(videos = mergedSearch)
                        } else {
                            state.youtubeSearchState
                        }
                        val mergedFeed = (state.youtubeFeedVideos + response.videos).distinctBy { it.videoId }
                        state.copy(
                            youtubeSearchState = updatedSearchState,
                            youtubeFeedVideos = mergedFeed,
                            youtubeNextPageToken = response.nextPageToken,
                            isLoadingMoreFeed = false,
                            loadMoreErrorMessage = null,
                        )
                    }
                }
                is YouTubeSearchResponse.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingMoreFeed = false,
                            loadMoreErrorMessage = response.message,
                        )
                    }
                }
            }
        }
    }

    fun openYouTubeVideo(video: YouTubeVideoResult) {
        activeYtVideoId = video.videoId
        activeYtSessionUserCoins = 0
        activeYtSessionOwnerCoins = 0
        _uiState.update { it.copy(activeYouTubeVideo = video) }
    }

    fun closeYouTubePlayer() {
        _uiState.update { it.copy(activeYouTubeVideo = null) }
    }

    /**
     * Videos do not grant coins — coins are awarded exclusively for watching Company/Rewarded Ads.
     */
    fun awardYouTubeWatchCoins(video: YouTubeVideoResult, coinsToAdd: Int) {
        // No-op: coins are strictly reserved for Company Ads / Rewarded Ads.
    }

    /**
     * Records view count and public stats when leaving a YouTube video (0 coins awarded).
     */
    fun finishYouTubeWatchSession(
        video: YouTubeVideoResult,
        watchedSeconds: Int,
        earnedCoins: Int,
    ) {
        activeYtVideoId = null
        activeYtSessionOwnerCoins = 0
        activeYtSessionUserCoins = 0
        if (watchedSeconds <= 0) return

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.incrementPublicStats(addVideoView = true, addAdView = false)
            }
        }

        _uiState.update { state ->
            val newVideosWatched = state.videosWatchedCount + 1
            storage?.saveLocalViewCounts(newVideosWatched, state.adsWatchedCount)
            state.copy(
                videosWatchedCount = newVideosWatched,
                totalAppVideoViews = state.totalAppVideoViews + 1,
            )
        }
    }

    fun canStartVideoNow(): Boolean = true

    fun openVideoAfterInterstitial(video: VideoItem) {
        if (!canStartVideoNow()) return
        refreshSecurityCheck()
        _uiState.update {
            it.copy(
                activeVideo = video,
                autoAdCompletedOnce = true,
            )
        }
    }

    fun startWatchingVideo(video: VideoItem) {
        if (!canStartVideoNow()) return
        refreshSecurityCheck()
        if (_uiState.value.activeCompanyAd != null && !_uiState.value.autoAdCompletedOnce) {
            _uiState.update {
                it.copy(
                    pendingVideoAfterAd = video,
                    showAutoCompanyAd = true,
                )
            }
            return
        }
        _uiState.update { it.copy(activeVideo = video) }
    }

    fun closePlayer() {
        _uiState.update { it.copy(activeVideo = null) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    /**
     * Prevents repeat-watch coin farming on the same video and blocks coins on account block.
     * No video count / speed limit — user can watch unlimited videos.
     */
    fun completeActiveVideoReward() {
        val state = _uiState.value
        val video = state.activeVideo ?: return

        if (state.isAccountBlocked) {
            _uiState.update { it.copy(activeVideo = null, toastMessage = "Account block hai.") }
            return
        }

        val alreadyWatched = state.watchedVideoIds.contains(video.id) ||
            video.isWatched ||
            (storage?.loadWatchedVideoIds()?.contains(video.id) == true)
        if (alreadyWatched) {
            _uiState.update {
                it.copy(
                    activeVideo = null,
                    toastMessage = "Ye video aap pehle hi dekh chuke hain.",
                )
            }
            return
        }

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                if (!video.isSample) {
                    serverRepo?.incrementRealVideoView(video.id)
                }
                serverRepo?.incrementPublicStats(addVideoView = true, addAdView = false)
            }
        }

        _uiState.update { current ->
            val newWatchedIds = current.watchedVideoIds + video.id
            val newVideosWatched = current.videosWatchedCount + 1

            storage?.saveWatchedVideoIds(newWatchedIds)
            storage?.saveLocalViewCounts(newVideosWatched, current.adsWatchedCount)

            current.copy(
                activeVideo = null,
                watchedVideoIds = newWatchedIds,
                videosWatchedCount = newVideosWatched,
                totalAppVideoViews = current.totalAppVideoViews + 1,
                videos = current.videos.map {
                    if (it.id == video.id) it.copy(isWatched = true, viewCount = it.viewCount + 1) else it
                },
                toastMessage = "Video view save ho gaya! Coin sirf Company Ads dekhne par milte hain.",
            )
        }
    }

    fun claimTaskReward(taskId: String) {
        refreshSecurityCheck()
        val state = _uiState.value
        if (state.isAccountBlocked) return
        val task = state.tasks.firstOrNull { it.id == taskId } ?: return
        if (!task.isComplete || task.isClaimed || task.rewardCoins <= 0) return

        val repo = serverRepo
        if (repo == null || safeCurrentUser() == null) {
            _uiState.update {
                it.copy(toastMessage = "Server se login/connection nahi hai — task bonus add nahi hua.")
            }
            return
        }

        viewModelScope.launch {
            val result = repo.claimUniqueVideoReward(
                videoId = "task_${task.id}",
                title = task.title,
                coins = task.rewardCoins,
                isAd = false,
                currentCoins = state.userCoins,
                currentVideosWatched = state.videosWatchedCount,
                currentAdsWatched = state.adsWatchedCount,
                txTypeOverride = "TASK",
            )
            result.fold(
                onSuccess = {
                    _uiState.update { current ->
                        current.copy(
                            tasks = current.tasks.map { item ->
                                if (item.id == taskId) item.copy(isClaimed = true) else item
                            },
                            toastMessage = "Mast! ${task.rewardCoins} Coins task bonus server par save hua!",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(toastMessage = "Task bonus server par save nahi hua: ${err.localizedMessage ?: "Server error"}")
                    }
                },
            )
        }
    }

    // ---------------- User Wallet UPI Withdrawal (PAN + Name Match + Owner Approval) ----------------

    fun submitUserUpiWithdrawal(
        upiId: String,
    ) {
        val cleanUpi = upiId.trim()
        val isUpiHandle = cleanUpi.length >= 4 && cleanUpi.contains("@")
        val digitsOnly = cleanUpi.filter(Char::isDigit)
        val isUpiPhone = digitsOnly.length == 10 && cleanUpi.all { it.isDigit() || it == ' ' || it == '+' || it == '-' }
        if (!isUpiHandle && !isUpiPhone) {
            _uiState.update { it.copy(toastMessage = "Sahi UPI Number (10 digit) ya UPI ID (name@upi) daalein") }
            return
        }

        val state = _uiState.value
        if (state.isSubmittingWithdrawal) return
        if (!state.canUserWithdraw) {
            _uiState.update {
                it.copy(
                    toastMessage = "Kam se kam ${RewardsUiState.USER_MIN_WITHDRAW_COINS} Coin (₹${RewardsUiState.USER_MIN_WITHDRAW_RUPEES}) chahiye",
                )
            }
            return
        }

        val coinsToRedeem = RewardsUiState.USER_MIN_WITHDRAW_COINS
        val rupeesValue = RewardsUiState.USER_MIN_WITHDRAW_RUPEES
        val firebaseUser = safeCurrentUser()

        val repo = serverRepo
        if (repo == null || firebaseUser == null) {
            _uiState.update {
                it.copy(
                    isSubmittingWithdrawal = false,
                    toastMessage = "Server se login/connection nahi hai — bina server ke withdrawal request nahi bhej sakte.",
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingWithdrawal = true) }
            val result = repo.submitUserUpiWithdrawal(
                upiId = cleanUpi,
                coinsToSpend = coinsToRedeem,
                amountRupees = rupeesValue,
            )
            result.fold(
                onSuccess = { serverWd ->
                    _uiState.update { current ->
                        val updatedWd = (listOf(serverWd) + current.userWithdrawals).distinctBy { it.id }
                        val updatedOwnerQueue = (listOf(serverWd) + current.adminState.pendingUserRequests).distinctBy { it.id }
                        storage?.saveOwnerApprovalQueue(updatedOwnerQueue)

                        current.copy(
                            isSubmittingWithdrawal = false,
                            userUpiId = cleanUpi,
                            userWithdrawals = updatedWd,
                            adminState = current.adminState.copy(pendingUserRequests = updatedOwnerQueue),
                            toastMessage = "Withdrawal request server par Owner ke paas approval ke liye bhej di gayi!",
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage.orEmpty()
                    val displayMsg = if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                        "Request server par verify nahi hui — server rules check karein."
                    } else {
                        msg.ifBlank { "Withdrawal request fail hui — dobara check karein." }
                    }
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            toastMessage = displayMsg,
                        )
                    }
                },
            )
        }
    }

    fun approveUserWithdrawalRequest(requestId: String, targetUserId: String) {
        updateWithdrawalApprovalStatus(requestId, targetUserId, approve = true)
    }

    fun rejectUserWithdrawalRequest(requestId: String, targetUserId: String) {
        updateWithdrawalApprovalStatus(requestId, targetUserId, approve = false)
    }

    private fun updateWithdrawalApprovalStatus(
        requestId: String,
        targetUserId: String,
        approve: Boolean,
    ) {
        val newStatus = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
        val repo = serverRepo
        if (repo != null && safeCurrentUser() != null) {
            viewModelScope.launch {
                val result = repo.reviewWithdrawalRequest(requestId, targetUserId, approve)
                result.fold(
                    onSuccess = {
                        applyLocalWithdrawalStatusUpdate(requestId, newStatus, approve)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                toastMessage = err.localizedMessage ?: "Sirf verified Owner approve/reject kar sakta hai.",
                            )
                        }
                    },
                )
            }
            return
        }
        applyLocalWithdrawalStatusUpdate(requestId, newStatus, approve)
    }

    private fun applyLocalWithdrawalStatusUpdate(
        requestId: String,
        newStatus: String,
        approve: Boolean,
    ) {
        _uiState.update { state ->
            val updatedQueue = state.adminState.pendingUserRequests.map { rec ->
                if (rec.id == requestId) rec.copy(status = newStatus) else rec
            }
            val updatedUserWd = state.userWithdrawals.map { rec ->
                if (rec.id == requestId) rec.copy(status = newStatus) else rec
            }
            storage?.saveOwnerApprovalQueue(updatedQueue)
            storage?.saveUserWithdrawals(updatedUserWd)
            state.copy(
                userWithdrawals = updatedUserWd,
                adminState = state.adminState.copy(pendingUserRequests = updatedQueue),
                toastMessage = if (approve) {
                    "Owner ne Approve kiya! Status Paid ho gaya."
                } else {
                    "Request mana kar di gayi (Rejected)."
                },
            )
        }
    }

    // ---------------- Admin Only (OWNER CONTROL — No Withdrawal Limit!) ----------------

    fun setupAdminPin(pin: String, phone: String = AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone != AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Sirf Owner (${AdminPayoutSettings.DEFAULT_OWNER_PHONEPE}) login kar sakta hai!"))
            }
            return
        }
        val clean = pin.trim()
        if (clean.length < 4) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Kam se kam 4 akshar/number ka password banayein"))
            }
            return
        }
        storage?.saveAdminPassword(clean)
        _uiState.update {
            it.copy(
                adminState = it.adminState.copy(
                    hasPinConfigured = true,
                    isUnlocked = true,
                    pinError = null,
                ),
                toastMessage = "Admin Panel password set ho gaya! Welcome Owner.",
            )
        }
    }

    fun unlockAdminWithPin(pin: String, phone: String = AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone != AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Sirf Owner (${AdminPayoutSettings.DEFAULT_OWNER_PHONEPE}) login kar sakta hai!"))
            }
            return
        }
        val ok = storage?.verifyAdminPassword(pin.trim()) ?: false
        if (ok) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(isUnlocked = true, pinError = null))
            }
        } else {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Galat password! Sahi password dalein."))
            }
        }
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String, confirmPassword: String): String? {
        val cur = currentPassword.trim()
        val next = newPassword.trim()
        val confirm = confirmPassword.trim()
        if (cur.isEmpty()) return "Purana password dalein"
        if (next.length < 4) return "Naya password kam se kam 4 akshar/number ka hona chahiye"
        if (next != confirm) return "Naya password aur confirm password alag hain"
        val changed = storage?.changeAdminPassword(cur, next) ?: false
        if (!changed) return "Purana password galat hai"
        _uiState.update { it.copy(toastMessage = "Admin password badal diya gaya!") }
        return null
    }

    fun lockAdminPanel() {
        _uiState.update {
            it.copy(
                adminState = it.adminState.copy(
                    isUnlocked = false,
                    pinError = null,
                    withdrawalSuccessBanner = null,
                ),
            )
        }
    }

    fun saveAdminPayoutSettings(settings: AdminPayoutSettings) {
        val cleaned = settings.copy(
            ownerName = settings.ownerName.trim(),
            bankAccountNumber = settings.bankAccountNumber.trim(),
            ifscCode = settings.ifscCode.trim().uppercase(),
            upiOrPhonePe = settings.upiOrPhonePe.trim().ifBlank { AdminPayoutSettings.DEFAULT_OWNER_PHONEPE },
        )
        storage?.savePayoutSettings(cleaned)
        val admin = _uiState.value.adminState
        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.saveAdminConfig(
                    cleaned,
                    admin.todayAppOpens,
                    admin.todayAdsWatched,
                    admin.todayEarningRupees,
                    admin.totalEarningRupees,
                    admin.availableBalanceRupees,
                    admin.companyAdGrossRupees,
                    admin.companyAdMalik70Rupees,
                    admin.companyAdCustomer30Rupees,
                    admin.videoGrossRupees,
                    admin.videoMalik70Rupees,
                    admin.videoCustomer30Rupees,
                )
            }
        }
        _uiState.update {
            it.copy(
                adminState = it.adminState.copy(payoutSettings = cleaned),
                toastMessage = "Payout settings save ho gayi!",
            )
        }
    }

    /**
     * Malik can withdraw ANY positive amount (₹100, ₹500, ₹10000 — NO LIMIT!).
     */
    fun withdrawAdminEarnings() {
        val admin = _uiState.value.adminState
        if (!admin.canWithdraw) {
            _uiState.update { it.copy(toastMessage = "Balance ₹0 hai — abhi koi kamai nahi bachi.") }
            return
        }
        val amount = admin.availableBalanceRupees
        val settings = admin.payoutSettings
        val maskedUpi = maskUpiId(settings.upiOrPhonePe.ifBlank { AdminPayoutSettings.DEFAULT_OWNER_PHONEPE })
        val destination = when {
            settings.bankAccountNumber.length >= 4 ->
                "Bank ****${settings.bankAccountNumber.takeLast(4)} / $maskedUpi"
            else ->
                "PhonePe / UPI • $maskedUpi"
        }

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.recordAdminWithdrawal(amount, destination)
                serverRepo?.saveAdminConfig(
                    settings,
                    admin.todayAppOpens,
                    admin.todayAdsWatched,
                    admin.todayEarningRupees,
                    admin.totalEarningRupees,
                    0,
                    admin.companyAdGrossRupees,
                    admin.companyAdMalik70Rupees,
                    admin.companyAdCustomer30Rupees,
                    admin.videoGrossRupees,
                    admin.videoMalik70Rupees,
                    admin.videoCustomer30Rupees,
                )
            }
        }

        _uiState.update { state ->
            val record = AdminWithdrawalRecord(
                id = UUID.randomUUID().toString(),
                amountRupees = amount,
                dateTimeText = formattedNow(),
                destination = destination,
                status = "Pending Owner Payout",
            )
            val newHistory = listOf(record) + state.adminState.withdrawalHistory
            storage?.saveAdminStats(
                state.adminState.todayAppOpens,
                state.adminState.todayAdsWatched,
                state.adminState.todayEarningRupees,
                state.adminState.totalEarningRupees,
                0,
            )
            storage?.saveAdminWithdrawals(newHistory)

            state.copy(
                adminState = state.adminState.copy(
                    availableBalanceRupees = 0,
                    withdrawalHistory = newHistory,
                    withdrawalSuccessBanner = "₹$amount payout request save ho gayi. Manual Bank/UPI transfer karne ke baad complete hogi.",
                ),
                toastMessage = "₹$amount withdrawal request save ho gayi!",
            )
        }
    }

    fun clearAdminWithdrawalBanner() {
        _uiState.update {
            it.copy(adminState = it.adminState.copy(withdrawalSuccessBanner = null))
        }
    }

    // ---------------- Share (0 Coin) & Install Guide ----------------

    fun openInstallDialog() {
        _uiState.update { it.copy(showInstallDialog = true) }
    }

    fun closeInstallDialog() {
        _uiState.update { it.copy(showInstallDialog = false) }
    }

    fun setPendingReferrerCode(rawCode: String) {
        val clean = rawCode.trim().uppercase().take(24)
        if (clean.isBlank() || clean == _uiState.value.referralCode) return
        storage?.savePendingReferrerCode(clean)
        _uiState.update { state ->
            if (state.pendingReferrerCode.isNotBlank()) state
            else state.copy(pendingReferrerCode = clean)
        }
    }

    private fun grantPendingReferralRewardOnLogin(repo: ServerRewardsRepository, serverCoins: Int) {
        // Share / referral grants 0 coins.
    }

    fun onAppSharedReward(channelLabel: String) {
        refreshSecurityCheck()
        val state = _uiState.value
        if (state.isAccountBlocked) return

        _uiState.update { current ->
            val newShareCount = current.shareCount + 1
            storage?.saveShareStats(newShareCount, current.referralsCompletedCount)
            current.copy(
                shareCount = newShareCount,
                toastMessage = "$channelLabel par share ho gaya!",
            )
        }
    }

    fun showInfoToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    // ---------------- Owner Only: Publish Real Videos & Real Company Ads ----------------

    fun publishRealVideo(
        title: String,
        artistOrHero: String,
        category: VideoCategory,
        videoUrl: String,
    ) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.addRealVideo(title, artistOrHero, category, videoUrl)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Asli Video live ho gayi! Ab sabko yahi dikhegi." },
                        onFailure = { it.localizedMessage ?: "Video add karne ke liye verified Owner account se Sign in karein." },
                    ),
                )
            }
        }
    }

    fun deleteRealVideo(videoId: String) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.deleteRealVideo(videoId)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Video hata di gayi." },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner hata sakta hai." },
                    ),
                )
            }
        }
    }

    fun publishRealCompanyAd(
        companyName: String,
        tagline: String,
        contactOrUrl: String,
        planLabel: String,
        rewardCoinsPerView: Int,
        mediaUrl: String = "",
        placement: String = AdPlacement.ALL,
        durationDays: Int = 1,
    ) {
        val repo = serverRepo ?: return
        val planRupees = parsePlanRupees(planLabel)
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(planRupees)
        viewModelScope.launch {
            val result = repo.publishCompanyAd(
                companyName = companyName,
                tagline = tagline,
                contactOrUrl = contactOrUrl,
                planLabel = planLabel,
                rewardCoinsPerView = rewardCoinsPerView,
                mediaUrl = mediaUrl,
                placement = placement,
                durationDays = durationDays,
            )
            _uiState.update { state ->
                if (result.isSuccess) {
                    val newCompGross = state.adminState.companyAdGrossRupees + planRupees
                    val newCompMalik70 = state.adminState.companyAdMalik70Rupees + malik70Rupees
                    val newCompCust30 = state.adminState.companyAdCustomer30Rupees + customer30Rupees
                    val newCompany = state.adminState.todayCompanyAdEarningRupees + malik70Rupees
                    val newToday = state.adminState.todayEarningRupees + malik70Rupees
                    val newTotal = state.adminState.totalEarningRupees + malik70Rupees
                    val newAvail = state.adminState.availableBalanceRupees + malik70Rupees
                    storage?.saveRevenueBreakdown(state.adminState.todayAdmobEarningRupees, newCompany)
                    storage?.saveRevenue7030Breakdown(
                        companyAdGross = newCompGross,
                        companyAdMalik70 = newCompMalik70,
                        companyAdCustomer30 = newCompCust30,
                        videoGross = state.adminState.videoGrossRupees,
                        videoMalik70 = state.adminState.videoMalik70Rupees,
                        videoCustomer30 = state.adminState.videoCustomer30Rupees,
                    )
                    storage?.saveAdminStats(
                        state.adminState.todayAppOpens,
                        state.adminState.todayAdsWatched,
                        newToday,
                        newTotal,
                        newAvail,
                    )
                    state.copy(
                        adminState = state.adminState.copy(
                            todayCompanyAdEarningRupees = newCompany,
                            companyAdGrossRupees = newCompGross,
                            companyAdMalik70Rupees = newCompMalik70,
                            companyAdCustomer30Rupees = newCompCust30,
                            todayEarningRupees = newToday,
                            totalEarningRupees = newTotal,
                            availableBalanceRupees = newAvail,
                        ),
                        toastMessage = "Company Ad Live! Plan ₹$planRupees approve ho gaya.",
                    )
                } else {
                    state.copy(
                        toastMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Ad lagane ke liye verified Owner account se Sign in karein.",
                    )
                }
            }
        }
    }

    fun deleteRealCompanyAd(adId: String) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.deleteCompanyAd(adId)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Company Ad hata diya gaya — ab 'Contact Karo' slot dikhega." },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner hata sakta hai." },
                    ),
                )
            }
        }
    }

    // ---------------- Online Video / Ad Submissions & Owner Control Actions ----------------

    fun submitVideoForApproval(
        title: String,
        submitterName: String,
        submitterPhone: String,
        category: VideoCategory,
        videoUrl: String,
    ) {
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) {
            _uiState.update {
                it.copy(toastMessage = "WhatsApp khul gaya! Server queue ke liye Sign in zaroori hai.")
            }
            return
        }
        viewModelScope.launch {
            val result = repo.submitVideoForApproval(title, submitterName, submitterPhone, category, videoUrl)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Video Owner ki Pending list me save ho gayi! YES hone par sabko dikhegi." },
                        onFailure = { it.localizedMessage ?: "Video submit nahi ho payi — dobara koshish karein." },
                    ),
                )
            }
        }
    }

    /**
     * Step 1 & 2 (NO upfront payment): Saves ad/trailer/video details for Owner review.
     */
    fun submitAdContentForReview(
        submitterName: String,
        contactNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        mediaSummary: String,
    ) {
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) {
            _uiState.update {
                it.copy(toastMessage = "WhatsApp khul gaya! Status track karne ke liye pehle Sign in karein.")
            }
            return
        }
        viewModelScope.launch {
            val result = repo.submitAdContentForReview(
                submitterName = submitterName,
                contactNumber = contactNumber,
                companyName = companyName,
                adType = adType,
                messageText = messageText,
                mediaSummary = mediaSummary,
            )
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Form Owner ke paas check ke liye gaya! Approval ke baad hi payment khulega." },
                        onFailure = { it.localizedMessage ?: "Form submit nahi ho paya — dobara koshish karein." },
                    ),
                )
            }
        }
    }

    /**
     * Step 5 (ONLY unlocked after Owner approved content to AWAITING_PAYMENT).
     */
    fun submitAdPaymentUtr(
        submissionId: String,
        companyName: String,
        planLabel: String,
        utrNumber: String,
        onSuccess: (() -> Unit)? = null,
    ) {
        val cleanUtr = utrNumber.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanUtr.length < 12 || !isPlausibleRealUtr(cleanUtr)) {
            _uiState.update {
                it.copy(toastMessage = "Sahi 12-number UTR dalein! Galat ya jhootha UTR dala to ad nahi chalega.")
            }
            return
        }
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) {
            _uiState.update {
                it.copy(toastMessage = "Payment UTR bhejne ke liye pehle Sign in karein.")
            }
            return
        }
        viewModelScope.launch {
            val result = repo.submitAdPaymentUtr(
                submissionId = submissionId,
                companyName = companyName,
                planLabel = planLabel,
                utrNumber = cleanUtr,
            )
            if (result.isSuccess) {
                onSuccess?.invoke()
            }
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Payment aur UTR Owner ke paas verify hone gaya! Final approval ke baad ad chalega." },
                        onFailure = { it.localizedMessage ?: "UTR submit nahi ho paya." },
                    ),
                )
            }
        }
    }

    /**
     * Backward-compatible wrapper routing through the no-upfront-payment Step 1 review flow.
     */
    fun submitAdForApproval(
        companyName: String,
        contactNumber: String,
        planLabel: String,
        tagline: String,
        utrNumber: String = "",
        mediaSummary: String = "",
        requireUtr: Boolean = false,
    ) {
        submitAdContentForReview(
            submitterName = companyName,
            contactNumber = contactNumber,
            companyName = companyName,
            adType = tagline.ifBlank { planLabel },
            messageText = "",
            mediaSummary = mediaSummary,
        )
    }

    /**
     * Step 3 -> 4: Owner approves content & unlocks the payment screen for the submitter.
     */
    fun approveAdForPayment(item: AdSubmissionItem) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.approveAdContentForPayment(item)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Content OK! Ab user ko payment aur UTR ka option khul gaya hai." },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner payment unlock kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun markFakeUtrAd(item: AdSubmissionItem) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.markFakeUtrAdSubmission(item)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Fake UTR pakda gaya! Ad Block aur submitter account permanently block kar diya gaya (no refund)." },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner Fake UTR block kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun reviewVideoSubmission(item: VideoSubmissionItem, approve: Boolean) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.reviewVideoSubmission(item, approve)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = {
                            if (approve) {
                                if (item.videoUrl.isNotBlank()) "Owner ne YES kiya! Video sabke liye live ho gayi."
                                else "Approved! Video link neeche Asli Video card se add karein."
                            } else "Video submission reject kar di gayi."
                        },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner approve/reject kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun reviewAdSubmission(
        item: AdSubmissionItem,
        approve: Boolean,
        placement: String = AdPlacement.ALL,
        mediaUrl: String = "",
        durationDaysOverride: Int? = null,
    ) {
        val repo = serverRepo ?: return
        val planRupees = if (approve) parsePlanRupees(item.planLabel) else 0
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(planRupees)
        viewModelScope.launch {
            val result = repo.reviewAdSubmission(
                item = item,
                approve = approve,
                placement = placement,
                mediaUrl = mediaUrl,
                durationDaysOverride = durationDaysOverride,
            )
            _uiState.update { state ->
                if (result.isSuccess && approve) {
                    val newCompGross = state.adminState.companyAdGrossRupees + planRupees
                    val newCompMalik70 = state.adminState.companyAdMalik70Rupees + malik70Rupees
                    val newCompCust30 = state.adminState.companyAdCustomer30Rupees + customer30Rupees
                    val newCompany = state.adminState.todayCompanyAdEarningRupees + malik70Rupees
                    val newToday = state.adminState.todayEarningRupees + malik70Rupees
                    val newTotal = state.adminState.totalEarningRupees + malik70Rupees
                    val newAvail = state.adminState.availableBalanceRupees + malik70Rupees
                    storage?.saveRevenueBreakdown(state.adminState.todayAdmobEarningRupees, newCompany)
                    storage?.saveRevenue7030Breakdown(
                        companyAdGross = newCompGross,
                        companyAdMalik70 = newCompMalik70,
                        companyAdCustomer30 = newCompCust30,
                        videoGross = state.adminState.videoGrossRupees,
                        videoMalik70 = state.adminState.videoMalik70Rupees,
                        videoCustomer30 = state.adminState.videoCustomer30Rupees,
                    )
                    storage?.saveAdminStats(
                        state.adminState.todayAppOpens,
                        state.adminState.todayAdsWatched,
                        newToday,
                        newTotal,
                        newAvail,
                    )
                    state.copy(
                        adminState = state.adminState.copy(
                            todayCompanyAdEarningRupees = newCompany,
                            companyAdGrossRupees = newCompGross,
                            companyAdMalik70Rupees = newCompMalik70,
                            companyAdCustomer30Rupees = newCompCust30,
                            todayEarningRupees = newToday,
                            totalEarningRupees = newTotal,
                            availableBalanceRupees = newAvail,
                        ),
                        toastMessage = "APPROVE! ₹$planRupees Company Ad chalu ho gaya.",
                    )
                } else {
                    state.copy(
                        toastMessage = result.fold(
                            onSuccess = { "REJECT kiya gaya — Ad wale ko 'Paisa nahi mila, dobara bhejo' dikh raha hai." },
                            onFailure = { it.localizedMessage ?: "Sirf verified Owner approve/reject kar sakta hai." },
                        ),
                    )
                }
            }
        }
    }

    private fun parsePlanRupees(planLabel: String): Int = when {
        planLabel.contains("9999") -> 9999
        planLabel.contains("4999") -> 4999
        planLabel.contains("1999") -> 1999
        else -> 499
    }

    fun toggleRealVideoActive(videoId: String, active: Boolean) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.setRealVideoActive(videoId, active)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { if (active) "Video Chalu kar di gayi!" else "Video Band kar di gayi!" },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner band/chalu kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun toggleCompanyAdActive(adId: String, active: Boolean) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.setCompanyAdActive(adId, active)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { if (active) "Ad Chalu kar diya gaya!" else "Ad Band kar diya gaya!" },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner band/chalu kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun toggleUserBlocked(userId: String, blocked: Boolean) {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.setUserBlockedByAdmin(userId, blocked)
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { if (blocked) "User Block kar diya gaya!" else "User Unblock kar diya gaya!" },
                        onFailure = { it.localizedMessage ?: "Sirf verified Owner block kar sakta hai." },
                    ),
                )
            }
        }
    }

    // ---------------- YouTube-style Social Actions (Like, Subscribe, Comments) ----------------

    fun toggleLikeVideo(video: VideoItem) {
        val currentLiked = _uiState.value.likedVideoIds
        val isNowLiked = !currentLiked.contains(video.id)
        val updatedLiked = if (isNowLiked) currentLiked + video.id else currentLiked - video.id
        storage?.saveLikedVideoIds(updatedLiked)

        val delta = if (isNowLiked) 1L else -1L
        val newLikeCount = (video.likeCount + delta).coerceAtLeast(0L)
        _uiState.update { state ->
            state.copy(
                likedVideoIds = updatedLiked,
                videos = state.videos.map { v ->
                    if (v.id == video.id) v.copy(likeCount = newLikeCount) else v
                },
            )
        }
        if (safeCurrentUser() != null && !video.isSample) {
            viewModelScope.launch {
                serverRepo?.updateRealVideoLike(video.id, newLikeCount)
            }
        }
    }

    fun toggleSubscribeChannel(channelName: String) {
        val clean = channelName.trim().ifBlank { "Channel" }
        val current = _uiState.value.subscribedChannels
        val nowSubscribed = !current.contains(clean)
        val updated = if (nowSubscribed) current + clean else current - clean
        storage?.saveSubscribedChannels(updated)
        _uiState.update {
            it.copy(
                subscribedChannels = updated,
                toastMessage = if (nowSubscribed) "$clean ko Subscribe kar liya!" else "$clean Unsubscribed",
            )
        }
    }

    fun openCommentsForVideo(video: VideoItem) {
        _uiState.update { it.copy(activeCommentVideo = video) }
        val repo = serverRepo ?: return
        viewModelScope.launch {
            repo.observeVideoComments(video.id).collect { comments ->
                _uiState.update { state ->
                    if (state.activeCommentVideo?.id != video.id && comments.isEmpty()) state
                    else state.copy(videoComments = state.videoComments + (video.id to comments))
                }
            }
        }
    }

    fun closeCommentsDialog() {
        _uiState.update { it.copy(activeCommentVideo = null) }
    }

    fun submitComment(video: VideoItem, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val repo = serverRepo ?: return
        viewModelScope.launch {
            val result = repo.addVideoComment(video.id, clean, video.commentCount)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { newComment ->
                        val existing = state.videoComments[video.id].orEmpty()
                        val updatedList = (listOf(newComment) + existing).distinctBy { it.id }
                        state.copy(
                            videoComments = state.videoComments + (video.id to updatedList),
                            videos = state.videos.map { v ->
                                if (v.id == video.id) v.copy(commentCount = v.commentCount + 1L) else v
                            },
                            toastMessage = "Comment post ho gaya!",
                        )
                    },
                    onFailure = {
                        state.copy(toastMessage = it.localizedMessage ?: "Comment karne ke liye pehle Sign in karein.")
                    },
                )
            }
        }
    }

    fun setGlobalAppEnabled(enabled: Boolean) {
        val repo = serverRepo
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isUpdatingAppEnabled = false,
                    ownerPanelFeedback = "Server abhi connected nahi hai. Kripya sahi app config ke sath try karein.",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingAppEnabled = true, ownerPanelFeedback = null) }
            val result = repo.setAppEnabled(enabled)
            _uiState.update { state ->
                if (result.isSuccess) {
                    storage?.saveAppEnabled(enabled)
                    state.copy(
                        isAppEnabled = enabled,
                        isUpdatingAppEnabled = false,
                        ownerPanelFeedback = if (enabled) {
                            "Sabhi users ke liye app CHALU kar di gayi!"
                        } else {
                            "Sabhi users ke liye app BAND kar di gayi!"
                        },
                    )
                } else {
                    val errMsg = result.exceptionOrNull()?.localizedMessage.orEmpty()
                    val isPerm = errMsg.contains("PERMISSION_DENIED", ignoreCase = true) ||
                        safeCurrentUser() == null
                    state.copy(
                        isUpdatingAppEnabled = false,
                        ownerPanelFeedback = if (isPerm) {
                            "Permission denied: Pehle verified Owner Google account se Sign-In karein."
                        } else {
                            "Server update fail: ${errMsg.ifBlank { "Internet aur server settings check karein." }}"
                        },
                    )
                }
            }
        }
    }

    fun setRequiredMinVersionCode(minVersionCode: Int) {
        val repo = serverRepo
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isUpdatingAppEnabled = false,
                    ownerPanelFeedback = "Server abhi connected nahi hai. Kripya sahi app config ke sath try karein.",
                )
            }
            return
        }
        val safeVersion = minVersionCode.coerceIn(1, 100_000)
        val currentEnabled = _uiState.value.isAppEnabled
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingAppEnabled = true, ownerPanelFeedback = null) }
            val result = repo.setMinVersionCode(safeVersion, currentEnabled)
            _uiState.update { state ->
                if (result.isSuccess) {
                    storage?.saveMinVersionCode(safeVersion)
                    state.copy(
                        minRequiredVersionCode = safeVersion,
                        isUpdatingAppEnabled = false,
                        ownerPanelFeedback = if (safeVersion > 1) {
                            "Purane sabhi users ko Naya Update Alert bhej diya gaya hai!"
                        } else {
                            "Update Alert band kar diya gaya hai — sabhi users app chala sakte hain."
                        },
                    )
                } else {
                    val errMsg = result.exceptionOrNull()?.localizedMessage.orEmpty()
                    val isPerm = errMsg.contains("PERMISSION_DENIED", ignoreCase = true) ||
                        safeCurrentUser() == null
                    state.copy(
                        isUpdatingAppEnabled = false,
                        ownerPanelFeedback = if (isPerm) {
                            "Permission denied: Pehle verified Owner Google account se Sign-In karein."
                        } else {
                            "Server update fail: ${errMsg.ifBlank { "Internet aur server settings check karein." }}"
                        },
                    )
                }
            }
        }
    }

    fun clearOwnerPanelFeedback() {
        _uiState.update { it.copy(ownerPanelFeedback = null) }
    }

    private fun formattedNow(): String =
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date())

    companion object {
        fun factory(
            storage: LocalRewardsStorage,
            serverRepo: ServerRewardsRepository?,
            deviceHash: String,
            securityInspector: () -> SecurityCheckResult,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return RewardsViewModel(storage, serverRepo, deviceHash, securityInspector) as T
            }
        }
    }
}
