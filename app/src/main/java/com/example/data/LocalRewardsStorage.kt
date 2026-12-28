package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AdminPayoutSettings
import com.example.model.AdminWithdrawalRecord
import com.example.model.RewardTransaction
import com.example.model.TransactionType
import com.example.model.UserWithdrawalRecord
import com.example.model.WithdrawalStatus
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class PendingOwnerCoinEvent(
    val id: String,
    val ownerCoins: Int,
    val userCoins: Int,
    val sourceType: String,
)

class LocalRewardsStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * One-time cleanup: wipes old AI/demo seeded numbers (450 coins, 128 opens, 342 ads, ₹520 demo withdrawal)
     * while preserving owner PIN, Bank/PhonePe settings (8791502271), UPI, and referral code.
     */
    fun migrateToRealModeIfNeeded() {
        if (prefs.getBoolean(KEY_REAL_MODE_MIGRATED, false)) return
        prefs.edit()
            .putInt(KEY_USER_COINS, 0)
            .putInt(KEY_TODAY_OPENS, 0)
            .putInt(KEY_TODAY_ADS, 0)
            .putInt(KEY_TODAY_EARNING, 0)
            .putInt(KEY_TOTAL_EARNING, 0)
            .putInt(KEY_ADMIN_AVAILABLE, 0)
            .putInt(KEY_LOCAL_VIDEO_VIEWS, 0)
            .putInt(KEY_LOCAL_AD_VIEWS, 0)
            .remove(KEY_ADMIN_WITHDRAWALS)
            .putBoolean(KEY_REAL_MODE_MIGRATED, true)
            .apply()
    }

    fun saveLocalViewCounts(videoViews: Int, adViews: Int) {
        prefs.edit()
            .putInt(KEY_LOCAL_VIDEO_VIEWS, videoViews)
            .putInt(KEY_LOCAL_AD_VIEWS, adViews)
            .apply()
    }

    fun loadLocalVideoViews(): Int = prefs.getInt(KEY_LOCAL_VIDEO_VIEWS, 0)
    fun loadLocalAdViews(): Int = prefs.getInt(KEY_LOCAL_AD_VIEWS, 0)

    fun saveAdminPin(pin: String) {
        saveAdminPassword(pin)
    }

    fun hasAdminPin(): Boolean = hasAdminPassword()

    fun verifyAdminPin(pin: String): Boolean = verifyAdminPassword(pin)

    fun saveAdminPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHexString()
        val digest = sha256("$salt:$password")
        prefs.edit().putString(KEY_ADMIN_PIN_HASH, "$salt:$digest").apply()
    }

    fun hasAdminPassword(): Boolean = !prefs.getString(KEY_ADMIN_PIN_HASH, null).isNullOrBlank()

    fun verifyAdminPassword(password: String): Boolean {
        val stored = prefs.getString(KEY_ADMIN_PIN_HASH, null) ?: return false
        return if (stored.contains(':')) {
            val parts = stored.split(':', limit = 2)
            if (parts.size != 2) return false
            val candidate = sha256("${parts[0]}:$password")
            MessageDigest.isEqual(parts[1].toByteArray(), candidate.toByteArray())
        } else {
            // Backward compatibility with legacy unsalted SHA-256 PIN hash
            val candidate = sha256(password)
            MessageDigest.isEqual(stored.toByteArray(), candidate.toByteArray())
        }
    }

    fun changeAdminPassword(currentPassword: String, newPassword: String): Boolean {
        if (!verifyAdminPassword(currentPassword)) return false
        if (newPassword.trim().length < 4) return false
        saveAdminPassword(newPassword)
        return true
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }

    fun savePayoutSettings(settings: AdminPayoutSettings) {
        prefs.edit()
            .putString(KEY_OWNER_NAME, settings.ownerName.trim())
            .putString(KEY_BANK_ACCOUNT, settings.bankAccountNumber.trim())
            .putString(KEY_IFSC_CODE, settings.ifscCode.trim().uppercase())
            .putString(KEY_UPI_PHONEPE, settings.upiOrPhonePe.trim())
            .apply()
    }

    fun loadPayoutSettings(): AdminPayoutSettings = AdminPayoutSettings(
        ownerName = prefs.getString(KEY_OWNER_NAME, "") ?: "",
        bankAccountNumber = prefs.getString(KEY_BANK_ACCOUNT, "") ?: "",
        ifscCode = prefs.getString(KEY_IFSC_CODE, "") ?: "",
        upiOrPhonePe = prefs.getString(KEY_UPI_PHONEPE, AdminPayoutSettings.DEFAULT_OWNER_PHONEPE)
            ?.ifBlank { AdminPayoutSettings.DEFAULT_OWNER_PHONEPE }
            ?: AdminPayoutSettings.DEFAULT_OWNER_PHONEPE,
    )

    fun saveAdminStats(
        todayOpens: Int,
        todayAds: Int,
        todayEarning: Int,
        totalEarning: Int,
        availableBalance: Int,
    ) {
        prefs.edit()
            .putInt(KEY_TODAY_OPENS, todayOpens)
            .putInt(KEY_TODAY_ADS, todayAds)
            .putInt(KEY_TODAY_EARNING, todayEarning)
            .putInt(KEY_TOTAL_EARNING, totalEarning)
            .putInt(KEY_ADMIN_AVAILABLE, availableBalance)
            .apply()
    }

    fun loadAdminOpens(defaultValue: Int): Int = prefs.getInt(KEY_TODAY_OPENS, defaultValue)
    fun loadAdminAds(defaultValue: Int): Int = prefs.getInt(KEY_TODAY_ADS, defaultValue)
    fun loadAdminTodayEarning(defaultValue: Int): Int = prefs.getInt(KEY_TODAY_EARNING, defaultValue)
    fun loadAdminTotalEarning(defaultValue: Int): Int = prefs.getInt(KEY_TOTAL_EARNING, defaultValue)
    fun loadAdminAvailable(defaultValue: Int): Int = prefs.getInt(KEY_ADMIN_AVAILABLE, defaultValue)

    fun saveRevenueBreakdown(admobToday: Int, companyAdToday: Int) {
        prefs.edit()
            .putInt(KEY_TODAY_ADMOB_EARNING, admobToday)
            .putInt(KEY_TODAY_COMPANY_EARNING, companyAdToday)
            .apply()
    }

    fun loadTodayAdmobEarning(): Int = prefs.getInt(KEY_TODAY_ADMOB_EARNING, 0)
    fun loadTodayCompanyAdEarning(): Int = prefs.getInt(KEY_TODAY_COMPANY_EARNING, 0)

    fun saveRevenue7030Breakdown(
        companyAdGross: Int,
        companyAdMalik70: Int,
        companyAdCustomer30: Int,
        videoGross: Int,
        videoMalik70: Int,
        videoCustomer30: Int,
    ) {
        prefs.edit()
            .putInt(KEY_COMPANY_AD_GROSS, companyAdGross)
            .putInt(KEY_COMPANY_AD_MALIK_70, companyAdMalik70)
            .putInt(KEY_COMPANY_AD_CUSTOMER_30, companyAdCustomer30)
            .putInt(KEY_VIDEO_GROSS, videoGross)
            .putInt(KEY_VIDEO_MALIK_70, videoMalik70)
            .putInt(KEY_VIDEO_CUSTOMER_30, videoCustomer30)
            .apply()
    }

    fun loadCompanyAdGross(): Int = prefs.getInt(KEY_COMPANY_AD_GROSS, 0)
    fun loadCompanyAdMalik70(): Int = prefs.getInt(KEY_COMPANY_AD_MALIK_70, 0)
    fun loadCompanyAdCustomer30(): Int = prefs.getInt(KEY_COMPANY_AD_CUSTOMER_30, 0)
    fun loadVideoGross(): Int = prefs.getInt(KEY_VIDEO_GROSS, 0)
    fun loadVideoMalik70(): Int = prefs.getInt(KEY_VIDEO_MALIK_70, 0)
    fun loadVideoCustomer30(): Int = prefs.getInt(KEY_VIDEO_CUSTOMER_30, 0)

    private fun isLegacyOrInvalidAdUnitId(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isBlank() ||
            Regex("x{4}", RegexOption.IGNORE_CASE).containsMatchIn(trimmed) ||
            trimmed.contains("3940256099942544") ||
            trimmed.contains("1284604883")
    }

    fun saveAdMobIds(
        bannerId: String,
        interstitialId: String,
        rewardedId: String = "ca-app-pub-4921129563955917/2488134639",
    ) {
        val cleanBanner = bannerId.trim().takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/2372802760"
        val cleanInterstitial = interstitialId.trim().takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/4839799954"
        val cleanRewarded = rewardedId.trim().takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/2488134639"
        prefs.edit()
            .putString(KEY_ADMOB_BANNER_ID, cleanBanner)
            .putString(KEY_ADMOB_INTERSTITIAL_ID, cleanInterstitial)
            .putString(KEY_ADMOB_REWARDED_ID, cleanRewarded)
            .apply()
    }

    fun loadAdMobBannerId(): String =
        prefs.getString(KEY_ADMOB_BANNER_ID, "ca-app-pub-4921129563955917/2372802760")
            ?.trim()
            ?.takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/2372802760"

    fun loadAdMobInterstitialId(): String =
        prefs.getString(KEY_ADMOB_INTERSTITIAL_ID, "ca-app-pub-4921129563955917/4839799954")
            ?.trim()
            ?.takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/4839799954"

    fun loadAdMobRewardedId(): String =
        prefs.getString(KEY_ADMOB_REWARDED_ID, "ca-app-pub-4921129563955917/2488134639")
            ?.trim()
            ?.takeUnless(::isLegacyOrInvalidAdUnitId)
            ?: "ca-app-pub-4921129563955917/2488134639"

    fun saveAdminWithdrawals(records: List<AdminWithdrawalRecord>) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("amountRupees", rec.amountRupees)
                    .put("dateTimeText", rec.dateTimeText)
                    .put("destination", rec.destination)
                    .put("status", rec.status),
            )
        }
        prefs.edit().putString(KEY_ADMIN_WITHDRAWALS, arr.toString()).apply()
    }

    fun loadAdminWithdrawals(fallback: List<AdminWithdrawalRecord>): List<AdminWithdrawalRecord> {
        val raw = prefs.getString(KEY_ADMIN_WITHDRAWALS, null) ?: return fallback
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AdminWithdrawalRecord(
                            id = obj.getString("id"),
                            amountRupees = obj.getInt("amountRupees"),
                            dateTimeText = obj.getString("dateTimeText"),
                            destination = obj.getString("destination"),
                            status = obj.optString("status", "Pending Owner Payout"),
                        ),
                    )
                }
            }
        }.getOrDefault(fallback)
    }

    fun saveUserWallet(userCoins: Int, upiId: String) {
        prefs.edit()
            .putInt(KEY_USER_COINS, userCoins)
            .putString(KEY_USER_UPI, upiId.trim())
            .apply()
    }

    fun loadUserCoins(defaultValue: Int): Int = prefs.getInt(KEY_USER_COINS, defaultValue)
    fun loadUserUpi(): String = prefs.getString(KEY_USER_UPI, "") ?: ""

    fun saveUserTransactions(records: List<RewardTransaction>) {
        val arr = JSONArray()
        records.take(100).forEach { tx ->
            arr.put(
                JSONObject()
                    .put("id", tx.id)
                    .put("title", tx.title)
                    .put("subtitle", tx.subtitle)
                    .put("amountRupees", tx.amountRupees)
                    .put("amountCoins", tx.amountCoins)
                    .put("type", tx.type.name),
            )
        }
        prefs.edit().putString(KEY_USER_TRANSACTIONS, arr.toString()).apply()
    }

    fun loadUserTransactions(): List<RewardTransaction> {
        val raw = prefs.getString(KEY_USER_TRANSACTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val txType = enumValues<TransactionType>()
                        .firstOrNull { it.name == obj.optString("type", "VIDEO") }
                        ?: TransactionType.VIDEO
                    add(
                        RewardTransaction(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            subtitle = obj.getString("subtitle"),
                            amountRupees = obj.getInt("amountRupees"),
                            amountCoins = obj.getInt("amountCoins"),
                            type = txType,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveUserWithdrawals(records: List<UserWithdrawalRecord>) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("userId", rec.userId)
                    .put("coinsSpent", rec.coinsSpent)
                    .put("amountRupees", rec.amountRupees)
                    .put("upiId", rec.upiId)
                    .put("maskedPan", rec.maskedPan)
                    .put("panHolderName", rec.panHolderName)
                    .put("bankAccountHolderName", rec.bankAccountHolderName)
                    .put("dateTimeText", rec.dateTimeText)
                    .put("status", rec.status),
            )
        }
        prefs.edit().putString(KEY_USER_WITHDRAWALS, arr.toString()).apply()
    }

    fun loadUserWithdrawals(): List<UserWithdrawalRecord> {
        val raw = prefs.getString(KEY_USER_WITHDRAWALS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        UserWithdrawalRecord(
                            id = obj.getString("id"),
                            userId = obj.optString("userId", ""),
                            coinsSpent = obj.getInt("coinsSpent"),
                            amountRupees = obj.getInt("amountRupees"),
                            upiId = obj.getString("upiId"),
                            maskedPan = obj.optString("maskedPan", ""),
                            panHolderName = obj.optString("panHolderName", ""),
                            bankAccountHolderName = obj.optString("bankAccountHolderName", ""),
                            dateTimeText = obj.getString("dateTimeText"),
                            status = obj.optString("status", WithdrawalStatus.PENDING_OWNER_APPROVAL),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveVideoWatchTimestamps(timestamps: List<Long>) {
        val arr = JSONArray()
        timestamps.forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_VIDEO_TIMESTAMPS, arr.toString()).apply()
    }

    fun loadVideoWatchTimestamps(): List<Long> {
        val raw = prefs.getString(KEY_RECENT_VIDEO_TIMESTAMPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getLong(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCooldownUntil(epochMs: Long) {
        prefs.edit().putLong(KEY_COOLDOWN_UNTIL_MS, epochMs).apply()
    }

    fun loadCooldownUntil(): Long = prefs.getLong(KEY_COOLDOWN_UNTIL_MS, 0L)

    fun loadRewardedAdsWatchedToday(todayDate: String): Int {
        val storedDate = prefs.getString(KEY_REWARDED_AD_DATE, "") ?: ""
        if (storedDate != todayDate) {
            prefs.edit()
                .putString(KEY_REWARDED_AD_DATE, todayDate)
                .putInt(KEY_REWARDED_AD_TODAY_COUNT, 0)
                .apply()
            return 0
        }
        return prefs.getInt(KEY_REWARDED_AD_TODAY_COUNT, 0).coerceAtLeast(0)
    }

    fun saveRewardedAdsWatchedToday(todayDate: String, count: Int) {
        prefs.edit()
            .putString(KEY_REWARDED_AD_DATE, todayDate)
            .putInt(KEY_REWARDED_AD_TODAY_COUNT, count.coerceAtLeast(0))
            .apply()
    }

    fun saveRewardedCooldownUntil(epochMs: Long) {
        prefs.edit().putLong(KEY_REWARDED_COOLDOWN_UNTIL_MS, epochMs).apply()
    }

    fun loadRewardedCooldownUntil(): Long = prefs.getLong(KEY_REWARDED_COOLDOWN_UNTIL_MS, 0L)

    fun saveOwnerApprovalQueue(records: List<UserWithdrawalRecord>) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("id", rec.id)
                    .put("userId", rec.userId)
                    .put("coinsSpent", rec.coinsSpent)
                    .put("amountRupees", rec.amountRupees)
                    .put("upiId", rec.upiId)
                    .put("maskedPan", rec.maskedPan)
                    .put("panHolderName", rec.panHolderName)
                    .put("bankAccountHolderName", rec.bankAccountHolderName)
                    .put("dateTimeText", rec.dateTimeText)
                    .put("status", rec.status),
            )
        }
        prefs.edit().putString(KEY_OWNER_APPROVAL_QUEUE, arr.toString()).apply()
    }

    fun loadOwnerApprovalQueue(): List<UserWithdrawalRecord> {
        val raw = prefs.getString(KEY_OWNER_APPROVAL_QUEUE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        UserWithdrawalRecord(
                            id = obj.getString("id"),
                            userId = obj.optString("userId", ""),
                            coinsSpent = obj.getInt("coinsSpent"),
                            amountRupees = obj.getInt("amountRupees"),
                            upiId = obj.getString("upiId"),
                            maskedPan = obj.optString("maskedPan", ""),
                            panHolderName = obj.optString("panHolderName", ""),
                            bankAccountHolderName = obj.optString("bankAccountHolderName", ""),
                            dateTimeText = obj.getString("dateTimeText"),
                            status = obj.optString("status", WithdrawalStatus.PENDING_OWNER_APPROVAL),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getOrCreateReferralCode(): String {
        val existing = prefs.getString(KEY_REFERRAL_CODE, null)
        if (!existing.isNullOrBlank()) return existing
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val generated = "VDPK" + (1..4).map { chars.random() }.joinToString("")
        prefs.edit().putString(KEY_REFERRAL_CODE, generated).apply()
        return generated
    }

    fun savePendingReferrerCode(code: String) {
        if (code.isNotBlank() && prefs.getString(KEY_PENDING_REFERRER, "").isNullOrBlank()) {
            prefs.edit().putString(KEY_PENDING_REFERRER, code.trim().uppercase()).apply()
        }
    }

    fun loadPendingReferrerCode(): String = prefs.getString(KEY_PENDING_REFERRER, "") ?: ""

    fun markReferralRewardClaimedForSelf() {
        prefs.edit().putBoolean(KEY_REFERRAL_SELF_CLAIMED, true).apply()
    }

    fun isReferralRewardClaimedForSelf(): Boolean = prefs.getBoolean(KEY_REFERRAL_SELF_CLAIMED, false)

    fun saveShareStats(shareCount: Int, referralsCompleted: Int) {
        prefs.edit()
            .putInt(KEY_SHARE_COUNT, shareCount)
            .putInt(KEY_REFERRALS_COMPLETED, referralsCompleted)
            .apply()
    }

    fun loadShareCount(): Int = prefs.getInt(KEY_SHARE_COUNT, 0)
    fun loadReferralsCompleted(): Int = prefs.getInt(KEY_REFERRALS_COMPLETED, 0)

    fun saveLikedVideoIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_LIKED_VIDEOS, ids).apply()
    }

    fun loadLikedVideoIds(): Set<String> =
        prefs.getStringSet(KEY_LIKED_VIDEOS, emptySet())?.toSet() ?: emptySet()

    fun saveSubscribedChannels(channels: Set<String>) {
        prefs.edit().putStringSet(KEY_SUBSCRIBED_CHANNELS, channels).apply()
    }

    fun loadSubscribedChannels(): Set<String> =
        prefs.getStringSet(KEY_SUBSCRIBED_CHANNELS, emptySet())?.toSet() ?: emptySet()

    fun savePanOwner(panHash: String, ownerUid: String) {
        if (panHash.isBlank() || ownerUid.isBlank()) return
        val map = runCatching {
            JSONObject(prefs.getString(KEY_PAN_REGISTRY, null) ?: "{}")
        }.getOrDefault(JSONObject())
        if (!map.has(panHash)) {
            map.put(panHash, ownerUid)
            prefs.edit().putString(KEY_PAN_REGISTRY, map.toString()).apply()
        }
    }

    fun loadPanOwner(panHash: String): String? {
        if (panHash.isBlank()) return null
        val raw = prefs.getString(KEY_PAN_REGISTRY, null) ?: return null
        return runCatching {
            val map = JSONObject(raw)
            map.optString(panHash, "").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun saveAppEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_ENABLED, enabled).apply()
    }

    fun loadAppEnabled(defaultValue: Boolean = true): Boolean =
        prefs.getBoolean(KEY_APP_ENABLED, defaultValue)

    fun saveMinVersionCode(versionCode: Int) {
        prefs.edit().putInt(KEY_MIN_VERSION_CODE, versionCode.coerceAtLeast(1)).apply()
    }

    fun loadMinVersionCode(defaultValue: Int = 1): Int =
        prefs.getInt(KEY_MIN_VERSION_CODE, defaultValue).coerceAtLeast(1)

    fun saveWatchedVideoIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_WATCHED_VIDEOS, ids).apply()
    }

    fun loadWatchedVideoIds(): Set<String> =
        prefs.getStringSet(KEY_WATCHED_VIDEOS, emptySet())?.toSet() ?: emptySet()

    fun saveBoundUid(uid: String) {
        if (uid.isNotBlank() && prefs.getString(KEY_BOUND_UID, "").isNullOrBlank()) {
            prefs.edit().putString(KEY_BOUND_UID, uid).apply()
        }
    }

    fun loadBoundUid(): String = prefs.getString(KEY_BOUND_UID, "") ?: ""

    fun markDeviceDualAccountBlocked(reason: String) {
        prefs.edit()
            .putBoolean(KEY_DEVICE_DUAL_BLOCKED, true)
            .putString(KEY_DEVICE_DUAL_REASON, reason)
            .apply()
    }

    fun clearDualAccountBlock() {
        prefs.edit()
            .remove(KEY_DEVICE_DUAL_BLOCKED)
            .remove(KEY_DEVICE_DUAL_REASON)
            .remove(KEY_BOUND_UID)
            .apply()
    }

    fun isDeviceDualAccountBlocked(): Boolean = prefs.getBoolean(KEY_DEVICE_DUAL_BLOCKED, false)

    fun loadDeviceDualBlockReason(): String =
        prefs.getString(KEY_DEVICE_DUAL_REASON, "") ?: ""

    fun loadYtGrossCoinsCounter(): Int = prefs.getInt(KEY_YT_GROSS_COINS_COUNTER, 0)

    fun saveYtGrossCoinsCounter(value: Int) {
        prefs.edit().putInt(KEY_YT_GROSS_COINS_COUNTER, value.coerceAtLeast(0)).apply()
    }

    fun enqueuePendingOwnerCoinEvent(
        ownerCoins: Int,
        userCoins: Int,
        sourceType: String,
        eventId: String = UUID.randomUUID().toString().replace("-", ""),
    ): PendingOwnerCoinEvent? {
        if (ownerCoins <= 0) return null
        val safeType = if (sourceType == "AD") "AD" else "VIDEO"
        val current = loadPendingOwnerCoinEvents()
        val item = PendingOwnerCoinEvent(
            id = eventId,
            ownerCoins = ownerCoins.coerceIn(1, 200),
            userCoins = userCoins.coerceIn(0, 200),
            sourceType = safeType,
        )
        val merged = (current.filterNot { it.id == item.id } + item).takeLast(100)
        savePendingOwnerCoinEvents(merged)
        return item
    }

    fun loadPendingOwnerCoinEvents(): List<PendingOwnerCoinEvent> {
        val raw = prefs.getString(KEY_PENDING_OWNER_COIN_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id", "").trim()
                    val ownerCoins = obj.optInt("ownerCoins", 0)
                    val userCoins = obj.optInt("userCoins", 0)
                    val sourceType = obj.optString("sourceType", "VIDEO")
                    if (id.isNotBlank() && ownerCoins in 1..200) {
                        add(
                            PendingOwnerCoinEvent(
                                id = id,
                                ownerCoins = ownerCoins,
                                userCoins = userCoins.coerceIn(0, 200),
                                sourceType = if (sourceType == "AD") "AD" else "VIDEO",
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun removePendingOwnerCoinEvent(id: String) {
        val remaining = loadPendingOwnerCoinEvents().filterNot { it.id == id }
        savePendingOwnerCoinEvents(remaining)
    }

    private fun savePendingOwnerCoinEvents(items: List<PendingOwnerCoinEvent>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("ownerCoins", item.ownerCoins)
                    put("userCoins", item.userCoins)
                    put("sourceType", item.sourceType)
                },
            )
        }
        prefs.edit().putString(KEY_PENDING_OWNER_COIN_EVENTS, arr.toString()).apply()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val PREFS_NAME = "vdpk_rewards_prefs"
        private const val KEY_ADMIN_PIN_HASH = "admin_pin_hash"
        private const val KEY_OWNER_NAME = "owner_name"
        private const val KEY_BANK_ACCOUNT = "bank_account"
        private const val KEY_IFSC_CODE = "ifsc_code"
        private const val KEY_UPI_PHONEPE = "upi_phonepe"
        private const val KEY_TODAY_OPENS = "today_opens"
        private const val KEY_TODAY_ADS = "today_ads"
        private const val KEY_TODAY_EARNING = "today_earning"
        private const val KEY_TOTAL_EARNING = "total_earning"
        private const val KEY_ADMIN_AVAILABLE = "admin_available"
        private const val KEY_ADMIN_WITHDRAWALS = "admin_withdrawals"
        private const val KEY_USER_COINS = "user_coins"
        private const val KEY_USER_UPI = "user_upi"
        private const val KEY_USER_WITHDRAWALS = "user_withdrawals"
        private const val KEY_RECENT_VIDEO_TIMESTAMPS = "recent_video_timestamps"
        private const val KEY_COOLDOWN_UNTIL_MS = "cooldown_until_ms"
        private const val KEY_OWNER_APPROVAL_QUEUE = "owner_approval_queue"
        private const val KEY_REFERRAL_CODE = "referral_code"
        private const val KEY_PENDING_REFERRER = "pending_referrer_code"
        private const val KEY_REFERRAL_SELF_CLAIMED = "referral_self_claimed"
        private const val KEY_SHARE_COUNT = "share_count"
        private const val KEY_REFERRALS_COMPLETED = "referrals_completed"
        private const val KEY_REAL_MODE_MIGRATED = "real_mode_migrated_v1"
        private const val KEY_LOCAL_VIDEO_VIEWS = "local_video_views"
        private const val KEY_LOCAL_AD_VIEWS = "local_ad_views"
        private const val KEY_LIKED_VIDEOS = "liked_video_ids"
        private const val KEY_SUBSCRIBED_CHANNELS = "subscribed_channels"
        private const val KEY_WATCHED_VIDEOS = "watched_video_ids"
        private const val KEY_BOUND_UID = "bound_device_uid"
        private const val KEY_DEVICE_DUAL_BLOCKED = "device_dual_account_blocked"
        private const val KEY_DEVICE_DUAL_REASON = "device_dual_account_reason"
        private const val KEY_PAN_REGISTRY = "local_pan_owner_registry"
        private const val KEY_TODAY_ADMOB_EARNING = "today_admob_earning"
        private const val KEY_TODAY_COMPANY_EARNING = "today_company_earning"
        private const val KEY_COMPANY_AD_GROSS = "company_ad_gross_rupees"
        private const val KEY_COMPANY_AD_MALIK_70 = "company_ad_malik_70_rupees"
        private const val KEY_COMPANY_AD_CUSTOMER_30 = "company_ad_customer_30_rupees"
        private const val KEY_VIDEO_GROSS = "video_gross_rupees"
        private const val KEY_VIDEO_MALIK_70 = "video_malik_70_rupees"
        private const val KEY_VIDEO_CUSTOMER_30 = "video_customer_30_rupees"
        private const val KEY_USER_TRANSACTIONS = "user_transactions_history"
        private const val KEY_ADMOB_BANNER_ID = "admob_banner_id"
        private const val KEY_ADMOB_INTERSTITIAL_ID = "admob_interstitial_id"
        private const val KEY_ADMOB_REWARDED_ID = "admob_rewarded_id"
        private const val KEY_REWARDED_AD_DATE = "rewarded_ad_date"
        private const val KEY_REWARDED_AD_TODAY_COUNT = "rewarded_ad_today_count"
        private const val KEY_REWARDED_COOLDOWN_UNTIL_MS = "rewarded_ad_cooldown_until_ms"
        private const val KEY_APP_ENABLED = "global_app_enabled"
        private const val KEY_MIN_VERSION_CODE = "min_required_version_code"
        private const val KEY_YT_GROSS_COINS_COUNTER = "yt_gross_coins_counter"
        private const val KEY_PENDING_OWNER_COIN_EVENTS = "pending_owner_coin_events"
    }
}
