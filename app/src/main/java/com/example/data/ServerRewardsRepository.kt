package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.model.AdminPayoutSettings
import com.example.model.AdminWithdrawalRecord
import com.example.model.AdSubmissionItem
import com.example.model.DUPLICATE_PAN_ERROR
import com.example.model.ManagedUserRecord
import com.example.model.RealCompanyAd
import com.example.model.RewardTransaction
import com.example.model.SubmissionStatus
import com.example.model.TransactionType
import com.example.model.UserWithdrawalRecord
import com.example.model.VideoCategory
import com.example.model.VideoComment
import com.example.model.VideoItem
import com.example.model.VideoSubmissionItem
import com.example.model.WithdrawalStatus
import com.example.model.doHolderNamesMatch
import com.example.model.isAllowedVideoContent
import com.example.model.isPlausibleRealUtr
import com.example.model.isValidHolderName
import com.example.model.isValidPanNumber
import com.example.model.maskPanNumber
import com.example.model.maskUpiId
import com.example.model.normalizeHolderName
import com.example.model.normalizePanNumber
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class ServerUserProfile(
    val userId: String = "",
    val deviceHash: String = "",
    val userCoins: Long = 0L,
    val videosWatchedCount: Long = 0L,
    val adsWatchedCount: Long = 0L,
    val userUpiId: String = "",
    val dailyBonusDate: String = "",
    val blocked: Boolean = false,
    val blockReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerWatchedVideo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val coinsEarned: Long = 0L,
    @ServerTimestamp val watchedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerUserPresenceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val online: Boolean = false,
    val lastSeenMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerUserStatsDoc(
    val totalUsers: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val amountCoins: Long = 0L,
    val amountRupees: Long = 0L,
    val txType: String = "VIDEO",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerAdminConfigDoc(
    val ownerName: String = "",
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val upiOrPhonePe: String = AdminPayoutSettings.DEFAULT_OWNER_PHONEPE,
    val todayAppOpens: Long = 0L,
    val todayAdsWatched: Long = 0L,
    val todayEarningRupees: Long = 0L,
    val totalEarningRupees: Long = 0L,
    val availableBalanceRupees: Long = 0L,
    val companyAdGrossRupees: Long = 0L,
    val companyAdMalik70Rupees: Long = 0L,
    val companyAdCustomer30Rupees: Long = 0L,
    val videoGrossRupees: Long = 0L,
    val videoMalik70Rupees: Long = 0L,
    val videoCustomer30Rupees: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerAdminWithdrawalDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val amountRupees: Long = 0L,
    val destination: String = "",
    val status: String = "PENDING_MANUAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerWithdrawalRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val coinsSpent: Long = 0L,
    val amountRupees: Long = 0L,
    val upiId: String = "",
    val maskedPan: String = "",
    val panHolderName: String = "",
    val bankAccountHolderName: String = "",
    val status: String = WithdrawalStatus.PENDING_OWNER_APPROVAL,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerRealVideoDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val artistOrHero: String = "",
    val category: String = "GAANE",
    val videoUrl: String = "",
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerVideoSubmissionDoc(
    @DocumentId val id: String = "",
    val submitterUid: String = "",
    val title: String = "",
    val submitterName: String = "",
    val submitterPhone: String = "",
    val category: String = "COMEDY",
    val videoUrl: String = "",
    val status: String = SubmissionStatus.PENDING,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerAdSubmissionDoc(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    val paymentSubmittedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerVideoCommentDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerCompanyAdDoc(
    @DocumentId val id: String = "",
    val companyName: String = "",
    val tagline: String = "",
    val contactOrUrl: String = "",
    val mediaUrl: String = "",
    val planLabel: String = "1 Din - ₹499",
    val placement: String = com.example.model.AdPlacement.ALL,
    val durationDays: Long = 1L,
    val expiresAtEpochMs: Long = 0L,
    val durationSec: Long = 30L,
    val rewardCoinsPerView: Long = 20L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServerPublicStatsDoc(
    val totalVideoViews: Long = 0L,
    val totalAdViews: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface DeviceBindResult {
    data class Bound(val profile: ServerUserProfile) : DeviceBindResult
    data class LockedToOtherAccount(val deviceHash: String) : DeviceBindResult
    data class DualAccountBlocked(val deviceHash: String, val reason: String) : DeviceBindResult
    data class Error(val message: String) : DeviceBindResult
}

class ServerRewardsRepository(
    private val db: FirebaseFirestore,
    private val databaseId: String = "(default)",
) {
    constructor(context: Context) : this(
        db = context.applicationContext.getString(R.string.firestore_database_id).trim().let { dbId ->
            if (dbId.isBlank() || dbId == "(default)") {
                FirebaseFirestore.getInstance()
            } else {
                FirebaseFirestore.getInstance(dbId)
            }
        },
        databaseId = context.applicationContext.getString(R.string.firestore_database_id).trim().ifBlank { "(default)" },
    )

    val projectId: String
        get() = runCatching { db.app.options.projectId.orEmpty() }.getOrDefault("").ifBlank { "unknown-project" }

    fun firestoreEndpointUrl(documentPath: String): String =
        "https://firestore.googleapis.com/v1/projects/$projectId/databases/$databaseId/documents/${documentPath.trimStart('/')}"

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Google se login karna zaroori hai.")
        return user.uid
    }

    fun isVerifiedOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    /**
     * Ensures user profile ID exists in Firestore for signed-in Google users.
     */
    suspend fun bindDeviceAndEnsureUser(deviceHash: String): DeviceBindResult {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return DeviceBindResult.Error(
                formatServerSyncError(e, "users/unauthenticated"),
            )
        }
        val userPath = "users/$uid"
        return try {
            // Ensure Firestore network channel is active and auth token is ready before server read.
            runCatching { db.enableNetwork().await() }
            runCatching { auth.currentUser?.getIdToken(false)?.await() }

            if (deviceHash.isNotBlank()) {
                runCatching {
                    val lockRef = db.collection("deviceLocks").document(deviceHash)
                    val lockSnap = lockRef.get().await()
                    if (!lockSnap.exists()) {
                        lockRef.set(
                            mapOf(
                                "deviceHash" to deviceHash,
                                "ownerUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    }
                }
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = fetchUserDocWithTransientRetry(userRef)
            val profile = if (!userSnap.exists()) {
                val initPayload = mapOf(
                    "userId" to uid,
                    "deviceHash" to deviceHash,
                    "userCoins" to 0L,
                    "videosWatchedCount" to 0L,
                    "adsWatchedCount" to 0L,
                    "blocked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(initPayload).await()
                ServerUserProfile(userId = uid, deviceHash = deviceHash, userCoins = 0L)
            } else {
                userSnap.toObject(ServerUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: ServerUserProfile(userId = uid, deviceHash = deviceHash)
            }
            DeviceBindResult.Bound(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            DeviceBindResult.Error(formatServerSyncError(e, userPath))
        }
    }

    private suspend fun fetchUserDocWithTransientRetry(
        userRef: com.google.firebase.firestore.DocumentReference,
    ): DocumentSnapshot {
        return try {
            userRef.get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fsErr = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val isTransient = fsErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                fsErr?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            if (!isTransient) throw e
            delay(650L)
            runCatching { db.enableNetwork().await() }
            runCatching { auth.currentUser?.getIdToken(true)?.await() }
            userRef.get(Source.SERVER).await()
        }
    }

    fun formatServerSyncError(error: Throwable, documentPath: String = "users/unknown"): String {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val codeName = fsErr?.code?.name ?: error.javaClass.simpleName
        val rootCause = generateSequence(error) { it.cause }.lastOrNull()
        val detail = listOfNotNull(
            fsErr?.message?.trim()?.takeIf { it.isNotEmpty() },
            error.localizedMessage?.trim()?.takeIf { it.isNotEmpty() },
            rootCause?.message?.trim()?.takeIf { it.isNotEmpty() },
        ).distinct().joinToString(" | ").ifBlank { error.toString() }
        val url = firestoreEndpointUrl(documentPath)
        val hint = when (fsErr?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied — sahi Google account se login karein aur Firestore rules check karein."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Server se network/DNS/gRPC connection fail hua."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Server se jawab aane me time out hua."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Login session expire ho gaya — dobara Google se login karein."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "Firestore database ya document nahi mila (Firebase Console me Firestore database check karein)."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Firestore service/index/config ready nahi hai."
            else ->
                "Server se connect nahi ho paya."
        }
        return "$hint\nCode: $codeName\nURL: $url\nDetail: $detail"
    }

    fun observeDeviceLockFraud(deviceHash: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        if (deviceHash.isBlank()) {
            emit(false)
            return@flow
        }
        emitAll(
            db.collection("deviceLocks").document(deviceHash)
                .snapshots()
                .map { snap -> snap.getBoolean("fraudBlocked") == true }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        emit(false)
                    }
                },
        )
    }

    fun observeUserProfile(): Flow<ServerUserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(ServerUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeWatchedVideoIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/watchedVideos"
        emitAll(
            db.collection("users").document(uid).collection("watchedVideos")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeTransactions(): Flow<List<RewardTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServerTransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc ->
                            val type = enumValues<TransactionType>().firstOrNull { it.name == doc.txType }
                                ?: TransactionType.VIDEO
                            RewardTransaction(
                                id = doc.id,
                                title = doc.title,
                                subtitle = doc.subtitle,
                                amountRupees = doc.amountRupees.toInt(),
                                amountCoins = doc.amountCoins.toInt(),
                                type = type,
                            )
                        }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    /**
     * Atomically records a single-claim video watch receipt and increments server-checked coin balance
     * inside a Firestore transaction so concurrent settlements never overwrite user coins.
     */
    suspend fun claimUniqueVideoReward(
        videoId: String,
        title: String,
        coins: Int,
        isAd: Boolean,
        currentCoins: Int,
        currentVideosWatched: Int,
        currentAdsWatched: Int,
        txTypeOverride: String? = null,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/watchedVideos/$videoId"
        return try {
            val uid = requireUserId()
            require(coins in 1..250) { "Invalid reward coin amount" }

            val watchedRef = db.collection("users").document(uid).collection("watchedVideos").document(videoId)
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("users").document(uid).collection("transactions").document()
            val rupees = coins / com.example.model.RewardsUiState.COINS_PER_RUPEE // 100 Coin = ₹1

            db.runTransaction { tx ->
                val watchedSnap = tx.get(watchedRef)
                if (watchedSnap.exists()) {
                    throw IllegalStateException("Is video ka reward pehle hi mil chuka hai!")
                }
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User profile server par nahi mila")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Account block hai")
                }
                val serverCoins = userSnap.getLong("userCoins") ?: currentCoins.toLong().coerceAtLeast(0L)
                val serverVideos = userSnap.getLong("videosWatchedCount") ?: currentVideosWatched.toLong().coerceAtLeast(0L)
                val serverAds = userSnap.getLong("adsWatchedCount") ?: currentAdsWatched.toLong().coerceAtLeast(0L)

                tx.set(
                    watchedRef,
                    mapOf(
                        "userId" to uid,
                        "videoId" to videoId,
                        "coinsEarned" to coins.toLong(),
                        "watchedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.update(
                    userRef,
                    mapOf(
                        "userCoins" to (serverCoins + coins.toLong()),
                        "videosWatchedCount" to (serverVideos + if (isAd) 0L else 1L),
                        "adsWatchedCount" to (serverAds + if (isAd) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to title.take(120),
                        "subtitle" to when {
                            isAd && title.contains("Rewarded", ignoreCase = true) ->
                                "Reward ad se $coins coin mile"
                            isAd -> "$coins Coins • Company Ad bonus"
                            else -> "$coins Coins • Video bonus"
                        },
                        "amountCoins" to coins.toLong(),
                        "amountRupees" to rupees.toLong(),
                        "txType" to (txTypeOverride ?: if (isAd) "AD" else "VIDEO"),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Silently writes an immutable owner coin event whenever any user earns coins from a video or ad.
     */
    suspend fun recordOwnerRoyaltyCoins(
        ownerCoins: Int,
        userCoins: Int,
        sourceType: String,
        eventId: String = java.util.UUID.randomUUID().toString().replace("-", ""),
    ): Result<Unit> {
        val safeId = eventId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank {
            java.util.UUID.randomUUID().toString().replace("-", "")
        }.take(128)
        val path = "ownerCoinEvents/$safeId"
        return try {
            val uid = requireUserId()
            val safeOwnerCoins = ownerCoins.coerceIn(1, 200)
            val safeUserCoins = userCoins.coerceIn(0, 200)
            val safeType = if (sourceType == "AD") "AD" else "VIDEO"
            db.collection("ownerCoinEvents").document(safeId).set(
                mapOf(
                    "sourceUid" to uid,
                    "ownerCoins" to safeOwnerCoins.toLong(),
                    "userCoins" to safeUserCoins.toLong(),
                    "sourceType" to safeType,
                    "settled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Verified Owner only: observes unsettled coin events created across all users.
     */
    fun observeUnsettledOwnerCoinEventIds(): Flow<List<String>> = flow {
        if (!isVerifiedOwnerAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "ownerCoinEvents"
        emitAll(
            db.collection("ownerCoinEvents")
                .whereEqualTo("settled", false)
                .limit(50)
                .snapshots()
                .map { snap -> snap.documents.map { it.id } }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    emit(emptyList())
                },
        )
    }

    /**
     * Verified Owner only: atomically settles pending coin events into the Owner's Firestore wallet.
     */
    suspend fun settleOwnerCoinEvents(eventIds: List<String>): Result<Int> {
        if (eventIds.isEmpty()) return Result.success(0)
        val path = "ownerCoinEvents"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner coin settle kar sakta hai"))
            }
            val ownerUid = requireUserId()
            var totalSettledCoins = 0

            eventIds.distinct().chunked(25).forEach { chunk ->
                val chunkCoins = db.runTransaction { tx ->
                    val ownerRef = db.collection("users").document(ownerUid)
                    val ownerSnap = tx.get(ownerRef)
                    if (!ownerSnap.exists()) return@runTransaction 0

                    val eventRefs = chunk.map { id -> db.collection("ownerCoinEvents").document(id) }
                    val eventSnaps = eventRefs.map { ref -> ref to tx.get(ref) }

                    var chunkTotal = 0L
                    val validRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
                    for ((ref, snap) in eventSnaps) {
                        if (snap.exists() && snap.getBoolean("settled") == false) {
                            val coins = snap.getLong("ownerCoins") ?: 0L
                            if (coins in 1L..200L) {
                                chunkTotal += coins
                                validRefs.add(ref)
                            }
                        }
                    }
                    if (chunkTotal <= 0L || validRefs.isEmpty()) return@runTransaction 0

                    val currentOwnerCoins = ownerSnap.getLong("userCoins") ?: 0L
                    val newOwnerCoins = (currentOwnerCoins + chunkTotal).coerceAtMost(1_000_000L)
                    val appliedDelta = (newOwnerCoins - currentOwnerCoins).coerceAtLeast(0L)
                    val txCoins = appliedDelta.coerceAtMost(10_000L)

                    tx.update(
                        ownerRef,
                        mapOf(
                            "userCoins" to newOwnerCoins,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    validRefs.forEach { ref ->
                        tx.update(
                            ref,
                            mapOf(
                                "settled" to true,
                                "settledAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    if (txCoins > 0L) {
                        val txRef = ownerRef.collection("transactions").document()
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to ownerUid,
                                "title" to "App Earning Credit",
                                "subtitle" to "+$txCoins Coins • Video & Ad earning",
                                "amountCoins" to txCoins,
                                "amountRupees" to (txCoins / com.example.model.RewardsUiState.COINS_PER_RUPEE.toLong()),
                                "txType" to "VIDEO",
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    appliedDelta.toInt()
                }.await()
                totalSettledCoins += chunkCoins
            }
            Result.success(totalSettledCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently blocks an account when fake-coin tampering is detected.
     */
    suspend fun flagAccountBlocked(reason: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "blocked" to true,
                    "blockReason" to reason.take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * User UPI withdrawal at strict 100 Coin = ₹1 (1000 Coin = ₹10) rate.
     */
    suspend fun submitUserUpiWithdrawal(
        upiId: String,
        coinsToSpend: Int = com.example.model.RewardsUiState.USER_MIN_WITHDRAW_COINS,
        amountRupees: Int = com.example.model.RewardsUiState.USER_MIN_WITHDRAW_RUPEES,
    ): Result<UserWithdrawalRecord> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/withdrawals"
        return try {
            val uid = requireUserId()
            val cleanUpi = upiId.trim()
            val isUpiHandle = cleanUpi.length >= 4 && cleanUpi.contains("@")
            val digitsOnly = cleanUpi.filter(Char::isDigit)
            val isUpiPhone = digitsOnly.length == 10 && cleanUpi.all { it.isDigit() || it == ' ' || it == '+' || it == '-' }
            require(isUpiHandle || isUpiPhone) { "Sahi UPI ID (name@upi) ya 10-digit UPI number daalein" }

            val record = db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val wdRef = userRef.collection("withdrawals").document()
                val queueRef = db.collection("withdrawalRequests").document(wdRef.id)
                val txRef = userRef.collection("transactions").document()

                val userSnap = tx.get(userRef)

                if (!userSnap.exists()) {
                    throw IllegalStateException("User account server par nahi mila — dobara login karein.")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Aapka account block hai — withdrawal allowed nahi hai.")
                }
                val serverCoins = (userSnap.getLong("userCoins") ?: 0L).toInt()
                if (serverCoins < coinsToSpend) {
                    throw IllegalStateException("Kam se kam $coinsToSpend Coin (₹$amountRupees) chahiye")
                }

                tx.update(
                    userRef,
                    mapOf(
                        "userCoins" to (serverCoins - coinsToSpend).toLong(),
                        "userUpiId" to cleanUpi,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )

                val requestPayload = mapOf(
                    "userId" to uid,
                    "coinsSpent" to coinsToSpend.toLong(),
                    "amountRupees" to amountRupees.toLong(),
                    "upiId" to cleanUpi,
                    "status" to WithdrawalStatus.PENDING_OWNER_APPROVAL,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                tx.set(wdRef, requestPayload)
                tx.set(queueRef, requestPayload)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "UPI Withdrawal Request",
                        "subtitle" to "${maskUpiId(cleanUpi)} • Owner approval baaki",
                        "amountCoins" to coinsToSpend.toLong(),
                        "amountRupees" to amountRupees.toLong(),
                        "txType" to "WITHDRAWAL",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )

                UserWithdrawalRecord(
                    id = wdRef.id,
                    userId = uid,
                    coinsSpent = coinsToSpend,
                    amountRupees = amountRupees,
                    upiId = cleanUpi,
                    dateTimeText = formattedNow(),
                    status = WithdrawalStatus.PENDING_OWNER_APPROVAL,
                )
            }.await()

            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyWithdrawalRequests(): Flow<List<UserWithdrawalRecord>> = flow {
        val uid = requireUserId()
        val path = "withdrawalRequests"
        emitAll(
            db.collection("withdrawalRequests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerWithdrawalRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }.map { doc ->
                        UserWithdrawalRecord(
                            id = doc.id,
                            userId = doc.userId,
                            coinsSpent = doc.coinsSpent.toInt(),
                            amountRupees = doc.amountRupees.toInt(),
                            upiId = doc.upiId,
                            maskedPan = doc.maskedPan,
                            panHolderName = doc.panHolderName,
                            bankAccountHolderName = doc.bankAccountHolderName,
                            dateTimeText = doc.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(it)
                            } ?: formattedNow(),
                            status = doc.status,
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllWithdrawalRequestsForAdmin(): Flow<List<UserWithdrawalRecord>> = flow {
        if (!isVerifiedOwnerAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "withdrawalRequests"
        emitAll(
            db.collection("withdrawalRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerWithdrawalRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { doc ->
                        UserWithdrawalRecord(
                            id = doc.id,
                            userId = doc.userId,
                            coinsSpent = doc.coinsSpent.toInt(),
                            amountRupees = doc.amountRupees.toInt(),
                            upiId = doc.upiId,
                            maskedPan = doc.maskedPan,
                            panHolderName = doc.panHolderName,
                            bankAccountHolderName = doc.bankAccountHolderName,
                            dateTimeText = doc.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(it)
                            } ?: formattedNow(),
                            status = doc.status,
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    /**
     * Only verified Malik (naushadtwo@gmail.com) can press YES (APPROVED) or Reject (REJECTED).
     */
    suspend fun reviewWithdrawalRequest(
        requestId: String,
        targetUserId: String,
        approve: Boolean,
    ): Result<Unit> {
        val path = "withdrawalRequests/$requestId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner approve kar sakta hai"))
            }
            val newStatus = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
            val batch = db.batch()
            batch.update(
                db.collection("withdrawalRequests").document(requestId),
                mapOf(
                    "status" to newStatus,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (targetUserId.isNotBlank()) {
                batch.update(
                    db.collection("users").document(targetUserId).collection("withdrawals").document(requestId),
                    mapOf("status" to newStatus),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------------- Admin Only (Verified Malik) ----------------

    suspend fun saveAdminConfig(
        settings: AdminPayoutSettings,
        todayOpens: Int,
        todayAds: Int,
        todayEarn: Int,
        totalEarn: Int,
        availableBalance: Int,
        companyAdGrossRupees: Int = 0,
        companyAdMalik70Rupees: Int = 0,
        companyAdCustomer30Rupees: Int = 0,
        videoGrossRupees: Int = 0,
        videoMalik70Rupees: Int = 0,
        videoCustomer30Rupees: Int = 0,
    ): Result<Unit> {
        val path = "adminConfig/payout"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner account se save hoga"))
            }
            val payload = mapOf(
                "ownerName" to settings.ownerName.trim().take(100),
                "bankAccountNumber" to settings.bankAccountNumber.trim().take(34),
                "ifscCode" to settings.ifscCode.trim().uppercase().take(15),
                "upiOrPhonePe" to settings.upiOrPhonePe.trim().ifBlank { AdminPayoutSettings.DEFAULT_OWNER_PHONEPE }.take(100),
                "todayAppOpens" to todayOpens.toLong(),
                "todayAdsWatched" to todayAds.toLong(),
                "todayEarningRupees" to todayEarn.toLong(),
                "totalEarningRupees" to totalEarn.toLong(),
                "availableBalanceRupees" to availableBalance.toLong(),
                "companyAdGrossRupees" to companyAdGrossRupees.coerceAtLeast(0).toLong(),
                "companyAdMalik70Rupees" to companyAdMalik70Rupees.coerceAtLeast(0).toLong(),
                "companyAdCustomer30Rupees" to companyAdCustomer30Rupees.coerceAtLeast(0).toLong(),
                "videoGrossRupees" to videoGrossRupees.coerceAtLeast(0).toLong(),
                "videoMalik70Rupees" to videoMalik70Rupees.coerceAtLeast(0).toLong(),
                "videoCustomer30Rupees" to videoCustomer30Rupees.coerceAtLeast(0).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("adminConfig").document("payout").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAdminWithdrawal(
        amountRupees: Int,
        destination: String,
    ): Result<AdminWithdrawalRecord> {
        val path = "adminWithdrawals"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner withdraw kar sakta hai"))
            }
            val uid = requireUserId()
            require(amountRupees >= 1) { "Kamai ₹1 se zyada honi chahiye" }
            val ref = db.collection("adminWithdrawals").document()
            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "amountRupees" to amountRupees.toLong(),
                    "destination" to destination.take(150),
                    "status" to "PENDING_MANUAL",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(
                AdminWithdrawalRecord(
                    id = ref.id,
                    amountRupees = amountRupees,
                    dateTimeText = formattedNow(),
                    destination = destination,
                    status = "Pending Owner Payout",
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimShareBonus(
        currentCoins: Int,
        shareCoins: Int = 5,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(shareCoins in 1..25) { "Invalid share bonus" }
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "userCoins" to (currentCoins + shareCoins).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "title" to "App Share Bonus",
                    "subtitle" to "+$shareCoins Coins • WhatsApp / Social Share",
                    "amountCoins" to shareCoins.toLong(),
                    "amountRupees" to 0L,
                    "txType" to "SHARE",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Records a one-time referral reward (50 coins) when a referred friend watches a video.
     */
    suspend fun recordReferralVideoReward(
        referrerCode: String,
        deviceHash: String,
        currentCoins: Int,
        referralCoins: Int = 0,
    ): Result<Unit> {
        if (referralCoins <= 0) return Result.success(Unit)
        val cleanCode = referrerCode.trim().uppercase()
        val refId = "${cleanCode}_${deviceHash.take(24)}"
        val path = "referrals/$refId"
        return try {
            val uid = requireUserId()
            val refDoc = db.collection("referrals").document(refId)
            if (refDoc.get().await().exists()) {
                return Result.failure(IllegalStateException("Referral reward pehle hi claim ho chuka hai"))
            }
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            val batch = db.batch()
            batch.set(
                refDoc,
                mapOf(
                    "referredUid" to uid,
                    "referrerCode" to cleanCode,
                    "rewardCoins" to referralCoins.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                userRef,
                mapOf(
                    "userCoins" to (currentCoins + referralCoins).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Referral Bonus ($cleanCode)",
                    "subtitle" to "+$referralCoins Coins • Dost link se video dekha",
                    "amountCoins" to referralCoins.toLong(),
                    "amountRupees" to (referralCoins / 10).toLong(),
                    "txType" to "REFERRAL",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- Real Public Content (Malik Publishes, Everyone Sees) ----------------

    fun observeRealVideos(): Flow<List<VideoItem>> =
        db.collection("realVideos")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ServerRealVideoDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).mapNotNull { doc ->
                    val cat = enumValues<VideoCategory>().firstOrNull { it.name == doc.category }
                        ?: VideoCategory.GAANE
                    if (!isAllowedVideoContent(doc.title, doc.artistOrHero, "")) return@mapNotNull null
                    VideoItem(
                        id = doc.id,
                        title = doc.title,
                        subtitle = "Asli Video • ${doc.viewCount} Views",
                        artistOrHero = doc.artistOrHero.ifBlank { "Real Upload" },
                        category = cat,
                        durationSec = 10,
                        rewardCoins = com.example.model.RewardsUiState.VIDEO_WATCH_REWARD_COINS,
                        isAd = false,
                        adminAdRevenueRupees = com.example.model.RewardsUiState.GROSS_RUPEES_PER_VIDEO_VIEW,
                        videoUrl = doc.videoUrl,
                        viewCount = doc.viewCount,
                        likeCount = doc.likeCount,
                        commentCount = doc.commentCount,
                        active = doc.active,
                        thumbnailRes = null,
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeCompanyAds(): Flow<List<RealCompanyAd>> =
        db.collection("companyAds")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ServerCompanyAdDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { doc ->
                    val safeDays = when (doc.durationDays.toInt()) {
                        30 -> 30
                        7 -> 7
                        else -> com.example.model.extractAdDurationDays(doc.planLabel)
                    }
                    RealCompanyAd(
                        id = doc.id,
                        companyName = doc.companyName,
                        tagline = doc.tagline,
                        contactOrUrl = doc.contactOrUrl,
                        mediaUrl = doc.mediaUrl,
                        planLabel = doc.planLabel,
                        placement = com.example.model.AdPlacement.normalize(doc.placement),
                        durationDays = safeDays,
                        expiresAtEpochMs = doc.expiresAtEpochMs,
                        durationSec = doc.durationSec.toInt().coerceIn(5, 60),
                        rewardCoinsPerView = doc.rewardCoinsPerView.toInt().coerceIn(0, 100),
                        active = doc.active,
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observePublicStats(): Flow<Pair<Long, Long>> =
        db.collection("publicStats").document("live")
            .snapshots()
            .map { snap ->
                val doc = snap.toObject(
                    ServerPublicStatsDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                Pair(doc?.totalVideoViews ?: 0L, doc?.totalAdViews ?: 0L)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(0L to 0L)
            }

    suspend fun addRealVideo(
        title: String,
        artistOrHero: String,
        category: VideoCategory,
        videoUrl: String,
    ): Result<Unit> {
        val path = "realVideos"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner (naushadtwo@gmail.com) asli video add kar sakta hai."))
            }
            val cleanTitle = title.trim()
            val cleanUrl = videoUrl.trim()
            require(cleanTitle.length >= 2) { "Video title likhein" }
            require(cleanUrl.length >= 8) { "Sahi video link daalein" }
            require(isAllowedVideoContent(cleanTitle, artistOrHero, "")) { "Bhakti/Puja/Dharm content allowed nahi hai" }
            val safeCategory = if (category == VideoCategory.ALL) VideoCategory.GAANE else category
            db.collection("realVideos").document().set(
                mapOf(
                    "title" to cleanTitle.take(140),
                    "artistOrHero" to artistOrHero.trim().take(100),
                    "category" to safeCategory.name,
                    "videoUrl" to cleanUrl.take(500),
                    "viewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRealVideo(videoId: String): Result<Unit> {
        val path = "realVideos/$videoId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner video hata sakta hai."))
            }
            db.collection("realVideos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishCompanyAd(
        companyName: String,
        tagline: String,
        contactOrUrl: String,
        planLabel: String,
        rewardCoinsPerView: Int,
        mediaUrl: String = "",
        placement: String = com.example.model.AdPlacement.ALL,
        durationDays: Int = 1,
    ): Result<Unit> {
        val path = "companyAds"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner company ad laga sakta hai."))
            }
            val cleanName = companyName.trim()
            val cleanTag = tagline.trim()
            require(cleanName.length >= 2) { "Company ka Naam likhein" }
            require(cleanTag.length >= 2) { "Ad ka message likhein" }
            val safeDays = when (durationDays) {
                30 -> 30
                7 -> 7
                else -> 1
            }
            val safePlacement = com.example.model.AdPlacement.normalize(placement)
            val expiresAt = com.example.model.computeAdExpiryEpochMs(safeDays)
            db.collection("companyAds").document().set(
                mapOf(
                    "companyName" to cleanName.take(120),
                    "tagline" to cleanTag.take(240),
                    "contactOrUrl" to contactOrUrl.trim().take(300),
                    "mediaUrl" to mediaUrl.trim().take(500),
                    "planLabel" to planLabel.trim().take(60),
                    "placement" to safePlacement,
                    "durationDays" to safeDays.toLong(),
                    "expiresAtEpochMs" to expiresAt,
                    "durationSec" to 30L,
                    "rewardCoinsPerView" to rewardCoinsPerView.coerceIn(0, 100).toLong(),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompanyAd(adId: String): Result<Unit> {
        val path = "companyAds/$adId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner ad hata sakta hai."))
            }
            db.collection("companyAds").document(adId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementRealVideoView(videoId: String): Result<Unit> {
        val path = "realVideos/$videoId"
        return try {
            requireUserId()
            db.collection("realVideos").document(videoId)
                .update("viewCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRealVideoLike(videoId: String, newLikeCount: Long): Result<Unit> {
        val path = "realVideos/$videoId"
        return try {
            requireUserId()
            db.collection("realVideos").document(videoId)
                .update("likeCount", newLikeCount.coerceAtLeast(0L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeVideoComments(videoId: String): Flow<List<VideoComment>> =
        db.collection("realVideos").document(videoId).collection("comments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ServerVideoCommentDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { doc ->
                    VideoComment(
                        id = doc.id,
                        videoId = videoId,
                        authorName = doc.authorName.ifBlank { "Viewer" },
                        text = doc.text,
                        timeText = doc.createdAt?.toDate()?.let {
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(it)
                        } ?: formattedNow(),
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun addVideoComment(videoId: String, text: String, currentCommentCount: Long): Result<VideoComment> {
        val path = "realVideos/$videoId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(400)
            require(cleanText.isNotEmpty()) { "Comment likhein" }
            val maskedPhone = auth.currentUser?.phoneNumber?.takeLast(4)?.takeIf { it.isNotBlank() }?.let { "User ••••$it" }
            val authorName = (auth.currentUser?.displayName
                ?: auth.currentUser?.email?.substringBefore("@")
                ?: maskedPhone
                ?: "Viewer")
                .trim().take(60).ifBlank { "Viewer" }
            val commentRef = db.collection("realVideos").document(videoId).collection("comments").document()
            val videoRef = db.collection("realVideos").document(videoId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(videoRef, "commentCount", currentCommentCount + 1L)
            batch.commit().await()
            Result.success(
                VideoComment(
                    id = commentRef.id,
                    videoId = videoId,
                    authorName = authorName,
                    text = cleanText,
                    timeText = formattedNow(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPublicStats(addVideoView: Boolean, addAdView: Boolean): Result<Unit> {
        val path = "publicStats/live"
        return try {
            requireUserId()
            val ref = db.collection("publicStats").document("live")
            val snap = ref.get().await()
            if (snap.exists()) {
                val curV = snap.getLong("totalVideoViews") ?: 0L
                val curA = snap.getLong("totalAdViews") ?: 0L
                ref.update(
                    mapOf(
                        "totalVideoViews" to (curV + if (addVideoView) 1L else 0L),
                        "totalAdViews" to (curA + if (addAdView) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else if (isVerifiedOwnerAdmin()) {
                ref.set(
                    mapOf(
                        "totalVideoViews" to (if (addVideoView) 1L else 0L),
                        "totalAdViews" to (if (addAdView) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------------- Pending Video & Ad Submissions + Malik Control ----------------

    suspend fun submitVideoForApproval(
        title: String,
        submitterName: String,
        submitterPhone: String,
        category: VideoCategory,
        videoUrl: String,
    ): Result<Unit> {
        val path = "videoSubmissions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanName = submitterName.trim().take(80)
            val cleanPhone = submitterPhone.trim().take(20)
            require(cleanTitle.length >= 2) { "Video Title likhein" }
            require(cleanName.length >= 2) { "Apna Naam likhein" }
            require(cleanPhone.length >= 8) { "Sahi Mobile Number daalein" }
            require(isAllowedVideoContent(cleanTitle, cleanName, "")) { "Bhakti/Puja/Dharm allowed nahi hai" }
            val safeCat = if (category == VideoCategory.ALL) VideoCategory.COMEDY else category
            db.collection("videoSubmissions").document().set(
                mapOf(
                    "submitterUid" to uid,
                    "title" to cleanTitle,
                    "submitterName" to cleanName,
                    "submitterPhone" to cleanPhone,
                    "category" to safeCat.name,
                    "videoUrl" to videoUrl.trim().take(500),
                    "status" to SubmissionStatus.PENDING,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Step 1 & 2 (NO upfront payment): Saves user's content details to Firestore
     * with status = PENDING_REVIEW so the Owner can check before unlocking payment.
     */
    suspend fun submitAdContentForReview(
        submitterName: String,
        contactNumber: String,
        companyName: String,
        adType: String,
        messageText: String,
        mediaSummary: String,
    ): Result<String> {
        val path = "adSubmissions"
        return try {
            val uid = requireUserId()
            val cleanName = submitterName.trim().take(80)
            val cleanPhone = contactNumber.trim().take(20)
            val cleanCompany = companyName.trim().take(120)
            val cleanAdType = adType.trim().take(140)
            val cleanMsg = messageText.trim().take(600)
            val cleanMedia = mediaSummary.trim().take(180)
            require(cleanName.length >= 2) { "Apna Naam likhein" }
            require(cleanPhone.length >= 8) { "Sahi Mobile Number daalein" }
            require(cleanCompany.length >= 2) { "Company ka Naam likhein" }
            require(cleanAdType.length >= 2) { "Ad / Trailer / Video kis cheez ka hai, likhein" }
            val docRef = db.collection("adSubmissions").document()
            docRef.set(
                mapOf(
                    "submitterUid" to uid,
                    "submitterName" to cleanName,
                    "companyName" to cleanCompany,
                    "contactNumber" to cleanPhone,
                    "adType" to cleanAdType,
                    "messageText" to cleanMsg,
                    "planLabel" to "Review Pending",
                    "tagline" to cleanAdType.take(240),
                    "mediaSummary" to cleanMedia,
                    "status" to SubmissionStatus.PENDING_REVIEW,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Step 5 (ONLY unlocked after Owner approves content to AWAITING_PAYMENT):
     * Reserves unique UTR in usedUtrs and transitions the submission to PAYMENT_SUBMITTED.
     */
    suspend fun submitAdPaymentUtr(
        submissionId: String,
        companyName: String,
        planLabel: String,
        utrNumber: String,
    ): Result<Unit> {
        val path = "adSubmissions/$submissionId"
        return try {
            val uid = requireUserId()
            val cleanUtr = utrNumber.trim().uppercase().filter { it.isLetterOrDigit() }.take(30)
            if (cleanUtr.length < 12 || !isPlausibleRealUtr(cleanUtr)) {
                return Result.failure(
                    IllegalArgumentException("Sahi 12-number UTR dalein. Galat ya jhootha UTR dala to ad nahi chalega."),
                )
            }
            val utrRef = db.collection("usedUtrs").document(cleanUtr)
            if (utrRef.get().await().exists()) {
                return Result.failure(
                    IllegalStateException("Ye UTR pehle hi use ho chuka hai! Galat ya jhootha UTR dala to ad nahi chalega."),
                )
            }
            val subRef = db.collection("adSubmissions").document(submissionId)
            val batch = db.batch()
            batch.set(
                utrRef,
                mapOf(
                    "utrNumber" to cleanUtr,
                    "submitterUid" to uid,
                    "companyName" to companyName.trim().ifBlank { "Company Ad" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                subRef,
                mapOf(
                    "planLabel" to planLabel.trim().take(60),
                    "utrNumber" to cleanUtr,
                    "status" to SubmissionStatus.PAYMENT_SUBMITTED,
                    "paymentSubmittedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyAdSubmissions(): Flow<List<AdSubmissionItem>> = flow {
        val uid = requireUserId()
        val path = "adSubmissions"
        emitAll(
            db.collection("adSubmissions")
                .whereEqualTo("submitterUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerAdSubmissionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }.map { doc ->
                        doc.toAdSubmissionItem()
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                },
        )
    }

    private fun ServerAdSubmissionDoc.toAdSubmissionItem(): AdSubmissionItem {
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
        return AdSubmissionItem(
            id = id,
            submitterUid = submitterUid,
            submitterName = submitterName,
            companyName = companyName,
            contactNumber = contactNumber,
            adType = adType,
            messageText = messageText,
            planLabel = planLabel,
            tagline = tagline,
            utrNumber = utrNumber,
            mediaSummary = mediaSummary,
            status = status,
            dateTimeText = createdAt?.toDate()?.let { fmt.format(it) } ?: formattedNow(),
            paymentSubmittedAtText = paymentSubmittedAt?.toDate()?.let { fmt.format(it) } ?: "",
        )
    }

    fun observeVideoSubmissionsForAdmin(): Flow<List<VideoSubmissionItem>> = flow {
        if (!isVerifiedOwnerAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("videoSubmissions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerVideoSubmissionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { doc ->
                        val cat = enumValues<VideoCategory>().firstOrNull { it.name == doc.category }
                            ?: VideoCategory.COMEDY
                        VideoSubmissionItem(
                            id = doc.id,
                            submitterUid = doc.submitterUid,
                            title = doc.title,
                            submitterName = doc.submitterName,
                            submitterPhone = doc.submitterPhone,
                            category = cat,
                            videoUrl = doc.videoUrl,
                            status = doc.status,
                            dateTimeText = doc.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(it)
                            } ?: formattedNow(),
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                },
        )
    }

    fun observeAdSubmissionsForAdmin(): Flow<List<AdSubmissionItem>> = flow {
        if (!isVerifiedOwnerAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("adSubmissions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerAdSubmissionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { doc ->
                        doc.toAdSubmissionItem()
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                },
        )
    }

    suspend fun reviewVideoSubmission(item: VideoSubmissionItem, approve: Boolean): Result<Unit> {
        val path = "videoSubmissions/${item.id}"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner approve kar sakta hai"))
            }
            val newStatus = if (approve) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED
            val batch = db.batch()
            batch.update(
                db.collection("videoSubmissions").document(item.id),
                mapOf(
                    "status" to newStatus,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (approve && item.videoUrl.isNotBlank()) {
                val safeCat = if (item.category == VideoCategory.ALL) VideoCategory.COMEDY else item.category
                batch.set(
                    db.collection("realVideos").document(),
                    mapOf(
                        "title" to item.title.take(140),
                        "artistOrHero" to item.submitterName.take(100),
                        "category" to safeCat.name,
                        "videoUrl" to item.videoUrl.take(500),
                        "viewCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Step 3 -> 4: Owner approves the submitted content and unlocks the payment section.
     */
    suspend fun approveAdContentForPayment(item: AdSubmissionItem): Result<Unit> {
        val path = "adSubmissions/${item.id}"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner payment unlock kar sakta hai"))
            }
            db.collection("adSubmissions").document(item.id).update(
                mapOf(
                    "status" to SubmissionStatus.AWAITING_PAYMENT,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewAdSubmission(
        item: AdSubmissionItem,
        approve: Boolean,
        placement: String = com.example.model.AdPlacement.ALL,
        mediaUrl: String = "",
        durationDaysOverride: Int? = null,
    ): Result<Unit> {
        val path = "adSubmissions/${item.id}"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner approve kar sakta hai"))
            }
            val newStatus = if (approve) SubmissionStatus.APPROVED else SubmissionStatus.REJECTED
            val batch = db.batch()
            batch.update(
                db.collection("adSubmissions").document(item.id),
                mapOf(
                    "status" to newStatus,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (approve) {
                val safeDays = when (durationDaysOverride ?: com.example.model.extractAdDurationDays(item.planLabel)) {
                    30 -> 30
                    7 -> 7
                    else -> 1
                }
                val safePlacement = com.example.model.AdPlacement.normalize(placement)
                val expiresAt = com.example.model.computeAdExpiryEpochMs(safeDays)
                batch.set(
                    db.collection("companyAds").document(),
                    mapOf(
                        "companyName" to item.companyName.take(120),
                        "tagline" to item.adType.ifBlank { item.tagline.ifBlank { "${item.planLabel} Sponsor Ad" } }.take(240),
                        "contactOrUrl" to item.contactNumber.take(300),
                        "mediaUrl" to mediaUrl.trim().take(500),
                        "planLabel" to item.planLabel.take(60),
                        "placement" to safePlacement,
                        "durationDays" to safeDays.toLong(),
                        "expiresAtEpochMs" to expiresAt,
                        "durationSec" to 30L,
                        "rewardCoinsPerView" to com.example.model.RewardsUiState.AD_WATCH_REWARD_COINS.toLong(),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markFakeUtrAdSubmission(item: AdSubmissionItem): Result<Unit> {
        val path = "adSubmissions/${item.id}"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner Fake UTR block kar sakta hai"))
            }
            val batch = db.batch()
            batch.update(
                db.collection("adSubmissions").document(item.id),
                mapOf(
                    "status" to SubmissionStatus.BLOCKED_FAKE_UTR,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (item.submitterUid.isNotBlank()) {
                batch.update(
                    db.collection("users").document(item.submitterUid),
                    mapOf(
                        "blocked" to true,
                        "blockReason" to "Fake UTR dala — Ad Block, paisa wapas nahi milega!",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setRealVideoActive(videoId: String, active: Boolean): Result<Unit> {
        val path = "realVideos/$videoId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner band/chalu kar sakta hai"))
            }
            db.collection("realVideos").document(videoId).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCompanyAdActive(adId: String, active: Boolean): Result<Unit> {
        val path = "companyAds/$adId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner band/chalu kar sakta hai"))
            }
            db.collection("companyAds").document(adId).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<ManagedUserRecord>> = flow {
        if (!isVerifiedOwnerAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { p ->
                        ManagedUserRecord(
                            userId = p.userId,
                            userCoins = p.userCoins,
                            videosWatchedCount = p.videosWatchedCount,
                            adsWatchedCount = p.adsWatchedCount,
                            userUpiId = p.userUpiId,
                            blocked = p.blocked,
                            blockReason = p.blockReason,
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                },
        )
    }

    suspend fun setUserBlockedByAdmin(userId: String, blocked: Boolean, reason: String = "Owner dwara block kiya gaya"): Result<Unit> {
        val path = "users/$userId"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Sirf verified Owner user ko block kar sakta hai"))
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "blocked" to blocked,
                    "blockReason" to if (blocked) reason.take(200) else "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    data class ServerAppSettings(
        val appEnabled: Boolean = true,
        val minVersionCode: Int = 1,
    )

    fun observeAppSettings(): Flow<ServerAppSettings> =
        db.collection("app_settings")
            .document("config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    ServerAppSettings(appEnabled = true, minVersionCode = 1)
                } else {
                    val enabled = snap.getBoolean("app_enabled") ?: true
                    val minVersion = (snap.getLong("min_version_code")?.toInt() ?: 1).coerceAtLeast(1)
                    ServerAppSettings(appEnabled = enabled, minVersionCode = minVersion)
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                // Do not emit stale state on transient network/permission read errors; preserve last known state.
            }

    fun observeAppEnabled(): Flow<Boolean> =
        observeAppSettings().map { it.appEnabled }

    suspend fun setAppEnabled(enabled: Boolean): Result<Unit> {
        val path = "app_settings/config"
        return try {
            db.collection("app_settings")
                .document("config")
                .set(
                    mapOf(
                        "app_enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setMinVersionCode(minVersionCode: Int, currentAppEnabled: Boolean): Result<Unit> {
        val path = "app_settings/config"
        val safeVersion = minVersionCode.coerceIn(1, 100_000)
        return try {
            db.collection("app_settings")
                .document("config")
                .set(
                    mapOf(
                        "app_enabled" to currentAppEnabled,
                        "min_version_code" to safeVersion,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPresence(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Google se login karna zaroori hai."))
        val path = "userPresence/$uid"
        return try {
            db.collection("userPresence").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "online" to online,
                        "lastSeenMs" to System.currentTimeMillis().coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserPresenceEntries(): Flow<List<ServerUserPresenceDoc>> = flow {
        val uid = requireUserId()
        val path = "userPresence"
        emitAll(
            db.collection("userPresence")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ServerUserPresenceDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                },
        )
    }

    fun observeRegisteredUsersCount(): Flow<Long> = flow {
        val uid = requireUserId()
        val path = "userStats/live"
        emitAll(
            db.collection("userStats").document("live")
                .snapshots()
                .map { snap ->
                    val doc = snap.toObject(
                        ServerUserStatsDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    (doc?.totalUsers ?: 0L).coerceAtLeast(0L)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(0L)
                },
        )
    }

    suspend fun syncRegisteredUsersCountForAdmin(): Result<Long> {
        val path = "userStats/live"
        return try {
            if (!isVerifiedOwnerAdmin()) {
                return Result.failure(SecurityException("Owner access required."))
            }
            val exactCount = db.collection("users")
                .count()
                .get(AggregateSource.SERVER)
                .await()
                .count
                .coerceAtLeast(0L)
            db.collection("userStats").document("live")
                .set(
                    mapOf(
                        "totalUsers" to exactCount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(exactCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun formattedNow(): String =
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date())

    companion object {
        const val ADMIN_EMAIL = "naushadtwo@gmail.com"
        const val ONLINE_WINDOW_MS = 2 * 60 * 1000L
        const val PRESENCE_HEARTBEAT_MS = 45 * 1000L

        fun createOrNull(context: Context): ServerRewardsRepository? = runCatching {
            if (FirebaseApp.getApps(context).isEmpty() && FirebaseApp.initializeApp(context) == null) {
                null
            } else {
                ServerRewardsRepository(context)
            }
        }.getOrNull()
    }
}
