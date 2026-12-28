package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalRewardsStorage
import com.example.model.DUPLICATE_PAN_ERROR
import com.example.model.MainTab
import com.example.model.RewardsUiState
import com.example.model.UserWithdrawalRecord
import com.example.model.WithdrawalStatus
import com.example.ui.RewardsViewModel
import com.example.ui.components.AppDisabledScreen
import com.example.ui.components.AppUpdateRequiredScreen
import com.example.ui.components.OwnerControlPanelDialog
import com.example.ui.components.OwnerPinDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.VideoDekhoTheme
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `google services resources are valid when google-services json is present`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val res = context.resources
    val webClientResId = res.getIdentifier("default_web_client_id", "string", context.packageName)
    val googleAppResId = res.getIdentifier("google_app_id", "string", context.packageName)
    val projectResId = res.getIdentifier("project_id", "string", context.packageName)

    if (googleAppResId != 0) {
      val googleAppId = context.getString(googleAppResId)
      assertTrue("Expected valid google_app_id", googleAppId.contains(":android:"))
    }
    if (projectResId != 0) {
      val projectId = context.getString(projectResId)
      assertFalse("Expected non-blank project_id", projectId.isBlank())
    }
    if (webClientResId != 0) {
      val webClientId = context.getString(webClientResId)
      assertTrue("Expected valid default_web_client_id", webClientId.endsWith(".apps.googleusercontent.com"))
      assertNotEquals("123456789012-abc.apps.googleusercontent.com", webClientId)
    }
  }

  @Test
  fun `main activity launches without firebase initialization crash`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    assertTrue("MainActivity should stay active", !activity.isFinishing)
    controller.pause().stop().destroy()
  }

  @Test
  fun `main activity launches cleanly even when firebase app is uninitialized`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    FirebaseApp.getApps(context).toList().forEach { app ->
      runCatching { app.delete() }
    }
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    assertTrue("MainActivity should stay active without FirebaseApp", !activity.isFinishing)
    controller.pause().stop().destroy()
  }

  @Test
  fun `view model clears legacy dual-account lock and opens home directly after login`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalRewardsStorage(context)
    storage.markDeviceDualAccountBlocked("old lock")
    assertTrue(storage.isDeviceDualAccountBlocked())

    val vm = RewardsViewModel(storage = storage, serverRepo = null, deviceHash = "hash_123")
    assertFalse("Legacy dual-account lock should be cleared", vm.uiState.value.isAccountBlocked)

    vm.dismissSplash()
    assertFalse(vm.uiState.value.showSplash)
    assertFalse("Splash should not hijack with auto ad blocker", vm.uiState.value.showAutoCompanyAd)

    vm.onLoginCompletedOpenHome()
    val state = vm.uiState.value
    assertFalse(state.showSplash)
    assertFalse(state.showAutoCompanyAd)
    assertFalse(state.isAccountBlocked)
    assertTrue(state.selectedTab == MainTab.HOME)
  }

  @Test
  fun `auth gate renders google login and skip watch videos option without phone otp`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        AuthGateScreen(
          onAuthSuccess = {},
          onDismiss = {},
        )
      }
    }

    composeTestRule.onNodeWithTag("auth_gate_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
    composeTestRule.onNodeWithText("Google se login karo", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithTag("auth_skip_watch_videos_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Abhi Nahi, Pehle Video Dekho", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithText("Firebase", substring = true, ignoreCase = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("auth_settings_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("phone_number_input").assertDoesNotExist()
    composeTestRule.onNodeWithTag("send_otp_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("otp_code_input").assertDoesNotExist()
    composeTestRule.onNodeWithTag("verify_otp_button").assertDoesNotExist()
  }

  @Test
  fun `home screen renders streamlined youtube feed with shorts ads and excludes removed banners`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        HomeScreen(
          uiState = RewardsUiState(showSplash = false, showAutoCompanyAd = false),
          onSearchQueryChange = {},
          onSelectCategory = {},
          onWatchCompanyAd = {},
          onReferFriendWhatsApp = {},
          onShareAllApps = {},
          onOpenInstallGuide = {},
          onOpenCompanyAdPage = {},
          onWatchVideo = {},
          onToggleLikeVideo = {},
          onToggleSubscribeChannel = {},
          onShareVideo = {},
          onOpenComments = {},
          onSeeAllVideos = {},
          onOpenWallet = {},
        )
      }
    }

    composeTestRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_youtube_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_share_app_small_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("App Share Karo, Coin Kamao", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithText("Dost ko share karo, coin kamao", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithText("+50 Coin", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("shorts_ads_two_column_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_screen_list")
      .performScrollToNode(hasTestTag("yt_search_result_M7lc1UVf-VE"))
    composeTestRule.onNodeWithTag("yt_search_result_M7lc1UVf-VE").assertIsDisplayed()

    // Disallowed banners/cards must not exist
    composeTestRule.onNodeWithTag("home_big_rewarded_ad_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("home_top_install_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("home_owner_whatsapp_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("home_real_contact_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("home_real_stats_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("home_company_ad_card").assertDoesNotExist()
    composeTestRule.onNodeWithText("ABHI DOWNLOAD KARO", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("VIDEO DOWNLOAD KARO", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("REAL APP HAI AI NAHI HAI", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Total Views", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Meri Kamai", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Malik", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("100 Coin = ₹1", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Aaj ka limit khatm", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("8791502271", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("70-30", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Har 10 second video dekhne par +1 Coin milega", substring = true).assertDoesNotExist()

    composeTestRule.onNodeWithTag("home_brand_ads_trailers_contact_box").assertIsDisplayed()
    composeTestRule.onNodeWithText("Contact us for brand ads and trailers", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_brand_ads_trailers_contact_box").performClick()
    composeTestRule.onNodeWithTag("brand_ads_contact_form_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_name_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_mobile_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_company_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_ad_type_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_message_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_payment_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_upi_id").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_utr_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_approval_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("brand_form_submit_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("owner_contact_revealed_number").assertIsDisplayed()
  }

  @Test
  fun `admob banner interstitial and rewarded ids use exact real lowercase ids`() {
    val expectedBanner = "ca-app-pub-4921129563955917/2372802760"
    val expectedInterstitial = "ca-app-pub-4921129563955917/4839799954"
    val expectedRewarded = "ca-app-pub-4921129563955917/2488134639"

    assertEquals(expectedBanner, com.example.ui.components.AdMobConfig.DEFAULT_BANNER_AD_ID)
    assertEquals(expectedInterstitial, com.example.ui.components.AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID)
    assertEquals(expectedRewarded, com.example.ui.components.AdMobConfig.DEFAULT_REWARDED_AD_ID)

    val defaultState = RewardsUiState()
    assertEquals(expectedBanner, defaultState.admobBannerId)
    assertEquals(expectedInterstitial, defaultState.admobInterstitialId)
    assertEquals(expectedRewarded, defaultState.admobRewardedId)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalRewardsStorage(context)
    assertEquals(expectedBanner, storage.loadAdMobBannerId())
    assertEquals(expectedInterstitial, storage.loadAdMobInterstitialId())
    assertEquals(expectedRewarded, storage.loadAdMobRewardedId())

    // Legacy placeholder, wrong ID (1284604883), or Google test IDs should fall back to real lowercase IDs
    storage.saveAdMobIds(
      "CA-APP-PUB-" + "X".repeat(4),
      "ca-app-pub-4921129563955917/1284604883",
      "ca-app-pub-3940256099942544/5224354917",
    )
    assertEquals(expectedBanner, storage.loadAdMobBannerId())
    assertEquals(expectedInterstitial, storage.loadAdMobInterstitialId())
    assertEquals(expectedRewarded, storage.loadAdMobRewardedId())
  }

  @Test
  fun `rewarded ad is unlimited with 20 coins once per ad history and 30s cooldown`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalRewardsStorage(context)
    storage.saveRewardedCooldownUntil(0L)
    val vm = RewardsViewModel(storage = storage, serverRepo = null, deviceHash = "hash_ad_test")
    val initialCoins = vm.uiState.value.userCoins
    val initialAds = vm.uiState.value.adsWatchedCount

    // Closing early awards zero coins
    val earlyToken = vm.beginRewardedAdSession(nowMs = 1_000_000L)
    assertTrue(!earlyToken.isNullOrBlank())
    vm.onRewardedAdClosedWithoutReward(earlyToken)
    assertEquals(initialCoins, vm.uiState.value.userCoins)
    assertEquals(initialAds, vm.uiState.value.adsWatchedCount)

    // Unavailable ad shows exact message and awards zero coins
    val unavailToken = vm.beginRewardedAdSession(nowMs = 1_001_000L)
    assertTrue(!unavailToken.isNullOrBlank())
    vm.onRewardedAdUnavailable(unavailToken)
    assertEquals(initialCoins, vm.uiState.value.userCoins)
    assertEquals(RewardsUiState.REWARDED_AD_UNAVAILABLE_MESSAGE, vm.uiState.value.toastMessage)

    // Full rewarded ad completion splits 20 gross coins silently -> 6 coins to user (30%), 14 coins queued for Owner (70%)
    val token1 = vm.beginRewardedAdSession(nowMs = 1_002_000L)
    assertTrue(!token1.isNullOrBlank())
    vm.onRewardedAdEarnedReward(sessionToken = token1, nowMs = 1_002_000L)
    assertEquals(initialCoins + 6, vm.uiState.value.userCoins)
    assertEquals(initialAds + 1, vm.uiState.value.adsWatchedCount)
    assertEquals(1, vm.uiState.value.rewardedAdsWatchedToday)
    val firstSubtitle = vm.uiState.value.transactions.first().subtitle
    assertTrue(firstSubtitle.contains("Reward ad se 6 coin mile"))
    assertFalse(firstSubtitle.contains("₹"))
    assertFalse(firstSubtitle.contains("70%"))
    assertFalse(firstSubtitle.contains("30%"))
    assertEquals(14, storage.loadPendingOwnerCoinEvents().sumOf { it.ownerCoins })

    // Duplicate callback with same token CANNOT award double coins
    vm.onRewardedAdEarnedReward(sessionToken = token1, nowMs = 1_002_100L)
    assertEquals(initialCoins + 6, vm.uiState.value.userCoins)

    // 30-second cooldown blocks another rewarded ad at +10s
    val blockedWithin30s = vm.beginRewardedAdSession(nowMs = 1_012_000L)
    assertEquals(null, blockedWithin30s)

    // After 30 seconds (+31s) user can watch well beyond 10 ads (unlimited!)
    var t = 1_033_000L
    repeat(12) {
      val tok = vm.beginRewardedAdSession(nowMs = t)
      assertTrue("Expected rewarded ad #${it + 2} to be allowed", !tok.isNullOrBlank())
      vm.onRewardedAdEarnedReward(sessionToken = tok, nowMs = t)
      t += 31_000L
    }
    assertEquals(13, vm.uiState.value.rewardedAdsWatchedToday)
    assertEquals(initialCoins + 78, vm.uiState.value.userCoins)
    assertEquals(13 * 14, storage.loadPendingOwnerCoinEvents().sumOf { it.ownerCoins })
    assertTrue("Video watching has no limit", vm.canStartVideoNow())

    // Interstitial unavailable / null activity never stalls user navigation
    var finished = false
    com.example.data.AdMobManager.showInterstitialAd(activity = null) { finished = true }
    assertTrue("Interstitial fallback should proceed immediately", finished)
  }

  @Test
  fun `home screen stays unlimited even after 15 rewarded ads watched`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        HomeScreen(
          uiState = RewardsUiState(
            showSplash = false,
            showAutoCompanyAd = false,
            rewardedAdsWatchedToday = 15,
          ),
          onSearchQueryChange = {},
          onSelectCategory = {},
          onWatchCompanyAd = {},
          onReferFriendWhatsApp = {},
          onShareAllApps = {},
          onOpenInstallGuide = {},
          onOpenCompanyAdPage = {},
          onWatchVideo = {},
          onToggleLikeVideo = {},
          onToggleSubscribeChannel = {},
          onShareVideo = {},
          onOpenComments = {},
          onSeeAllVideos = {},
          onOpenWallet = {},
        )
      }
    }
    composeTestRule.onNodeWithTag("shorts_ads_two_column_section").assertIsDisplayed()
    composeTestRule.onNodeWithText("Aaj ka limit khatm", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("100 Coin = ₹1", substring = true).assertDoesNotExist()
  }

  @Test
  fun `settings dialog hides owner control and ignores 7 taps for non-owner users`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        var showSettings by remember { mutableStateOf(true) }
        var showPin by remember { mutableStateOf(false) }

        if (showSettings) {
          SettingsDialog(
            accountLabel = "test@example.com",
            isVerifiedOwner = false,
            onOpenOwnerControl = {},
            onDismiss = { showSettings = false },
          )
        }
        if (showPin) {
          OwnerPinDialog(
            onPinMatched = {},
            onDismiss = { showPin = false },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_owner_control_button").assertDoesNotExist()
    composeTestRule.onNodeWithText("Firebase", substring = true, ignoreCase = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Malik", substring = true, ignoreCase = true).assertDoesNotExist()

    repeat(7) {
      composeTestRule.onNodeWithTag("settings_version_row").performClick()
    }
    composeTestRule.onNodeWithTag("owner_pin_dialog").assertDoesNotExist()
    composeTestRule.onNodeWithTag("owner_control_panel_dialog").assertDoesNotExist()
  }

  @Test
  fun `settings dialog shows owner control button only for verified owner email`() {
    var openedOwnerControl = false
    composeTestRule.setContent {
      VideoDekhoTheme {
        var showSettings by remember { mutableStateOf(true) }
        if (showSettings) {
          SettingsDialog(
            accountLabel = "naushadtwo@gmail.com",
            isVerifiedOwner = true,
            onOpenOwnerControl = { openedOwnerControl = true },
            onDismiss = { showSettings = false },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("settings_owner_control_button").assertIsDisplayed().performClick()
    assertTrue("Verified owner should be able to open Owner Control", openedOwnerControl)
  }

  @Test
  fun `app disabled screen shows app band hai and unlocks pin on 7 taps`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        var showPin by remember { mutableStateOf(false) }
        var showOwnerPanel by remember { mutableStateOf(false) }

        AppDisabledScreen(
          onOpenOwnerPinPrompt = { showPin = true },
        )
        if (showPin) {
          OwnerPinDialog(
            onPinMatched = {
              showPin = false
              showOwnerPanel = true
            },
            onDismiss = { showPin = false },
          )
        }
        if (showOwnerPanel) {
          OwnerControlPanelDialog(
            isAppEnabled = false,
            isUpdating = false,
            feedbackMessage = null,
            onToggleAppEnabled = {},
            onDismiss = { showOwnerPanel = false },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("app_disabled_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("app_disabled_title").assertIsDisplayed()
    repeat(7) {
      composeTestRule.onNodeWithTag("app_disabled_version_trigger").performClick()
    }
    composeTestRule.onNodeWithTag("owner_pin_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("owner_pin_input").performTextInput("8791")
    composeTestRule.onNodeWithTag("owner_pin_submit_button").performClick()
    composeTestRule.onNodeWithTag("owner_control_panel_dialog").assertIsDisplayed()
  }

  @Test
  fun `app update required screen renders update cta and unlocks owner control`() {
    var updateClicked = false
    var triggeredMinVersion = 0
    composeTestRule.setContent {
      VideoDekhoTheme {
        var showPin by remember { mutableStateOf(false) }
        var showOwnerPanel by remember { mutableStateOf(false) }

        AppUpdateRequiredScreen(
          onOpenOwnerPinPrompt = { showPin = true },
          onUpdateClick = { updateClicked = true },
        )
        if (showPin) {
          OwnerPinDialog(
            onPinMatched = {
              showPin = false
              showOwnerPanel = true
            },
            onDismiss = { showPin = false },
          )
        }
        if (showOwnerPanel) {
          OwnerControlPanelDialog(
            isAppEnabled = true,
            isUpdating = false,
            feedbackMessage = null,
            onToggleAppEnabled = {},
            minRequiredVersionCode = 2,
            onRequireMinVersionCode = { triggeredMinVersion = it },
            onDismiss = { showOwnerPanel = false },
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("app_update_required_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("app_update_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("app_update_now_button").assertIsDisplayed().performClick()
    assertTrue("Update button click should trigger download action", updateClicked)

    repeat(7) {
      composeTestRule.onNodeWithTag("app_update_version_trigger").performClick()
    }
    composeTestRule.onNodeWithTag("owner_pin_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("owner_pin_input").performTextInput("8791")
    composeTestRule.onNodeWithTag("owner_pin_submit_button").performClick()
    composeTestRule.onNodeWithTag("owner_control_panel_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("owner_require_update_button").performClick()
    assertTrue("Owner require update button should emit BuildConfig.VERSION_CODE", triggeredMinVersion >= 2)
  }

  @Test
  fun `withdrawal requires valid unique pan matching names and owner approval before paid`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalRewardsStorage(context)
    storage.migrateToRealModeIfNeeded()
    storage.saveUserWallet(1500, "")
    val vm = RewardsViewModel(storage = storage, serverRepo = null, deviceHash = "hash_wd_test")
    assertEquals(1500, vm.uiState.value.userCoins)

    // 1. Invalid/fake PAN rejected without deducting coins
    vm.submitUserUpiWithdrawal(
      upiId = "9876543210",
      panNumber = "FAKEP1234F",
      panHolderName = "Rahul Kumar",
      bankOrUpiHolderName = "Rahul Kumar",
      actorIdOverride = "uid_user_1",
    )
    assertEquals(1500, vm.uiState.value.userCoins)
    assertTrue(vm.uiState.value.userWithdrawals.isEmpty())

    // 2. Mismatched PAN vs Bank/UPI names rejected without creating withdrawal
    vm.submitUserUpiWithdrawal(
      upiId = "9876543210",
      panNumber = "BNZPA1234K",
      panHolderName = "Rahul Kumar",
      bankOrUpiHolderName = "Amit Sharma",
      actorIdOverride = "uid_user_1",
    )
    assertEquals(1500, vm.uiState.value.userCoins)
    assertTrue(vm.uiState.value.userWithdrawals.isEmpty())

    // 3. Valid unique PAN + matching names creates PENDING_OWNER_APPROVAL (NOT Paid yet)
    vm.submitUserUpiWithdrawal(
      upiId = "9876543210",
      panNumber = "BNZPA1234K",
      panHolderName = "Rahul Kumar",
      bankOrUpiHolderName = "rahul kumar",
      actorIdOverride = "uid_user_1",
    )
    assertEquals(500, vm.uiState.value.userCoins)
    assertEquals(1, vm.uiState.value.userWithdrawals.size)
    val req = vm.uiState.value.userWithdrawals.first()
    assertEquals(WithdrawalStatus.PENDING_OWNER_APPROVAL, req.status)
    assertEquals("BN***1234K", req.maskedPan)

    // 4. Reusing same PAN on a 2nd ID fails with exact error "Ye PAN pehle se use ho raha hai"
    storage.saveUserWallet(1200, "")
    val vm2 = RewardsViewModel(storage = storage, serverRepo = null, deviceHash = "hash_wd_test_2")
    vm2.submitUserUpiWithdrawal(
      upiId = "9123456789",
      panNumber = "BNZPA1234K",
      panHolderName = "Suresh Yadav",
      bankOrUpiHolderName = "Suresh Yadav",
      actorIdOverride = "uid_user_2",
    )
    assertEquals(DUPLICATE_PAN_ERROR, vm2.uiState.value.toastMessage)
    assertEquals(1200, vm2.uiState.value.userCoins)

    // 5. Owner approval changes status to APPROVED
    vm.approveUserWithdrawalRequest(req.id, req.userId)
    assertEquals(WithdrawalStatus.APPROVED, vm.uiState.value.userWithdrawals.first().status)
  }

  @Test
  fun `wallet screen renders pan and holder name inputs without aadhaar and shows paid after owner approval`() {
    val approvedRecord = UserWithdrawalRecord(
      id = "wd_approved_1",
      userId = "uid_1",
      coinsSpent = 1000,
      amountRupees = 10,
      upiId = "9876543210",
      maskedPan = "BN*****34K",
      panHolderName = "Rahul Kumar",
      bankAccountHolderName = "Rahul Kumar",
      dateTimeText = "12 Dec, 10:30 AM",
      status = WithdrawalStatus.APPROVED,
    )
    composeTestRule.setContent {
      VideoDekhoTheme {
        WalletScreen(
          uiState = RewardsUiState(
            showSplash = false,
            userCoins = 1000,
            userWithdrawals = listOf(approvedRecord),
          ),
          onUserWithdrawUpi = { _, _, _, _ -> },
        )
      }
    }

    composeTestRule.onNodeWithTag("wallet_screen")
      .performScrollToNode(hasTestTag("wallet_withdrawal_conversion_hint"))
    composeTestRule.onNodeWithTag("wallet_withdrawal_conversion_hint").assertIsDisplayed()
    composeTestRule.onNodeWithText("100 Coin = ₹1", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("wallet_screen")
      .performScrollToNode(hasTestTag("wallet_pan_input"))
    composeTestRule.onNodeWithTag("wallet_pan_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wallet_screen")
      .performScrollToNode(hasTestTag("wallet_pan_name_input"))
    composeTestRule.onNodeWithTag("wallet_pan_name_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("wallet_screen")
      .performScrollToNode(hasTestTag("wallet_bank_name_input"))
    composeTestRule.onNodeWithTag("wallet_bank_name_input").assertIsDisplayed()

    composeTestRule.onNodeWithText("Aadhaar Number", substring = true, ignoreCase = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Aadhaar Photo", substring = true, ignoreCase = true).assertDoesNotExist()

    composeTestRule.onNodeWithTag("wallet_screen")
      .performScrollToNode(hasTestTag("user_withdrawal_status_wd_approved_1"))
    composeTestRule.onNodeWithText("Paid • Owner ne Approve kiya", substring = true).assertIsDisplayed()
  }

  @Test
  fun `home screen renders youtube search bar results and opens video in app`() {
    val sampleVideo = com.example.model.YouTubeVideoResult(
      videoId = "abc123XYZ99",
      title = "Top Hindi Comedy Scene",
      channelTitle = "Funny Channel",
      thumbnailUrl = "https://i.ytimg.com/vi/abc123XYZ99/hqdefault.jpg",
    )
    var openedVideoId = ""

    composeTestRule.setContent {
      VideoDekhoTheme {
        HomeScreen(
          uiState = RewardsUiState(
            showSplash = false,
            showAutoCompanyAd = false,
            youtubeSearchQuery = "comedy",
            youtubeSearchState = com.example.model.YouTubeSearchUiState.Success(
              query = "comedy",
              videos = listOf(sampleVideo),
            ),
          ),
          onSearchQueryChange = {},
          onSelectCategory = {},
          onWatchCompanyAd = {},
          onReferFriendWhatsApp = {},
          onShareAllApps = {},
          onOpenInstallGuide = {},
          onOpenCompanyAdPage = {},
          onWatchVideo = {},
          onToggleLikeVideo = {},
          onToggleSubscribeChannel = {},
          onShareVideo = {},
          onOpenComments = {},
          onSeeAllVideos = {},
          onOpenWallet = {},
          onOpenYouTubeVideo = { openedVideoId = it.videoId },
        )
      }
    }

    composeTestRule.onNodeWithTag("home_youtube_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_youtube_search_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Har 10 second video dekhne par +1 Coin milega", substring = false).assertDoesNotExist()
    composeTestRule.onNodeWithText("Top Hindi Comedy Scene", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithText("100 Coin = ₹1", substring = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("yt_search_result_abc123XYZ99").performClick()
    assertEquals("abc123XYZ99", openedVideoId)
  }

  @Test
  fun `youtube watch session awards zero coins and records view only`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = LocalRewardsStorage(context)
    val vm = RewardsViewModel(
      storage = storage,
      serverRepo = null,
      deviceHash = "hash_yt_test",
      youtubeSearchRepo = com.example.data.YouTubeSearchRepository(
        proxyUrlProvider = { "YAHAN_SERVER_URL_DALO" },
        authTokenProvider = { null },
      ),
    )
    val initialCoins = vm.uiState.value.userCoins
    val initialViews = vm.uiState.value.videosWatchedCount
    val initialPendingEvents = storage.loadPendingOwnerCoinEvents().size
    val ytVideo = com.example.model.YouTubeVideoResult(
      videoId = "abc123XYZ99",
      title = "Desi Music Hit",
      channelTitle = "Music Hub",
      thumbnailUrl = "https://i.ytimg.com/vi/abc123XYZ99/hqdefault.jpg",
    )

    vm.openYouTubeVideo(ytVideo)
    assertEquals(ytVideo, vm.uiState.value.activeYouTubeVideo)

    repeat(2) { vm.awardYouTubeWatchCoins(ytVideo, 5) }
    assertEquals(initialCoins, vm.uiState.value.userCoins)

    vm.finishYouTubeWatchSession(ytVideo, watchedSeconds = 100, earnedCoins = 10)
    assertEquals(initialCoins, vm.uiState.value.userCoins)
    assertEquals(initialViews + 1, vm.uiState.value.videosWatchedCount)
    assertEquals(initialPendingEvents, storage.loadPendingOwnerCoinEvents().size)

    vm.closeYouTubePlayer()
    assertEquals(null, vm.uiState.value.activeYouTubeVideo)
  }

  @Test
  fun `youtube search repository parses json and maps api errors cleanly`() {
    val sampleJson = """
      {
        "nextPageToken": "PAGE_TWO_TOKEN",
        "items": [
          {
            "id": { "videoId": "dQw4w9WgXcQ" },
            "snippet": {
              "title": "Comedy &amp; Fun &#39;Show&#39;",
              "channelTitle": "Desi Studio",
              "description": "Test video",
              "thumbnails": {
                "high": { "url": "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg" }
              }
            }
          },
          {
            "id": { "videoId": "bad" },
            "snippet": { "title": "Should skip" }
          }
        ]
      }
    """.trimIndent()

    val (parsed, nextToken) = com.example.data.YouTubeSearchRepository.parseSearchPage(sampleJson)
    assertEquals("PAGE_TWO_TOKEN", nextToken)
    assertEquals(1, parsed.size)
    assertEquals("dQw4w9WgXcQ", parsed.first().videoId)
    assertEquals("Comedy & Fun 'Show'", parsed.first().title)
    assertEquals("Desi Studio", parsed.first().channelTitle)
    assertEquals("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg", parsed.first().thumbnailUrl)

    assertTrue(
      com.example.data.YouTubeSearchRepository.mapHttpErrorMessage(401, "unauthorized")
        .contains("login", ignoreCase = true),
    )
    assertTrue(
      com.example.data.YouTubeSearchRepository.mapHttpErrorMessage(403, "quotaExceeded")
        .contains("quota", ignoreCase = true),
    )
    assertTrue(
      com.example.data.YouTubeSearchRepository.mapHttpErrorMessage(404, "not found")
        .contains("server", ignoreCase = true),
    )
  }

  @Test
  fun `home screen renders all six category chips loading spinner and retry button`() {
    var selectedCategory = com.example.model.HomeFeedCategory.ALL
    var retried = false
    composeTestRule.setContent {
      VideoDekhoTheme {
        HomeScreen(
          uiState = RewardsUiState(
            showSplash = false,
            showAutoCompanyAd = false,
            isInitialFeedLoading = false,
            feedErrorMessage = "Network error",
          ),
          onSearchQueryChange = {},
          onSelectCategory = {},
          onWatchCompanyAd = {},
          onWatchVideo = {},
          onToggleLikeVideo = {},
          onToggleSubscribeChannel = {},
          onShareVideo = {},
          onOpenComments = {},
          onSelectHomeCategory = { selectedCategory = it },
          onRetryFeed = { retried = true },
        )
      }
    }

    composeTestRule.onNodeWithTag("home_category_chips_row").assertIsDisplayed()
    com.example.model.HomeFeedCategory.entries.forEach { cat ->
      composeTestRule.onNodeWithTag("home_category_chip_${cat.name.lowercase()}").assertIsDisplayed()
    }
    composeTestRule.onNodeWithTag("home_category_chip_comedy").performClick()
    assertEquals(com.example.model.HomeFeedCategory.COMEDY, selectedCategory)

    composeTestRule.onNodeWithTag("home_screen_list")
      .performScrollToNode(hasTestTag("yt_search_retry_button"))
    composeTestRule.onNodeWithText("Dobara koshish karo", substring = false).assertIsDisplayed()
    composeTestRule.onNodeWithTag("yt_search_retry_button").performClick()
    assertTrue("Retry callback should be invoked", retried)
  }
}
