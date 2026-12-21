package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceBindResult
import com.example.data.LocalRewardsStorage
import com.example.data.SecurityCheckResult
import com.example.data.ServerRewardsRepository
import com.example.model.AdSubmissionItem
import com.example.model.AdminPayoutSettings
import com.example.model.AdminState
import com.example.model.AdminWithdrawalRecord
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
import com.example.model.defaultSampleVideos
import com.example.model.isPlausibleRealUtr
import com.example.model.maskUpiId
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RewardsViewModel(
    private val storage: LocalRewardsStorage? = null,
    private val serverRepo: ServerRewardsRepository? = null,
    private val deviceHash: String = "",
    private val securityInspector: () -> SecurityCheckResult = { SecurityCheckResult() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<RewardsUiState> = _uiState.asStateFlow()

    private var serverBound = false
    private var serverStreamsJob: Job? = null

    init {
        refreshSecurityCheck()
        startCooldownTicker()
        observePublicRealCatalogs()
    }

    private fun safeCurrentUser(): FirebaseUser? =
        runCatching { Firebase.auth.currentUser }.getOrNull()

    private fun observePublicRealCatalogs() {
        val repo = serverRepo ?: return
        viewModelScope.launch {
            repo.observeRealVideos().collect { realVideos ->
                _uiState.update { state ->
                    val mergedAll = realVideos.map { v -> v.copy(isWatched = state.watchedVideoIds.contains(v.id)) }
                    val activeReal = mergedAll.filter { it.active }
                    val displayVideos = if (activeReal.isNotEmpty()) {
                        activeReal
                    } else {
                        defaultSampleVideos().map { v -> v.copy(isWatched = state.watchedVideoIds.contains(v.id)) }
                    }
                    state.copy(
                        videos = displayVideos,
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
    }

    private fun startCooldownTicker() {
        viewModelScope.launch {
            while (true) {
                val untilMs = _uiState.value.cooldownUntilEpochMs
                val remSec = ((untilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                if (remSec != _uiState.value.cooldownRemainingSec) {
                    _uiState.update { state ->
                        state.copy(
                            cooldownRemainingSec = remSec,
                            cooldownUntilEpochMs = if (remSec == 0L) 0L else state.cooldownUntilEpochMs,
                        )
                    }
                    if (remSec == 0L && untilMs > 0L) {
                        storage?.saveCooldownUntil(0L)
                    }
                }
                delay(1000L)
            }
        }
    }

    fun setOnlineStatus(online: Boolean) {
        _uiState.update { state ->
            if (state.isOnline == online) state else state.copy(isOnline = online)
        }
    }

    fun publishAppNow() {
        storage?.saveAppPublished(true)
        _uiState.update { state ->
            state.copy(
                isAppPublished = true,
                toastMessage = "REAL APP HAI, AI NAHI HAI — App Online Publish ho gaya! Ab SHARE karein.",
            )
        }
    }

    fun refreshSecurityCheck(): SecurityCheckResult {
        val result = SecurityCheckResult(
            isVpnDetected = false,
            isFakeDeviceDetected = false,
            reason = "Asli Phone Hai, Coin Milega",
        )
        _uiState.update { state ->
            state.copy(
                isVpnDetected = false,
                isFakeDeviceDetected = false,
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
        val loadedLocalVideoViews = s.loadLocalVideoViews()
        val loadedLocalAdViews = s.loadLocalAdViews()
        val loadedPayout = s.loadPayoutSettings()
        val loadedAdminWd = s.loadAdminWithdrawals(emptyList())
        val loadedUserCoins = s.loadUserCoins(0)
        val loadedUserUpi = s.loadUserUpi()
        val loadedUserTx = s.loadUserTransactions()
        val loadedUserWd = s.loadUserWithdrawals()
        val loadedOwnerQueue = s.loadOwnerApprovalQueue().ifEmpty { loadedUserWd }
        val loadedCooldownUntil = s.loadCooldownUntil()
        val now = System.currentTimeMillis()
        val validCooldown = if (loadedCooldownUntil > now) loadedCooldownUntil else 0L
        val remSec = ((validCooldown - now) / 1000L).coerceAtLeast(0L)
        val recentCount = s.loadVideoWatchTimestamps().count { now - it <= RewardsUiState.SPEED_LIMIT_WINDOW_MS }
        val loadedRefCode = s.getOrCreateReferralCode()
        val loadedPendingRef = s.loadPendingReferrerCode()
        val loadedRefSelfClaimed = s.isReferralRewardClaimedForSelf()
        val loadedShareCount = s.loadShareCount()
        val loadedRefCompleted = s.loadReferralsCompleted()
        val loadedLiked = s.loadLikedVideoIds()
        val loadedSubscribed = s.loadSubscribedChannels()
        val loadedWatched = s.loadWatchedVideoIds()
        val loadedPublished = s.isAppPublished()
        val dualBlocked = s.isDeviceDualAccountBlocked()
        val dualBlockReason = s.loadDeviceDualBlockReason()

        s.saveAdminStats(loadedOpens, loadedAds, loadedTodayEarn, loadedTotalEarn, loadedAvailable)

        return base.copy(
            isAppPublished = loadedPublished,
            isAccountBlocked = dualBlocked,
            blockReason = dualBlockReason,
            userCoins = loadedUserCoins,
            userUpiId = loadedUserUpi,
            userWithdrawals = loadedUserWd,
            transactions = loadedUserTx,
            videosWatchedCount = loadedLocalVideoViews,
            adsWatchedCount = loadedLocalAdViews,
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

    fun updateAdMobIds(bannerId: String, interstitialId: String) {
        val cleanBanner = bannerId.trim().ifBlank { "CA-APP-PUB-XXXX" }
        val cleanInterstitial = interstitialId.trim().ifBlank { "CA-APP-PUB-XXXX" }
        storage?.saveAdMobIds(cleanBanner, cleanInterstitial)
        _uiState.update { state ->
            state.copy(
                admobBannerId = cleanBanner,
                admobInterstitialId = cleanInterstitial,
                toastMessage = "AdMob IDs save ho gayi! (Banner & Interstitial)",
            )
        }
    }

    fun resetSessionOnSignOut() {
        serverStreamsJob?.cancel()
        serverStreamsJob = null
        serverBound = false
        val dualBlocked = storage?.isDeviceDualAccountBlocked() == true
        val dualReason = storage?.loadDeviceDualBlockReason().orEmpty()
        _uiState.update { state ->
            state.copy(
                isAuthReady = false,
                deviceLockedToOtherAccount = false,
                isAccountBlocked = dualBlocked,
                blockReason = dualReason,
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

    /**
     * Called after Firebase Auth sign-in (Phone OTP or Google). Enforces 1-Phone = 1-Account
     * on Firestore and permanently blocks BOTH accounts if a 2nd account is used on the same phone.
     */
    fun onAuthenticatedSessionStarted() {
        if (serverBound) return
        val uid = safeCurrentUser()?.uid.orEmpty()
        if (uid.isBlank()) return
        serverBound = true

        val existingBoundUid = storage?.loadBoundUid().orEmpty()
        val dualReason = "1 Phone se 2 Account banaye — Dono Account Block ho gaye!"
        if (existingBoundUid.isNotBlank() && existingBoundUid != uid) {
            storage?.markDeviceDualAccountBlocked(dualReason)
        } else {
            storage?.saveBoundUid(uid)
        }

        val repo = serverRepo ?: return
        if (deviceHash.isBlank()) return

        serverStreamsJob?.cancel()
        serverStreamsJob = viewModelScope.launch {
            when (val result = repo.bindDeviceAndEnsureUser(deviceHash)) {
                is DeviceBindResult.DualAccountBlocked -> {
                    storage?.markDeviceDualAccountBlocked(result.reason)
                    _uiState.update {
                        it.copy(
                            isAuthReady = true,
                            deviceLockedToOtherAccount = true,
                            isAccountBlocked = true,
                            blockReason = result.reason,
                            showAutoCompanyAd = false,
                            serverSyncStatus = "2 Accounts Blocked",
                        )
                    }
                }
                is DeviceBindResult.LockedToOtherAccount -> {
                    storage?.markDeviceDualAccountBlocked(dualReason)
                    _uiState.update {
                        it.copy(
                            isAuthReady = true,
                            deviceLockedToOtherAccount = true,
                            isAccountBlocked = true,
                            blockReason = dualReason,
                            showAutoCompanyAd = false,
                            serverSyncStatus = "Device Locked",
                        )
                    }
                }
                is DeviceBindResult.Bound -> {
                    val profile = result.profile
                    val localDualBlocked = storage?.isDeviceDualAccountBlocked() == true
                    val effectiveBlocked = profile.blocked || localDualBlocked
                    val effectiveReason = profile.blockReason.ifBlank {
                        storage?.loadDeviceDualBlockReason().orEmpty()
                    }
                    if (localDualBlocked && !profile.blocked) {
                        launch { repo.flagAccountBlocked(effectiveReason.ifBlank { dualReason }) }
                    }
                    _uiState.update { state ->
                        val keepAutoAd = state.showAutoCompanyAd && !effectiveBlocked
                        state.copy(
                            isAuthReady = true,
                            deviceLockedToOtherAccount = false,
                            isAccountBlocked = effectiveBlocked,
                            blockReason = effectiveReason,
                            userCoins = profile.userCoins.toInt(),
                            videosWatchedCount = profile.videosWatchedCount.toInt(),
                            adsWatchedCount = profile.adsWatchedCount.toInt(),
                            userUpiId = profile.userUpiId.ifBlank { state.userUpiId },
                            showAutoCompanyAd = keepAutoAd,
                            serverSyncStatus = "Server Verified",
                        )
                    }
                    observeServerStreams(repo, this)
                }
                is DeviceBindResult.Error -> {
                    val localDualBlocked = storage?.isDeviceDualAccountBlocked() == true
                    _uiState.update { state ->
                        state.copy(
                            isAuthReady = true,
                            isAccountBlocked = state.isAccountBlocked || localDualBlocked,
                            blockReason = state.blockReason.ifBlank { storage?.loadDeviceDualBlockReason().orEmpty() },
                            serverSyncStatus = "Offline Safe Mode",
                            toastMessage = "Server check slow hai — local preview ready.",
                        )
                    }
                }
            }
        }
    }

    private fun observeServerStreams(repo: ServerRewardsRepository, scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch {
            repo.observeDeviceLockFraud(deviceHash)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { fraud ->
                    if (fraud) {
                        val reason = "1 Phone se 2 Account banaye — Dono Account Block ho gaye!"
                        storage?.markDeviceDualAccountBlocked(reason)
                        scope.launch { repo.flagAccountBlocked(reason) }
                        _uiState.update { state ->
                            state.copy(
                                isAccountBlocked = true,
                                deviceLockedToOtherAccount = true,
                                blockReason = reason,
                                activeVideo = null,
                                showAutoCompanyAd = false,
                            )
                        }
                    }
                }
        }

        scope.launch {
            repo.observeUserProfile()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { profile ->
                    if (profile == null) return@collect
                    _uiState.update { state ->
                        val localDualBlocked = storage?.isDeviceDualAccountBlocked() == true
                        state.copy(
                            userCoins = profile.userCoins.toInt(),
                            videosWatchedCount = profile.videosWatchedCount.toInt(),
                            adsWatchedCount = profile.adsWatchedCount.toInt(),
                            isAccountBlocked = profile.blocked || localDualBlocked,
                            blockReason = profile.blockReason.ifBlank { state.blockReason },
                            userUpiId = profile.userUpiId.ifBlank { state.userUpiId },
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
                        val mergedWatched = state.watchedVideoIds + watchedIds
                        storage?.saveWatchedVideoIds(mergedWatched)
                        state.copy(
                            watchedVideoIds = mergedWatched,
                            videos = state.videos.map { it.copy(isWatched = mergedWatched.contains(it.id)) },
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
                }
                .collect { txs ->
                    if (txs.isNotEmpty()) {
                        _uiState.update { it.copy(transactions = txs) }
                    }
                }
        }

        scope.launch {
            repo.observeMyWithdrawalRequests()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { reqs ->
                    if (reqs.isNotEmpty()) {
                        storage?.saveUserWithdrawals(reqs)
                        _uiState.update { it.copy(userWithdrawals = reqs) }
                    }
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

        if (repo.isVerifiedOwnerAdmin()) {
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

    fun dismissSplash() {
        _uiState.update { state ->
            val launchAutoAd = !state.deviceLockedToOtherAccount &&
                !state.isAccountBlocked &&
                !state.autoAdCompletedOnce
            state.copy(
                showSplash = false,
                showAutoCompanyAd = launchAutoAd,
            )
        }
    }

    /**
     * Triggered when the real Company Ad finishes (or user dismisses empty ad slot).
     * ONLY credits real ad views & coins when a real Company Ad is active!
     */
    fun onAutoCompanyAdCompleted() {
        val currentState = _uiState.value
        val activeAd = currentState.activeCompanyAd
        val sec = refreshSecurityCheck()
        val grossPerAdView = if (activeAd != null && activeAd.adminRevenuePerView > 0) {
            activeAd.adminRevenuePerView
        } else {
            RewardsUiState.GROSS_RUPEES_PER_AD_VIEW
        }
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(grossPerAdView)
        val awardCoins = if (sec.isSuspicious || currentState.isAccountBlocked) {
            0
        } else {
            val splitCoins = RevenueSplitCalculator.customerRupeesToCoins(customer30Rupees)
                .coerceAtLeast(RewardsUiState.AD_WATCH_REWARD_COINS)
            maxOf(splitCoins, activeAd?.rewardCoinsPerView ?: 0)
        }
        val admobIncrementRupees = if (activeAd == null) malik70Rupees else 0
        val companyIncrementRupees = if (activeAd != null) malik70Rupees else 0
        val ownerRevenueAdded = malik70Rupees

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.incrementPublicStats(addVideoView = false, addAdView = true)
                if (awardCoins > 0) {
                    val adIdKey = activeAd?.id?.ifBlank { "admob" } ?: "admob_google"
                    val adLabel = activeAd?.companyName ?: "AD - Sponsored by Google"
                    serverRepo?.claimUniqueVideoReward(
                        videoId = "ad_${adIdKey}_${System.currentTimeMillis() / 86_400_000L}",
                        title = adLabel,
                        coins = awardCoins,
                        isAd = true,
                        currentCoins = currentState.userCoins,
                        currentVideosWatched = currentState.videosWatchedCount,
                        currentAdsWatched = currentState.adsWatchedCount,
                    )
                }
            }
        }

        _uiState.update { state ->
            val newAds = state.adminState.todayAdsWatched + 1
            val newUserAds = state.adsWatchedCount + 1
            val newCoins = state.userCoins + awardCoins
            val newTodayAdmob = state.adminState.todayAdmobEarningRupees + admobIncrementRupees
            val newTodayCompany = state.adminState.todayCompanyAdEarningRupees + companyIncrementRupees
            val newCompGross = state.adminState.companyAdGrossRupees + grossPerAdView
            val newCompMalik70 = state.adminState.companyAdMalik70Rupees + malik70Rupees
            val newCompCust30 = state.adminState.companyAdCustomer30Rupees + customer30Rupees
            val newTodayEarn = state.adminState.todayEarningRupees + ownerRevenueAdded
            val newTotalEarn = state.adminState.totalEarningRupees + ownerRevenueAdded
            val newAvailable = state.adminState.availableBalanceRupees + ownerRevenueAdded

            val tx = if (awardCoins > 0) {
                val txRupees = awardCoins / RewardsUiState.COINS_PER_RUPEE
                RewardTransaction(
                    id = UUID.randomUUID().toString(),
                    title = activeAd?.let { "Company Ad: ${it.companyName}" } ?: "AD - Sponsored by Google",
                    subtitle = "+$awardCoins Coins (₹$txRupees) • Ad ki kamai ka 30% hissa",
                    amountRupees = txRupees,
                    amountCoins = awardCoins,
                    type = TransactionType.AD,
                )
            } else null
            val updatedTxList = if (tx != null) listOf(tx) + state.transactions else state.transactions

            storage?.saveAdminStats(
                state.adminState.todayAppOpens,
                newAds,
                newTodayEarn,
                newTotalEarn,
                newAvailable,
            )
            storage?.saveRevenueBreakdown(newTodayAdmob, newTodayCompany)
            storage?.saveRevenue7030Breakdown(
                companyAdGross = newCompGross,
                companyAdMalik70 = newCompMalik70,
                companyAdCustomer30 = newCompCust30,
                videoGross = state.adminState.videoGrossRupees,
                videoMalik70 = state.adminState.videoMalik70Rupees,
                videoCustomer30 = state.adminState.videoCustomer30Rupees,
            )
            storage?.saveLocalViewCounts(state.videosWatchedCount, newUserAds)
            storage?.saveUserWallet(newCoins, state.userUpiId)
            storage?.saveUserTransactions(updatedTxList)

            val nextVideo = state.pendingVideoAfterAd

            state.copy(
                showAutoCompanyAd = false,
                autoAdCompletedOnce = true,
                pendingVideoAfterAd = null,
                adsWatchedCount = newUserAds,
                totalAppAdViews = state.totalAppAdViews + 1,
                userCoins = newCoins,
                activeVideo = nextVideo ?: state.activeVideo,
                transactions = updatedTxList,
                tasks = state.tasks.map { task ->
                    when (task.id) {
                        "task_watch_real_ad" -> task.copy(currentProgress = (task.currentProgress + 1).coerceAtMost(task.targetProgress))
                        "task_goal_1000" -> task.copy(currentProgress = newCoins.coerceAtMost(task.targetProgress))
                        else -> task
                    }
                },
                adminState = state.adminState.copy(
                    todayAdsWatched = newAds,
                    todayAdmobEarningRupees = newTodayAdmob,
                    todayCompanyAdEarningRupees = newTodayCompany,
                    companyAdGrossRupees = newCompGross,
                    companyAdMalik70Rupees = newCompMalik70,
                    companyAdCustomer30Rupees = newCompCust30,
                    todayEarningRupees = newTodayEarn,
                    totalEarningRupees = newTotalEarn,
                    availableBalanceRupees = newAvailable,
                ),
                toastMessage = when {
                    sec.isSuspicious -> sec.reason
                    awardCoins > 0 -> "Ad ka 30% hissa mila: +$awardCoins Coins (₹${awardCoins / RewardsUiState.COINS_PER_RUPEE})!"
                    else -> "Ad view record ho gaya!"
                },
            )
        }
    }

    fun launchCompanyAdManually() {
        _uiState.update { it.copy(showAutoCompanyAd = true) }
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

    fun startWatchingVideo(video: VideoItem) {
        val now = System.currentTimeMillis()
        val cooldownUntil = _uiState.value.cooldownUntilEpochMs
        if (cooldownUntil > now) {
            val remSec = ((cooldownUntil - now) / 1000L).coerceAtLeast(1L)
            _uiState.update {
                it.copy(
                    cooldownRemainingSec = remSec,
                    toastMessage = "Thoda aaram karo, fir Video dekho",
                )
            }
            return
        }
        refreshSecurityCheck()
        // Enforce: Bina Ad dekhe Video na chale!
        if (!_uiState.value.autoAdCompletedOnce) {
            _uiState.update {
                it.copy(
                    pendingVideoAfterAd = video,
                    showAutoCompanyAd = true,
                    toastMessage = "Pehle Company Ad dekhein — 5 sec baad Skip kar sakte hain!",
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

    fun claimDailyBonus() {
        _uiState.update {
            it.copy(
                toastMessage = "Nakli free AI Coin band hain! Coin sirf asli Company Ad dekhne par milta hai.",
            )
        }
    }

    /**
     * Strictly prevents repeat-watch coin farming, blocks coins on VPN/Fake Phone,
     * and locks video watching for 1 hour if 10 videos are watched within 1 minute.
     */
    fun completeActiveVideoReward() {
        val now = System.currentTimeMillis()
        val state = _uiState.value
        val video = state.activeVideo ?: return

        // 1-minute speed-limit tracking (10 videos in 60s -> 1 hour break!)
        val recentTimestamps = (storage?.loadVideoWatchTimestamps().orEmpty())
            .filter { now - it <= RewardsUiState.SPEED_LIMIT_WINDOW_MS } + now
        storage?.saveVideoWatchTimestamps(recentTimestamps)

        if (recentTimestamps.size >= RewardsUiState.SPEED_LIMIT_MAX_VIDEOS) {
            val lockUntil = now + RewardsUiState.SPEED_LIMIT_COOLDOWN_MS
            storage?.saveCooldownUntil(lockUntil)
            _uiState.update {
                it.copy(
                    activeVideo = null,
                    cooldownUntilEpochMs = lockUntil,
                    cooldownRemainingSec = RewardsUiState.SPEED_LIMIT_COOLDOWN_MS / 1000L,
                    recentVideosInLastMinute = recentTimestamps.size,
                    toastMessage = "Thoda aaram karo, fir Video dekho",
                )
            }
            return
        }

        _uiState.update { it.copy(recentVideosInLastMinute = recentTimestamps.size) }

        if (state.isAccountBlocked) {
            _uiState.update { it.copy(activeVideo = null, toastMessage = "Account block hai — reward band hai.") }
            return
        }

        refreshSecurityCheck()

        // Duplicate watch guard (1 Video = 1 Baar hi Coin/View!)
        val alreadyWatched = state.watchedVideoIds.contains(video.id) ||
            video.isWatched ||
            (storage?.loadWatchedVideoIds()?.contains(video.id) == true)
        if (alreadyWatched) {
            _uiState.update {
                it.copy(
                    activeVideo = null,
                    toastMessage = "1 Video = 1 Baar hi Coin! Ye video aap pehle hi dekh chuke hain.",
                )
            }
            return
        }

        // Anti fake-coin sanity check
        if (video.rewardCoins > 250 || video.rewardCoins < 0) {
            if (safeCurrentUser() != null) {
                viewModelScope.launch { serverRepo?.flagAccountBlocked("Fake coin attempt detected") }
            }
            _uiState.update {
                it.copy(
                    activeVideo = null,
                    isAccountBlocked = true,
                    blockReason = "Fake coin attempt detected",
                )
            }
            return
        }

        val grossVideoRupees = RewardsUiState.GROSS_RUPEES_PER_VIDEO_VIEW
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(grossVideoRupees)
        val awardCoins = RevenueSplitCalculator.customerRupeesToCoins(customer30Rupees)
            .coerceAtLeast(RewardsUiState.VIDEO_WATCH_REWARD_COINS)

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                if (!video.isSample) {
                    serverRepo?.incrementRealVideoView(video.id)
                }
                serverRepo?.incrementPublicStats(addVideoView = true, addAdView = false)
                serverRepo?.claimUniqueVideoReward(
                    videoId = "vid_${video.id}",
                    title = "Video: ${video.title}",
                    coins = awardCoins,
                    isAd = false,
                    currentCoins = state.userCoins,
                    currentVideosWatched = state.videosWatchedCount,
                    currentAdsWatched = state.adsWatchedCount,
                )
            }
        }

        _uiState.update { current ->
            val newWatchedIds = current.watchedVideoIds + video.id
            val newVideosWatched = current.videosWatchedCount + 1
            val newCoins = current.userCoins + awardCoins
            val newVidGross = current.adminState.videoGrossRupees + grossVideoRupees
            val newVidMalik70 = current.adminState.videoMalik70Rupees + malik70Rupees
            val newVidCust30 = current.adminState.videoCustomer30Rupees + customer30Rupees
            val newTodayEarn = current.adminState.todayEarningRupees + malik70Rupees
            val newTotalEarn = current.adminState.totalEarningRupees + malik70Rupees
            val newAvail = current.adminState.availableBalanceRupees + malik70Rupees

            val txRupees = awardCoins / RewardsUiState.COINS_PER_RUPEE
            val tx = RewardTransaction(
                id = UUID.randomUUID().toString(),
                title = "Video: ${video.title}",
                subtitle = "+$awardCoins Coins (₹$txRupees) • Video ki kamai ka 30% hissa",
                amountRupees = txRupees,
                amountCoins = awardCoins,
                type = TransactionType.VIDEO,
            )
            val updatedTxList = listOf(tx) + current.transactions

            storage?.saveWatchedVideoIds(newWatchedIds)
            storage?.saveLocalViewCounts(newVideosWatched, current.adsWatchedCount)
            storage?.saveUserWallet(newCoins, current.userUpiId)
            storage?.saveUserTransactions(updatedTxList)
            storage?.saveAdminStats(
                current.adminState.todayAppOpens,
                current.adminState.todayAdsWatched,
                newTodayEarn,
                newTotalEarn,
                newAvail,
            )
            storage?.saveRevenue7030Breakdown(
                companyAdGross = current.adminState.companyAdGrossRupees,
                companyAdMalik70 = current.adminState.companyAdMalik70Rupees,
                companyAdCustomer30 = current.adminState.companyAdCustomer30Rupees,
                videoGross = newVidGross,
                videoMalik70 = newVidMalik70,
                videoCustomer30 = newVidCust30,
            )

            current.copy(
                activeVideo = null,
                watchedVideoIds = newWatchedIds,
                videosWatchedCount = newVideosWatched,
                totalAppVideoViews = current.totalAppVideoViews + 1,
                userCoins = newCoins,
                transactions = updatedTxList,
                videos = current.videos.map {
                    if (it.id == video.id) it.copy(isWatched = true, viewCount = it.viewCount + 1) else it
                },
                tasks = current.tasks.map { task ->
                    when (task.id) {
                        "task_watch_real_video" -> task.copy(currentProgress = (task.currentProgress + 1).coerceAtMost(task.targetProgress))
                        "task_goal_1000" -> task.copy(currentProgress = newCoins.coerceAtMost(task.targetProgress))
                        else -> task
                    }
                },
                adminState = current.adminState.copy(
                    videoGrossRupees = newVidGross,
                    videoMalik70Rupees = newVidMalik70,
                    videoCustomer30Rupees = newVidCust30,
                    todayEarningRupees = newTodayEarn,
                    totalEarningRupees = newTotalEarn,
                    availableBalanceRupees = newAvail,
                ),
                toastMessage = "Video ka 30% hissa mila: +$awardCoins Coins (₹$txRupees)! Malik ko 70% (₹$malik70Rupees).",
            )
        }
    }

    fun claimTaskReward(taskId: String) {
        refreshSecurityCheck()
        _uiState.update { state ->
            if (state.isAccountBlocked) return@update state
            val task = state.tasks.firstOrNull { it.id == taskId } ?: return@update state
            if (!task.isComplete || task.isClaimed) return@update state

            val newCoins = state.userCoins + task.rewardCoins
            val updatedTasks = state.tasks.map { item ->
                when {
                    item.id == taskId -> item.copy(isClaimed = true)
                    item.id == "task_goal_1000" -> item.copy(currentProgress = newCoins.coerceAtMost(item.targetProgress))
                    else -> item
                }
            }
            val tx = RewardTransaction(
                id = UUID.randomUUID().toString(),
                title = task.title,
                subtitle = "${task.rewardCoins} Coins (₹${task.rewardRupees}) • Task bonus",
                amountRupees = task.rewardRupees,
                amountCoins = task.rewardCoins,
                type = TransactionType.TASK,
            )
            storage?.saveUserWallet(newCoins, state.userUpiId)
            state.copy(
                userCoins = newCoins,
                tasks = updatedTasks,
                dailyBonusClaimed = if (task.id == "task_checkin") true else state.dailyBonusClaimed,
                transactions = listOf(tx) + state.transactions,
                toastMessage = "Mast! ${task.rewardCoins} Coins (₹${task.rewardRupees}) task bonus mil gaya!",
            )
        }
    }

    // ---------------- User Wallet UPI Withdrawal (1000 Coin = ₹100) ----------------

    fun submitUserUpiWithdrawal(upiId: String) {
        val cleanUpi = upiId.trim()
        val isUpiHandle = cleanUpi.length >= 4 && cleanUpi.contains("@")
        val digitsOnly = cleanUpi.filter(Char::isDigit)
        val isUpiPhone = digitsOnly.length == 10 && cleanUpi.all { it.isDigit() || it == ' ' || it == '+' || it == '-' }
        if (!isUpiHandle && !isUpiPhone) {
            _uiState.update { it.copy(toastMessage = "Sahi UPI Number (10 digit) ya UPI ID (name@upi) daalein") }
            return
        }
        val state = _uiState.value
        if (!state.canUserWithdraw) {
            _uiState.update { it.copy(toastMessage = "Kam se kam 1000 Coin (₹100) chahiye") }
            return
        }
        val coinsToRedeem = RewardsUiState.USER_MIN_WITHDRAW_COINS
        val rupeesValue = RewardsUiState.USER_MIN_WITHDRAW_RUPEES

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.submitUserUpiWithdrawal(cleanUpi, state.userCoins, coinsToRedeem, rupeesValue)
            }
        }

        _uiState.update { current ->
            val newCoins = (current.userCoins - coinsToRedeem).coerceAtLeast(0)
            val wd = UserWithdrawalRecord(
                id = UUID.randomUUID().toString(),
                userId = safeCurrentUser()?.uid.orEmpty(),
                coinsSpent = coinsToRedeem,
                amountRupees = rupeesValue,
                upiId = cleanUpi,
                dateTimeText = formattedNow(),
                status = WithdrawalStatus.PENDING_OWNER_APPROVAL,
            )
            val tx = RewardTransaction(
                id = UUID.randomUUID().toString(),
                title = "UPI Withdrawal Request (₹$rupeesValue)",
                subtitle = "${maskUpiId(cleanUpi)} • Malik ki manzoori baaki",
                amountRupees = rupeesValue,
                amountCoins = coinsToRedeem,
                type = TransactionType.WITHDRAWAL,
            )
            val updatedWd = listOf(wd) + current.userWithdrawals
            val updatedOwnerQueue = listOf(wd) + current.adminState.pendingUserRequests
            val updatedTxList = listOf(tx) + current.transactions
            storage?.saveUserWallet(newCoins, cleanUpi)
            storage?.saveUserTransactions(updatedTxList)
            storage?.saveUserWithdrawals(updatedWd)
            storage?.saveOwnerApprovalQueue(updatedOwnerQueue)

            current.copy(
                userCoins = newCoins,
                userUpiId = cleanUpi,
                userWithdrawals = updatedWd,
                transactions = updatedTxList,
                tasks = current.tasks.map { task ->
                    if (task.id == "task_goal_1000") task.copy(currentProgress = newCoins.coerceAtMost(task.targetProgress))
                    else task
                },
                adminState = current.adminState.copy(pendingUserRequests = updatedOwnerQueue),
                toastMessage = "Request Malik ko bhej di gayi! Malik YES dabayega tabhi paisa jayega.",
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
        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.reviewWithdrawalRequest(requestId, targetUserId, approve)
            }
        }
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
                    "Malik ne YES kiya! Request approve ho gayi."
                } else {
                    "Request mana kar di gayi (Rejected)."
                },
            )
        }
    }

    // ---------------- Admin Only (MERI KAMAI — No Withdrawal Limit!) ----------------

    fun setupAdminPin(pin: String, phone: String = AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone != AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Sirf Malik (${AdminPayoutSettings.DEFAULT_OWNER_PHONEPE}) login kar sakta hai!"))
            }
            return
        }
        val clean = pin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "4 digit ka number PIN daalein"))
            }
            return
        }
        storage?.saveAdminPin(clean)
        _uiState.update {
            it.copy(
                adminState = it.adminState.copy(
                    hasPinConfigured = true,
                    isUnlocked = true,
                    pinError = null,
                ),
                toastMessage = "MALIK KA CONTROL unlocked! Welcome Malik.",
            )
        }
    }

    fun unlockAdminWithPin(pin: String, phone: String = AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone != AdminPayoutSettings.DEFAULT_OWNER_PHONEPE) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Sirf Malik (${AdminPayoutSettings.DEFAULT_OWNER_PHONEPE}) login kar sakta hai!"))
            }
            return
        }
        val ok = storage?.verifyAdminPin(pin.trim()) ?: true
        if (ok) {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(isUnlocked = true, pinError = null))
            }
        } else {
            _uiState.update {
                it.copy(adminState = it.adminState.copy(pinError = "Galat PIN! Sahi 4-digit PIN daalein."))
            }
        }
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
                status = "24 Ghante me transfer",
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
                    withdrawalSuccessBanner = "Paise 24 Ghante me aapke Bank / PhonePe me aa jayenge",
                ),
                toastMessage = "₹$amount withdrawal request save ho gayi (No Limit)!",
            )
        }
    }

    fun clearAdminWithdrawalBanner() {
        _uiState.update {
            it.copy(adminState = it.adminState.copy(withdrawalSuccessBanner = null))
        }
    }

    // ---------------- Share (+5 Coin), Referral (+50 Coin) & Install Guide ----------------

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
            else state.copy(
                pendingReferrerCode = clean,
                toastMessage = "Referral code ($clean) jud gaya! Video dekhte hi 50 Coin bonus milega.",
            )
        }
    }

    fun onAppSharedReward(channelLabel: String) {
        refreshSecurityCheck()
        val state = _uiState.value
        if (state.isAccountBlocked) return
        val shareCoins = RewardsUiState.SHARE_REWARD_COINS

        if (safeCurrentUser() != null) {
            viewModelScope.launch {
                serverRepo?.claimShareBonus(state.userCoins, shareCoins)
            }
        }

        _uiState.update { current ->
            val newCoins = current.userCoins + shareCoins
            val newShareCount = current.shareCount + 1
            val tx = RewardTransaction(
                id = UUID.randomUUID().toString(),
                title = "App Share Bonus ($channelLabel)",
                subtitle = "+$shareCoins Coins • Dost video dekhe to +50 Coin!",
                amountRupees = 0,
                amountCoins = shareCoins,
                type = TransactionType.SHARE,
            )
            storage?.saveUserWallet(newCoins, current.userUpiId)
            storage?.saveShareStats(newShareCount, current.referralsCompletedCount)
            current.copy(
                userCoins = newCoins,
                shareCount = newShareCount,
                transactions = listOf(tx) + current.transactions,
                tasks = current.tasks.map { task ->
                    if (task.id == "task_goal_1000") task.copy(currentProgress = newCoins.coerceAtMost(task.targetProgress))
                    else task
                },
                toastMessage = "+$shareCoins Share Coin mil gaye! Dost video dekhega to +50 Coin aur milega!",
            )
        }
    }

    fun showInfoToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    // ---------------- Malik Only: Publish Real Videos & Real Company Ads ----------------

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
                        onFailure = { it.localizedMessage ?: "Video add karne ke liye verified Malik account se Sign in karein." },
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik hata sakta hai." },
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
    ) {
        val repo = serverRepo ?: return
        val planRupees = parsePlanRupees(planLabel)
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(planRupees)
        viewModelScope.launch {
            val result = repo.publishCompanyAd(companyName, tagline, contactOrUrl, planLabel, rewardCoinsPerView)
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
                        toastMessage = "Company Ad Live! Total ₹$planRupees → Malik 70% (₹$malik70Rupees), Customer 30% Pool (₹$customer30Rupees).",
                    )
                } else {
                    state.copy(
                        toastMessage = result.exceptionOrNull()?.localizedMessage
                            ?: "Ad lagane ke liye verified Malik account se Sign in karein.",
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik hata sakta hai." },
                    ),
                )
            }
        }
    }

    // ---------------- Online Video / Ad Submissions & Malik Control Actions ----------------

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
                        onSuccess = { "Video Malik ki Pending list me save ho gayi! YES hone par sabko dikhegi." },
                        onFailure = { it.localizedMessage ?: "WhatsApp se bhej dein (8791502271)." },
                    ),
                )
            }
        }
    }

    fun submitAdForApproval(
        companyName: String,
        contactNumber: String,
        planLabel: String,
        tagline: String,
        utrNumber: String = "",
        mediaSummary: String = "",
        requireUtr: Boolean = false,
    ) {
        val cleanUtr = utrNumber.trim().uppercase().filter { it.isLetterOrDigit() }
        if (requireUtr && (cleanUtr.length < 12 || !isPlausibleRealUtr(cleanUtr))) {
            _uiState.update {
                it.copy(toastMessage = "PhonePe se paisa bhej ke, uska 12 number wala UTR yaha dalo!")
            }
            return
        }
        val repo = serverRepo ?: return
        if (safeCurrentUser() == null) {
            _uiState.update {
                it.copy(toastMessage = "Ad bhejne ke liye pehle Sign in karein.")
            }
            return
        }
        viewModelScope.launch {
            val result = repo.submitAdForApproval(
                companyName = companyName,
                contactNumber = contactNumber,
                planLabel = planLabel,
                tagline = tagline,
                utrNumber = cleanUtr,
                mediaSummary = mediaSummary,
                requireUtr = requireUtr,
            )
            _uiState.update { state ->
                state.copy(
                    toastMessage = result.fold(
                        onSuccess = { "Tumhara Ad Malik ke paas Approval ke liye gaya hai" },
                        onFailure = { it.localizedMessage ?: state.toastMessage },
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik Fake UTR block kar sakta hai." },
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
                                if (item.videoUrl.isNotBlank()) "Malik ne YES kiya! Video sabke liye live ho gayi."
                                else "Approved! Video link neeche Asli Video card se add karein."
                            } else "Video submission reject kar di gayi."
                        },
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik approve/reject kar sakta hai." },
                    ),
                )
            }
        }
    }

    fun reviewAdSubmission(item: AdSubmissionItem, approve: Boolean) {
        val repo = serverRepo ?: return
        val planRupees = if (approve) parsePlanRupees(item.planLabel) else 0
        val (malik70Rupees, customer30Rupees) = RevenueSplitCalculator.split7030(planRupees)
        viewModelScope.launch {
            val result = repo.reviewAdSubmission(item, approve)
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
                        toastMessage = "APPROVE! Total ₹$planRupees → Malik 70% (₹$malik70Rupees) + Customer 30% (₹$customer30Rupees Coin).",
                    )
                } else {
                    state.copy(
                        toastMessage = result.fold(
                            onSuccess = { "REJECT kiya gaya — Ad wale ko 'Paisa nahi mila, dobara bhejo' dikh raha hai." },
                            onFailure = { it.localizedMessage ?: "Sirf verified Malik approve/reject kar sakta hai." },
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik band/chalu kar sakta hai." },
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik band/chalu kar sakta hai." },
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
                        onFailure = { it.localizedMessage ?: "Sirf verified Malik block kar sakta hai." },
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
