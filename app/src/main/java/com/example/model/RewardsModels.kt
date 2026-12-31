package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class MainTab {
    HOME,
    VIDEOS,
    TASKS,
    WALLET,
    ADMIN,
}

/**
 * Strictly entertainment-only categories requested by owner.
 * ZERO Bhakti, Puja, or Dharm categories allowed.
 */
enum class VideoCategory(val label: String) {
    ALL("Sabhi"),
    GAANE("Gaane"),
    NATAK("Natak"),
    COMEDY("Comedy"),
    ROMANCHAK("Romanchak"),
}

enum class HomeFeedCategory(
    val label: String,
    val searchQuery: String,
) {
    ALL("All", "trending hindi entertainment videos"),
    COMEDY("Comedy", "hindi comedy funny show"),
    MUSIC("Music", "new hindi bollywood music songs"),
    NEWS("News", "hindi news live today india"),
    CRICKET("Cricket", "cricket match highlights india"),
    MOVIES("Movies", "hindi movie action comedy scene"),
}

private val BLOCKED_CONTENT_KEYWORDS = listOf(
    "bhakti", "puja", "pooja", "dharm", "aarti", "bhajan", "mantra", "mandir", "temple", "religious",
)

fun isAllowedVideoContent(title: String, subtitle: String, artistOrHero: String): Boolean {
    val haystack = "$title $subtitle $artistOrHero".lowercase()
    return BLOCKED_CONTENT_KEYWORDS.none { keyword -> haystack.contains(keyword) }
}

/**
 * Coin & revenue accounting helper (10 Coins = ₹1).
 */
object RevenueSplitCalculator {
    const val MALIK_PERCENT = 70
    const val CUSTOMER_PERCENT = 30

    fun split7030(grossRupees: Int): Pair<Int, Int> {
        val safeGross = grossRupees.coerceAtLeast(0)
        val malik70 = (safeGross * MALIK_PERCENT) / 100
        val customer30 = safeGross - malik70
        return malik70 to customer30
    }

    /**
     * Silent automatic 70% Owner / 30% User coin split on earned coins.
     * Pair.first = Owner's 70% coins, Pair.second = User's 30% coins.
     */
    fun splitCoins7030(grossCoins: Int): Pair<Int, Int> {
        val safeGross = grossCoins.coerceAtLeast(0)
        if (safeGross == 0) return 0 to 0
        val owner70 = (safeGross * MALIK_PERCENT) / 100
        val user30 = safeGross - owner70
        return owner70 to user30
    }

    /**
     * Cumulative 70% Owner / 30% User coin split for small incremental coin ticks (e.g. +1 Coin / 10s).
     * Guarantees ownerDelta + userDelta == addGrossCoins with exact 70:30 ratio over every 10 coins.
     */
    fun splitCoins7030Cumulative(previousGrossCoins: Int, addGrossCoins: Int): Pair<Int, Int> {
        val safePrev = previousGrossCoins.coerceAtLeast(0)
        val safeAdd = addGrossCoins.coerceAtLeast(0)
        if (safeAdd == 0) return 0 to 0
        val newTotal = safePrev + safeAdd
        val prevUserTotal = (safePrev * CUSTOMER_PERCENT) / 100
        val newUserTotal = (newTotal * CUSTOMER_PERCENT) / 100
        val userDelta = (newUserTotal - prevUserTotal).coerceIn(0, safeAdd)
        val ownerDelta = safeAdd - userDelta
        return ownerDelta to userDelta
    }

    fun customerRupeesToCoins(rupees: Int): Int =
        rupees.coerceAtLeast(0) * RewardsUiState.COINS_PER_RUPEE
}

data class VideoItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val artistOrHero: String,
    val category: VideoCategory,
    val durationSec: Int = 10,
    val rewardCoins: Int = RewardsUiState.VIDEO_WATCH_REWARD_COINS,
    val isAd: Boolean = false,
    val adminAdRevenueRupees: Int = 0,
    val videoUrl: String = "",
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val active: Boolean = true,
    @DrawableRes val thumbnailRes: Int? = null,
    val isWatched: Boolean = false,
    val isSample: Boolean = false,
) {
    /** User rate: 100 Coin = ₹1 (1000 Coin = ₹10) */
    val rewardRupees: Int get() = rewardCoins / RewardsUiState.COINS_PER_RUPEE
}

data class VideoSubmissionItem(
    val id: String = "",
    val submitterUid: String = "",
    val title: String = "",
    val submitterName: String = "",
    val submitterPhone: String = "",
    val category: VideoCategory = VideoCategory.COMEDY,
    val videoUrl: String = "",
    val status: String = SubmissionStatus.PENDING,
    val dateTimeText: String = "",
)

data class AdSubmissionItem(
    val id: String = "",
    val submitterUid: String = "",
    val submitterName: String = "",
    val companyName: String = "",
    val contactNumber: String = "",
    val adType: String = "",
    val messageText: String = "",
    val planLabel: String = "Review Pending",
    val tagline: String = "",
    val utrNumber: String = "",
    val mediaSummary: String = "",
    val status: String = SubmissionStatus.PENDING_REVIEW,
    val dateTimeText: String = "",
    val paymentSubmittedAtText: String = "",
)

fun extractAdDurationDays(planLabel: String): Int = when {
    planLabel.contains("30 Din", ignoreCase = true) || planLabel.contains("30 day", ignoreCase = true) -> 30
    planLabel.contains("7 Din", ignoreCase = true) || planLabel.contains("7 day", ignoreCase = true) -> 7
    else -> 1
}

fun extractAdDaysLabel(planLabel: String): String = when {
    planLabel.contains("30 Din", ignoreCase = true) -> "30 Din"
    planLabel.contains("7 Din", ignoreCase = true) -> "7 Din"
    planLabel.contains("1 Din", ignoreCase = true) -> "1 Din"
    else -> planLabel.substringBefore("-").trim().ifBlank { "1 Din" }
}

fun extractAdPriceLabel(planLabel: String): String = when {
    planLabel.contains("9999") -> "₹9999"
    planLabel.contains("4999") -> "₹4999"
    planLabel.contains("1999") -> "₹1999"
    planLabel.contains("499") -> "₹499"
    else -> planLabel.substringAfter("-", "").trim().ifBlank { "₹499" }
}

fun computeAdExpiryEpochMs(durationDays: Int, startEpochMs: Long = System.currentTimeMillis()): Long {
    val safeDays = when (durationDays) {
        30 -> 30
        7 -> 7
        else -> 1
    }
    return startEpochMs + safeDays.toLong() * 24L * 60L * 60L * 1000L
}

data class ManagedUserRecord(
    val userId: String = "",
    val userCoins: Long = 0L,
    val videosWatchedCount: Long = 0L,
    val adsWatchedCount: Long = 0L,
    val userUpiId: String = "",
    val blocked: Boolean = false,
    val blockReason: String = "",
)

object SubmissionStatus {
    const val PENDING_REVIEW = "PENDING_REVIEW"
    const val PENDING = "PENDING"
    const val AWAITING_PAYMENT = "AWAITING_PAYMENT"
    const val PAYMENT_SUBMITTED = "PAYMENT_SUBMITTED"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val BLOCKED_FAKE_UTR = "BLOCKED_FAKE_UTR"
}

object AdPlacement {
    const val ALL = "ALL"
    const val HOME_SHORTS = "HOME_SHORTS"
    const val FEED_INLINE = "FEED_INLINE"
    const val AUTO_POPUP = "AUTO_POPUP"

    val allOptions: List<Pair<String, String>> = listOf(
        ALL to "Har Jagah",
        HOME_SHORTS to "Home Shorts",
        FEED_INLINE to "Video Feed",
        AUTO_POPUP to "Popup Ad",
    )

    fun labelFor(code: String): String =
        allOptions.firstOrNull { it.first == code }?.second ?: "Har Jagah"

    fun normalize(code: String): String =
        if (allOptions.any { it.first == code }) code else ALL
}

/**
 * Masks UPI IDs and phone numbers across UI/ledger rows so nobody else can see
 * full User UPI or Malik Payout UPI numbers.
 */
fun maskUpiId(raw: String): String {
    val clean = raw.trim()
    if (clean.isEmpty()) return ""
    val atIndex = clean.indexOf('@')
    if (atIndex > 0) {
        val local = clean.substring(0, atIndex)
        val domain = clean.substring(atIndex)
        return if (local.length <= 2) {
            "**$domain"
        } else {
            val stars = "*".repeat((local.length - 3).coerceIn(2, 6))
            "${local.take(2)}$stars${local.takeLast(1)}$domain"
        }
    }
    val digits = clean.filter(Char::isDigit)
    if (digits.length >= 6 && digits.length >= clean.length - 3) {
        val stars = "*".repeat((digits.length - 4).coerceIn(2, 6))
        return "${digits.take(2)}$stars${digits.takeLast(2)}"
    }
    return if (clean.length <= 4) "****" else "${clean.take(2)}***${clean.takeLast(2)}"
}

/**
 * Validates that a UPI / Bank UTR reference looks like a real 10–24 char alphanumeric ID
 * and rejects obvious fake, repeated, or sequential values.
 */
fun isPlausibleRealUtr(raw: String): Boolean {
    val clean = raw.trim().uppercase().filter { it.isLetterOrDigit() }
    if (clean.length !in 10..24) return false
    if (clean.toSet().size <= 2) return false
    val blockedTokens = listOf("FAKE", "TEST", "DEMO", "SAMPLE", "DUMMY", "ABCD", "XXXX", "NONE", "NULL")
    if (blockedTokens.any { clean.contains(it) }) return false
    val sequentialPatterns = listOf("0123456789", "1234567890", "9876543210", "0987654321")
    if (sequentialPatterns.any { clean.contains(it) }) return false
    return true
}

const val DUPLICATE_PAN_ERROR = "Ye PAN pehle se use ho raha hai"
private val PAN_REGEX = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")

fun normalizePanNumber(rawPan: String): String =
    rawPan.trim().uppercase().filter { it.isLetterOrDigit() }

fun isValidPanNumber(rawPan: String): Boolean {
    val clean = normalizePanNumber(rawPan)
    if (!PAN_REGEX.matches(clean)) return false
    if (clean.substring(0, 5).toSet().size <= 1) return false
    if (clean.substring(5, 9) == "0000") return false
    val blocked = listOf("FAKE", "TEST", "DEMO", "DUMMY", "XXXX", "NULL", "NONE")
    return blocked.none { clean.contains(it) }
}

fun maskPanNumber(rawPan: String): String {
    val clean = normalizePanNumber(rawPan)
    if (clean.length != 10) return "**********"
    return "${clean.take(2)}***${clean.substring(5)}"
}

fun normalizeHolderName(rawName: String): String =
    rawName.trim().replace(Regex("\\s+"), " ")

fun isValidHolderName(rawName: String): Boolean {
    val clean = normalizeHolderName(rawName)
    if (clean.length < 3 || clean.length > 80) return false
    val letterCount = clean.count { it.isLetter() }
    return letterCount >= 2 && clean.all { it.isLetter() || it == ' ' || it == '.' }
}

fun doHolderNamesMatch(panHolderName: String, bankOrUpiHolderName: String): Boolean {
    if (!isValidHolderName(panHolderName) || !isValidHolderName(bankOrUpiHolderName)) return false
    return normalizeHolderName(panHolderName).equals(
        normalizeHolderName(bankOrUpiHolderName),
        ignoreCase = true,
    )
}

data class VideoComment(
    val id: String,
    val videoId: String,
    val authorName: String,
    val text: String,
    val timeText: String,
)

enum class AdOwnerType(val label: String) {
    SELF("Mera Khud Ka Ad Dalna Hai"),
    OTHER("Kisi Aur Ka Ad Dalna Hai"),
}

data class RealCompanyAd(
    val id: String = "",
    val companyName: String = "",
    val tagline: String = "",
    val contactOrUrl: String = "",
    val mediaUrl: String = "",
    val planLabel: String = "1 Din - ₹499",
    val placement: String = AdPlacement.ALL,
    val durationDays: Int = 1,
    val expiresAtEpochMs: Long = 0L,
    val durationSec: Int = 30,
    val rewardCoinsPerView: Int = RewardsUiState.AD_WATCH_REWARD_COINS,
    val adminRevenuePerView: Int = RewardsUiState.GROSS_RUPEES_PER_AD_VIEW,
    val active: Boolean = true,
) {
    fun isExpiredAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtEpochMs > 0L && nowMs >= expiresAtEpochMs

    fun isLiveAt(nowMs: Long = System.currentTimeMillis()): Boolean =
        active && !isExpiredAt(nowMs)

    fun matchesPlacement(targetPlacement: String): Boolean {
        val normalized = AdPlacement.normalize(placement)
        return normalized == AdPlacement.ALL || normalized == targetPlacement
    }

    fun remainingDurationLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (expiresAtEpochMs <= 0L) return "$durationDays Din"
        val remainingMs = expiresAtEpochMs - nowMs
        if (remainingMs <= 0L) return "Samay Poora — Auto Band"
        val totalHours = (remainingMs + 3_599_999L) / 3_600_000L
        return if (totalHours >= 24L) {
            val days = totalHours / 24L
            val hrs = totalHours % 24L
            if (hrs > 0L) "$days din $hrs ghante baaki" else "$days din baaki"
        } else {
            "$totalHours ghante baaki"
        }
    }
}

data class RewardTask(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val currentProgress: Int,
    val targetProgress: Int,
    val isClaimed: Boolean = false,
    val targetTab: MainTab = MainTab.VIDEOS,
) {
    val isComplete: Boolean get() = currentProgress >= targetProgress
    val rewardRupees: Int get() = rewardCoins / RewardsUiState.COINS_PER_RUPEE
}

enum class TransactionType {
    DAILY_BONUS,
    VIDEO,
    AD,
    TASK,
    SHARE,
    REFERRAL,
    WITHDRAWAL,
}

data class RewardTransaction(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountRupees: Int,
    val amountCoins: Int = amountRupees * RewardsUiState.COINS_PER_RUPEE,
    val type: TransactionType,
)

data class AdminPayoutSettings(
    val ownerName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val upiOrPhonePe: String = DEFAULT_OWNER_PHONEPE,
) {
    companion object {
        const val DEFAULT_OWNER_PHONEPE = "8791502271"
        const val OWNER_UPI_AXL = "8791502271@axl"
    }
}

data class AdminWithdrawalRecord(
    val id: String,
    val amountRupees: Int,
    val dateTimeText: String,
    val destination: String,
    val status: String = "Pending Owner Payout",
)

data class UserWithdrawalRecord(
    val id: String,
    val userId: String = "",
    val coinsSpent: Int,
    val amountRupees: Int,
    val upiId: String,
    val maskedPan: String = "",
    val panHolderName: String = "",
    val bankAccountHolderName: String = "",
    val dateTimeText: String,
    val status: String = WithdrawalStatus.PENDING_OWNER_APPROVAL,
)

object WithdrawalStatus {
    const val PENDING_OWNER_APPROVAL = "PENDING_OWNER_APPROVAL"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

data class AdminState(
    val hasPinConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val pinError: String? = null,
    val todayAppOpens: Int = 0,
    val todayAdsWatched: Int = 0,
    val todayAdmobEarningRupees: Int = 0,
    val todayCompanyAdEarningRupees: Int = 0,
    val companyAdGrossRupees: Int = 0,
    val companyAdMalik70Rupees: Int = 0,
    val companyAdCustomer30Rupees: Int = 0,
    val videoGrossRupees: Int = 0,
    val videoMalik70Rupees: Int = 0,
    val videoCustomer30Rupees: Int = 0,
    val todayEarningRupees: Int = 0,
    val totalEarningRupees: Int = 0,
    val availableBalanceRupees: Int = 0,
    val payoutSettings: AdminPayoutSettings = AdminPayoutSettings(),
    val withdrawalHistory: List<AdminWithdrawalRecord> = emptyList(),
    val pendingUserRequests: List<UserWithdrawalRecord> = emptyList(),
    val pendingVideoSubmissions: List<VideoSubmissionItem> = emptyList(),
    val pendingAdSubmissions: List<AdSubmissionItem> = emptyList(),
    val allVideosForAdmin: List<VideoItem> = emptyList(),
    val managedUsers: List<ManagedUserRecord> = emptyList(),
    val withdrawalSuccessBanner: String? = null,
) {
    /** No minimum limit for Malik: ₹1, ₹100, ₹10000 — koi limit nahi! */
    val canWithdraw: Boolean get() = availableBalanceRupees > 0
    val totalMalik70KamaiRupees: Int
        get() = maxOf(totalEarningRupees, companyAdMalik70Rupees + videoMalik70Rupees)
    val pendingApprovalCount: Int
        get() = pendingUserRequests.count { it.status == WithdrawalStatus.PENDING_OWNER_APPROVAL }
    val pendingVideosCount: Int
        get() = pendingVideoSubmissions.count { it.status == SubmissionStatus.PENDING }
    val pendingAdsCount: Int
        get() = pendingAdSubmissions.count {
            it.status == SubmissionStatus.PENDING_REVIEW ||
                it.status == SubmissionStatus.PENDING ||
                it.status == SubmissionStatus.PAYMENT_SUBMITTED
        }
}

data class RewardsUiState(
    val showSplash: Boolean = true,
    val isOnline: Boolean = true,
    val isAppEnabled: Boolean = true,
    val minRequiredVersionCode: Int = 1,
    val currentAppVersionCode: Int = com.example.BuildConfig.VERSION_CODE,
    val isUpdatingAppEnabled: Boolean = false,
    val ownerPanelFeedback: String? = null,
    val isAuthReady: Boolean = false,
    val showAutoCompanyAd: Boolean = false,
    val autoAdCompletedOnce: Boolean = false,
    val deviceLockedToOtherAccount: Boolean = false,
    val isAccountBlocked: Boolean = false,
    val blockReason: String = "",
    val isVpnDetected: Boolean = false,
    val isFakeDeviceDetected: Boolean = false,
    val securityBlockMessage: String = "",
    val cooldownUntilEpochMs: Long = 0L,
    val cooldownRemainingSec: Long = 0L,
    val rewardedAdsWatchedToday: Int = 0,
    val rewardedCooldownUntilEpochMs: Long = 0L,
    val rewardedCooldownRemainingSec: Long = 0L,
    val isRewardedAdInProgress: Boolean = false,
    val recentVideosInLastMinute: Int = 0,
    val referralCode: String = "",
    val pendingReferrerCode: String = "",
    val referralRewardClaimedForSelf: Boolean = false,
    val shareCount: Int = 0,
    val referralsCompletedCount: Int = 0,
    val showInstallDialog: Boolean = false,
    val isServerSyncInProgress: Boolean = false,
    val serverSyncError: String? = null,
    val serverSyncStatus: String = "Login Required",
    val selectedTab: MainTab = MainTab.HOME,
    val userCoins: Int = 0,
    val goalRupees: Int = 1000,
    val userUpiId: String = "",
    val isSubmittingWithdrawal: Boolean = false,
    val userWithdrawals: List<UserWithdrawalRecord> = emptyList(),
    val dailyBonusClaimed: Boolean = false,
    val videosWatchedCount: Int = 0,
    val adsWatchedCount: Int = 0,
    val totalAppVideoViews: Long = 0L,
    val totalAppAdViews: Long = 0L,
    val totalUsersCount: Long = 0L,
    val onlineUsersCount: Long = 0L,
    val searchQuery: String = "",
    val youtubeSearchQuery: String = "",
    val youtubeSearchState: YouTubeSearchUiState = YouTubeSearchUiState.Idle,
    val youtubeFeedVideos: List<YouTubeVideoResult> = com.example.data.YouTubeSearchRepository.DEFAULT_FEED_VIDEOS,
    val youtubeNextPageToken: String = "",
    val selectedHomeFeedCategory: HomeFeedCategory = HomeFeedCategory.ALL,
    val isInitialFeedLoading: Boolean = false,
    val isLoadingMoreFeed: Boolean = false,
    val feedErrorMessage: String? = null,
    val loadMoreErrorMessage: String? = null,
    val activeYouTubeVideo: YouTubeVideoResult? = null,
    val selectedCategory: VideoCategory = VideoCategory.ALL,
    val activeVideo: VideoItem? = null,
    val pendingVideoAfterAd: VideoItem? = null,
    val activeCommentVideo: VideoItem? = null,
    val watchedVideoIds: Set<String> = emptySet(),
    val likedVideoIds: Set<String> = emptySet(),
    val subscribedChannels: Set<String> = emptySet(),
    val videoComments: Map<String, List<VideoComment>> = emptyMap(),
    val admobBannerId: String = "ca-app-pub-4921129563955917/2372802760",
    val admobInterstitialId: String = "ca-app-pub-4921129563955917/4839799954",
    val admobRewardedId: String = "ca-app-pub-4921129563955917/2488134639",
    val toastMessage: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val companyAds: List<RealCompanyAd> = emptyList(),
    val myAdSubmissions: List<AdSubmissionItem> = emptyList(),
    val tasks: List<RewardTask> = defaultRealTasks(),
    val transactions: List<RewardTransaction> = emptyList(),
    val adminState: AdminState = AdminState(),
) {
    /** Strict final rate: 100 Coin = ₹1 (1000 Coin = ₹10) */
    val isUpdateRequired: Boolean get() = currentAppVersionCode < minRequiredVersionCode
    val balanceRupees: Int get() = userCoins / COINS_PER_RUPEE
    val canUserWithdraw: Boolean get() = userCoins >= USER_MIN_WITHDRAW_COINS
    val coinsBlockedBySecurity: Boolean get() = false
    val isInVideoCooldown: Boolean get() = false
    val isInRewardedCooldown: Boolean get() = rewardedCooldownRemainingSec > 0L
    val activeCompanyAd: RealCompanyAd?
        get() = activePopupAd()

    fun activePopupAd(nowMs: Long = System.currentTimeMillis()): RealCompanyAd? =
        companyAds.firstOrNull { it.isLiveAt(nowMs) && it.matchesPlacement(AdPlacement.AUTO_POPUP) }

    fun activeInlineAd(nowMs: Long = System.currentTimeMillis()): RealCompanyAd? =
        companyAds.firstOrNull { it.isLiveAt(nowMs) && it.matchesPlacement(AdPlacement.FEED_INLINE) }

    fun activeShortsAds(nowMs: Long = System.currentTimeMillis()): List<RealCompanyAd> =
        companyAds.filter { it.isLiveAt(nowMs) && it.matchesPlacement(AdPlacement.HOME_SHORTS) }

    val adEarnedCoins: Int
        get() = transactions.filter { it.type == TransactionType.AD }.sumOf { it.amountCoins }
    val videoEarnedCoins: Int
        get() = transactions.filter { it.type == TransactionType.VIDEO }.sumOf { it.amountCoins }
    val totalEarnedCoins: Int
        get() = maxOf(
            userCoins,
            transactions.filter { it.type != TransactionType.WITHDRAWAL }.sumOf { it.amountCoins },
        )
    val adEarnedRupees: Int get() = adEarnedCoins / COINS_PER_RUPEE
    val videoEarnedRupees: Int get() = videoEarnedCoins / COINS_PER_RUPEE
    val totalEarnedRupees: Int get() = totalEarnedCoins / COINS_PER_RUPEE

    companion object {
        const val COINS_PER_RUPEE = 100
        const val USER_MIN_WITHDRAW_COINS = 1000
        const val USER_MIN_WITHDRAW_RUPEES = 10
        const val AUTO_COMPANY_AD_SECONDS = 30
        const val GROSS_RUPEES_PER_AD_VIEW = 10
        const val GROSS_RUPEES_PER_VIDEO_VIEW = 10
        const val REWARDED_AD_COINS = 20
        const val AD_WATCH_REWARD_COINS = REWARDED_AD_COINS
        const val REWARDED_AD_COOLDOWN_MS = 30_000L
        const val REWARDED_AD_BUTTON_LABEL = "20 Ad Dekho, Har Ad Par 20 Coin Lo"
        const val REWARDED_AD_UNAVAILABLE_MESSAGE = "Ad abhi nahi aaya, thodi der baad try karo"
        const val VIDEO_WATCH_REWARD_COINS = 0
        const val ADMOB_ESTIMATED_OWNER_RUPEES_PER_AD = 7
        const val SHARE_REWARD_COINS = 0
        const val REFERRAL_VIDEO_REWARD_COINS = 0
    }
}

private fun defaultRealTasks(): List<RewardTask> = listOf(
    RewardTask(
        id = "task_watch_real_ad",
        title = "Rewarded Ad Dekho (+20 Coins)",
        description = "Ad poora dekhne par aapko 20 Reward Coins milte hain",
        rewardCoins = RewardsUiState.REWARDED_AD_COINS,
        currentProgress = 0,
        targetProgress = 1,
        targetTab = MainTab.HOME,
    ),
    RewardTask(
        id = "task_goal_1000",
        title = "1000 Coin Milestone",
        description = "Company Ad dekh kar 1000 Coin poore karo",
        rewardCoins = 0,
        currentProgress = 0,
        targetProgress = 1000,
        targetTab = MainTab.WALLET,
    ),
)
