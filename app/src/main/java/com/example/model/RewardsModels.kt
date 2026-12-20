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

private val BLOCKED_CONTENT_KEYWORDS = listOf(
    "bhakti", "puja", "pooja", "dharm", "aarti", "bhajan", "mantra", "mandir", "temple", "religious",
)

fun isAllowedVideoContent(title: String, subtitle: String, artistOrHero: String): Boolean {
    val haystack = "$title $subtitle $artistOrHero".lowercase()
    return BLOCKED_CONTENT_KEYWORDS.none { keyword -> haystack.contains(keyword) }
}

/**
 * Automatic, tamper-proof YouTube-style 70/30 revenue split calculator.
 * Example: ₹1000 -> ₹700 Malik (70%), ₹300 Customer Coin Pool (30% = 3000 Coins at 10 Coins = ₹1).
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
    /** User rate: 1000 Coin = ₹100 (10 Coins = ₹1) */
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
    val companyName: String = "",
    val contactNumber: String = "",
    val planLabel: String = "7 Din - ₹1999",
    val tagline: String = "",
    val utrNumber: String = "",
    val mediaSummary: String = "",
    val status: String = SubmissionStatus.PENDING,
    val dateTimeText: String = "",
)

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
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val BLOCKED_FAKE_UTR = "BLOCKED_FAKE_UTR"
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
    val planLabel: String = "1 Din ka Ad - ₹499",
    val durationSec: Int = 30,
    val rewardCoinsPerView: Int = RewardsUiState.AD_WATCH_REWARD_COINS,
    val adminRevenuePerView: Int = RewardsUiState.GROSS_RUPEES_PER_AD_VIEW,
    val active: Boolean = true,
)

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
    val status: String = "24 Ghante me transfer",
)

data class UserWithdrawalRecord(
    val id: String,
    val userId: String = "",
    val coinsSpent: Int,
    val amountRupees: Int,
    val upiId: String,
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
        get() = pendingAdSubmissions.count { it.status == SubmissionStatus.PENDING }
}

data class RewardsUiState(
    val showSplash: Boolean = true,
    val isOnline: Boolean = true,
    val isAppPublished: Boolean = false,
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
    val recentVideosInLastMinute: Int = 0,
    val referralCode: String = "",
    val pendingReferrerCode: String = "",
    val referralRewardClaimedForSelf: Boolean = false,
    val shareCount: Int = 0,
    val referralsCompletedCount: Int = 0,
    val showInstallDialog: Boolean = false,
    val serverSyncStatus: String = "Server Live",
    val selectedTab: MainTab = MainTab.HOME,
    val userCoins: Int = 0,
    val goalRupees: Int = 1000,
    val userUpiId: String = "",
    val userWithdrawals: List<UserWithdrawalRecord> = emptyList(),
    val dailyBonusClaimed: Boolean = false,
    val videosWatchedCount: Int = 0,
    val adsWatchedCount: Int = 0,
    val totalAppVideoViews: Long = 0L,
    val totalAppAdViews: Long = 0L,
    val streakDays: Int = 0,
    val searchQuery: String = "",
    val selectedCategory: VideoCategory = VideoCategory.ALL,
    val activeVideo: VideoItem? = null,
    val pendingVideoAfterAd: VideoItem? = null,
    val activeCommentVideo: VideoItem? = null,
    val watchedVideoIds: Set<String> = emptySet(),
    val likedVideoIds: Set<String> = emptySet(),
    val subscribedChannels: Set<String> = emptySet(),
    val videoComments: Map<String, List<VideoComment>> = emptyMap(),
    val admobBannerId: String = "CA-APP-PUB-XXXX",
    val admobInterstitialId: String = "CA-APP-PUB-XXXX",
    val toastMessage: String? = null,
    val videos: List<VideoItem> = defaultSampleVideos(),
    val companyAds: List<RealCompanyAd> = emptyList(),
    val myAdSubmissions: List<AdSubmissionItem> = emptyList(),
    val tasks: List<RewardTask> = defaultRealTasks(),
    val transactions: List<RewardTransaction> = emptyList(),
    val adminState: AdminState = AdminState(),
) {
    /** Strict final rate: 1000 Coin = ₹100 (10 Coins = ₹1) */
    val balanceRupees: Int get() = userCoins / COINS_PER_RUPEE
    val canUserWithdraw: Boolean get() = userCoins >= USER_MIN_WITHDRAW_COINS
    val coinsBlockedBySecurity: Boolean get() = false
    val isInVideoCooldown: Boolean get() = cooldownRemainingSec > 0L
    val activeCompanyAd: RealCompanyAd? get() = companyAds.firstOrNull { it.active }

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
        const val COINS_PER_RUPEE = 10
        const val USER_MIN_WITHDRAW_COINS = 1000
        const val USER_MIN_WITHDRAW_RUPEES = 100
        const val AUTO_COMPANY_AD_SECONDS = 30
        const val GROSS_RUPEES_PER_AD_VIEW = 10
        const val GROSS_RUPEES_PER_VIDEO_VIEW = 10
        const val AD_WATCH_REWARD_COINS = 30
        const val VIDEO_WATCH_REWARD_COINS = 30
        const val ADMOB_ESTIMATED_OWNER_RUPEES_PER_AD = 7
        const val SPEED_LIMIT_MAX_VIDEOS = 10
        const val SPEED_LIMIT_WINDOW_MS = 60_000L
        const val SPEED_LIMIT_COOLDOWN_MS = 3_600_000L
        const val SHARE_REWARD_COINS = 5
        const val REFERRAL_VIDEO_REWARD_COINS = 50
    }
}

private fun defaultRealTasks(): List<RewardTask> = listOf(
    RewardTask(
        id = "task_watch_real_ad",
        title = "Company Ad Dekho (30% Hissa)",
        description = "Ad se aaye paise ka 30% dekhne wale Customer ko Coin me milta hai",
        rewardCoins = RewardsUiState.AD_WATCH_REWARD_COINS,
        currentProgress = 0,
        targetProgress = 1,
        targetTab = MainTab.HOME,
    ),
    RewardTask(
        id = "task_watch_real_video",
        title = "Video Dekho (30% Hissa)",
        description = "Har Video ki kamai ka 30% tumko Coin me milega (1 Video = 1 Baar)",
        rewardCoins = RewardsUiState.VIDEO_WATCH_REWARD_COINS,
        currentProgress = 0,
        targetProgress = 1,
        targetTab = MainTab.VIDEOS,
    ),
    RewardTask(
        id = "task_goal_1000",
        title = "1000 Coin (₹100) Milestone",
        description = "Ad aur Video dekh kar 1000 Coin (₹100) poore karo",
        rewardCoins = 0,
        currentProgress = 0,
        targetProgress = 1000,
        targetTab = MainTab.WALLET,
    ),
)

fun defaultSampleVideos(): List<VideoItem> = listOf(
    VideoItem(
        id = "sample_gaane_1",
        title = "Desi Beats Superhit Gaana",
        subtitle = "Naya Hit Gaana — 30% Kamai Customer Ko",
        artistOrHero = "Desi Beats Studio",
        category = VideoCategory.GAANE,
        durationSec = 10,
        rewardCoins = RewardsUiState.VIDEO_WATCH_REWARD_COINS,
        viewCount = 124L,
        likeCount = 18L,
        commentCount = 2L,
        thumbnailRes = R.drawable.img_thumb_music_1797667967000,
        isSample = true,
    ),
    VideoItem(
        id = "sample_natak_2",
        title = "Parivar Aur Pyar — Asli Natak",
        subtitle = "Dil Chhu Lene Wala Natak — 30% Kamai Customer Ko",
        artistOrHero = "Rangmanch Natak Group",
        category = VideoCategory.NATAK,
        durationSec = 10,
        rewardCoins = RewardsUiState.VIDEO_WATCH_REWARD_COINS,
        viewCount = 96L,
        likeCount = 14L,
        commentCount = 1L,
        thumbnailRes = R.drawable.img_hero_rewards_1797667946815,
        isSample = true,
    ),
    VideoItem(
        id = "sample_comedy_3",
        title = "Desi Bhai Ka Full Comedy Tadka",
        subtitle = "Nonstop Comedy — 30% Kamai Customer Ko",
        artistOrHero = "Hasya Samrat Comedy",
        category = VideoCategory.COMEDY,
        durationSec = 10,
        rewardCoins = RewardsUiState.VIDEO_WATCH_REWARD_COINS,
        viewCount = 182L,
        likeCount = 27L,
        commentCount = 4L,
        thumbnailRes = R.drawable.img_thumb_cricket_1797667966058,
        isSample = true,
    ),
)
