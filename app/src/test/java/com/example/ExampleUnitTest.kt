package com.example

import com.example.model.AdminPayoutSettings
import com.example.model.AdminState
import com.example.model.DUPLICATE_PAN_ERROR
import com.example.model.RevenueSplitCalculator
import com.example.model.RewardTransaction
import com.example.model.RewardsUiState
import com.example.model.TransactionType
import com.example.model.doHolderNamesMatch
import com.example.model.isValidHolderName
import com.example.model.isValidPanNumber
import com.example.model.maskPanNumber
import com.example.model.normalizeHolderName
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying reward conversions, PAN & name anti-fraud checks, and coin rate consistency.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun coinConversion_enforcesHundredCoinsEqualsOneRupee_andRewardedAdConstants() {
    assertEquals(100, RewardsUiState.COINS_PER_RUPEE)
    assertEquals(1000, RewardsUiState.USER_MIN_WITHDRAW_COINS)
    assertEquals(10, RewardsUiState.USER_MIN_WITHDRAW_RUPEES)
    assertEquals(20, RewardsUiState.REWARDED_AD_COINS)
    assertEquals(30_000L, RewardsUiState.REWARDED_AD_COOLDOWN_MS)
    assertEquals("Unlimited Ad Dekho, Har Ad Par 20 Coin Lo", RewardsUiState.REWARDED_AD_BUTTON_LABEL)
    val state = RewardsUiState(userCoins = 1000)
    assertEquals(10, state.balanceRupees)
    assertTrue(state.canUserWithdraw)
    assertFalse(state.isInVideoCooldown)
  }

  @Test
  fun internalRewardMath_andBreakdownTotals_areConsistent() {
    val (malikShare, customerShare) = RevenueSplitCalculator.split7030(1000)
    assertEquals(700, malikShare)
    assertEquals(300, customerShare)
    assertEquals(30000, RevenueSplitCalculator.customerRupeesToCoins(customerShare))
    assertTrue(AdminPayoutSettings.OWNER_UPI_AXL.contains("@axl"))

    val tx = listOf(
      RewardTransaction("1", "Rewarded Ad Bonus", "Reward ad se 20 coin mile", amountRupees = 0, amountCoins = 100, type = TransactionType.AD),
      RewardTransaction("2", "Gaana Video", "Video bonus", amountRupees = 1, amountCoins = 100, type = TransactionType.VIDEO),
    )
    val state = RewardsUiState(userCoins = 200, transactions = tx)
    assertEquals(100, state.adEarnedCoins)
    assertEquals(1, state.adEarnedRupees)
    assertEquals(100, state.videoEarnedCoins)
    assertEquals(1, state.videoEarnedRupees)
    assertEquals(200, state.totalEarnedCoins)

    val adminState = AdminState(
      companyAdMalik70Rupees = 1399,
      videoMalik70Rupees = 70,
    )
    assertEquals(1469, adminState.totalMalik70KamaiRupees)

    // Silent coin split: 70% Owner / 30% User across Ads (20), Videos (30), and cumulative steps (10)
    assertEquals(14 to 6, RevenueSplitCalculator.splitCoins7030(20))
    assertEquals(21 to 9, RevenueSplitCalculator.splitCoins7030(30))
    assertEquals(0 to 0, RevenueSplitCalculator.splitCoins7030(0))

    var cumGross = 0
    var cumOwner = 0
    var cumUser = 0
    repeat(10) {
      val (ownerDelta, userDelta) = RevenueSplitCalculator.splitCoins7030Cumulative(cumGross, 1)
      cumGross += 1
      cumOwner += ownerDelta
      cumUser += userDelta
    }
    assertEquals(7, cumOwner)
    assertEquals(3, cumUser)
  }

  @Test
  fun panValidation_rejectsFakeAndMalformedPans_andMasksCorrectly() {
    assertTrue(isValidPanNumber("BNZPA1234K"))
    assertTrue(isValidPanNumber("bnzpa1234k"))
    assertFalse(isValidPanNumber("1234567890"))
    assertFalse(isValidPanNumber("AAAAA1234A"))
    assertFalse(isValidPanNumber("ABCDE0000F"))
    assertFalse(isValidPanNumber("FAKEP1234F"))
    assertFalse(isValidPanNumber("DEMOX1234F"))
    assertEquals("BN***1234K", maskPanNumber("bnzpa1234k"))
    assertEquals("Ye PAN pehle se use ho raha hai", DUPLICATE_PAN_ERROR)
  }

  @Test
  fun holderNameMatching_normalizesSpacingAndCaseStrictly() {
    assertEquals("Rahul Kumar", normalizeHolderName("  Rahul   Kumar  "))
    assertTrue(isValidHolderName("Rahul Kumar"))
    assertFalse(isValidHolderName("12345"))
    assertTrue(doHolderNamesMatch("Rahul  Kumar", "rahul kumar"))
    assertFalse(doHolderNamesMatch("Rahul Kumar", "Suresh Verma"))
  }

  @Test
  fun youtubeApiConfig_andWatchCoinPolicy_behaveStrictly() {
    assertEquals("YAHAN_SERVER_URL_DALO", com.example.data.YouTubeApiConfig.PROXY_URL_PLACEHOLDER)
    assertFalse(com.example.data.YouTubeApiConfig.isProxyConfigured("YAHAN_SERVER_URL_DALO"))
    assertFalse(com.example.data.YouTubeApiConfig.isProxyConfigured(""))
    assertFalse(com.example.data.YouTubeApiConfig.isProxyConfigured("http://insecure.example.com/search"))
    assertTrue(com.example.data.YouTubeApiConfig.isProxyConfigured("https://asia-south1-demo.cloudfunctions.net/searchYouTube"))

    assertEquals(0, com.example.model.YouTubeWatchCoinPolicy.coinsEarnedForSeconds(0))
    assertEquals(0, com.example.model.YouTubeWatchCoinPolicy.coinsEarnedForSeconds(9))
    assertEquals(1, com.example.model.YouTubeWatchCoinPolicy.coinsEarnedForSeconds(10))
    assertEquals(3, com.example.model.YouTubeWatchCoinPolicy.coinsEarnedForSeconds(35))
    assertEquals("02:05", com.example.model.YouTubeWatchCoinPolicy.formatDuration(125))
  }

  @Test
  fun youtubePlayer_errorCodesAutoSkip_andIframeOrigin_behaveCorrectly() {
    assertTrue(com.example.ui.components.formatYouTubePlayerError(101).contains("101"))
    assertTrue(com.example.ui.components.formatYouTubePlayerError(150).contains("150"))
    assertTrue(com.example.ui.components.formatYouTubePlayerError(153).contains("153"))
    assertTrue(com.example.ui.components.formatYouTubePlayerError(-2).contains("-2"))

    val v1 = com.example.model.YouTubeVideoResult("vid_111111", "One", "Ch", "https://i.ytimg.com/vi/vid_111111/hqdefault.jpg")
    val v2 = com.example.model.YouTubeVideoResult("vid_222222", "Two", "Ch", "https://i.ytimg.com/vi/vid_222222/hqdefault.jpg")
    val v3 = com.example.model.YouTubeVideoResult("vid_333333", "Three", "Ch", "https://i.ytimg.com/vi/vid_333333/hqdefault.jpg")
    val list = listOf(v1, v2, v3)

    assertEquals(v2, com.example.ui.components.findNextPlayableVideo("vid_111111", list, setOf("vid_111111")))
    assertEquals(v3, com.example.ui.components.findNextPlayableVideo("vid_111111", list, setOf("vid_111111", "vid_222222")))
    assertNull(com.example.ui.components.findNextPlayableVideo("vid_111111", list, setOf("vid_111111", "vid_222222", "vid_333333")))

    val html = com.example.ui.components.buildOfficialYouTubeIFrameHtml(
      videoId = "dQw4w9WgXcQ",
      originUrl = "https://com.aistudio.videodekhopaisakamao.kxmpqr.app",
    )
    assertTrue(html.contains("referrerpolicy=\"strict-origin-when-cross-origin\""))
    assertTrue(html.contains("<meta name=\"referrer\" content=\"strict-origin-when-cross-origin\">"))
    assertTrue(html.contains("https://www.youtube.com/embed/dQw4w9WgXcQ"))
    assertTrue(html.contains("origin=https%3A%2F%2Fcom.aistudio.videodekhopaisakamao.kxmpqr.app"))
    assertTrue(html.contains("controls=1"))
    assertTrue(html.contains("width=\"100%\""))
    assertTrue(html.contains("height=\"100%\""))
    assertTrue(html.contains("position: fixed"))
    assertTrue(html.contains("onPlayerReady"))
  }

  @Test
  fun shareAndFeedDefaults_matchReferralAndDefaultFeedPolicy() {
    assertEquals(0, RewardsUiState.SHARE_REWARD_COINS)
    assertEquals(50, RewardsUiState.REFERRAL_VIDEO_REWARD_COINS)

    val defaultFeed = com.example.data.YouTubeSearchRepository.DEFAULT_FEED_VIDEOS
    assertTrue(defaultFeed.size >= 4)
    assertTrue(defaultFeed.all { com.example.data.YouTubeSearchRepository.isValidYouTubeVideoId(it.videoId) })

    assertEquals(20, com.example.data.YouTubeSearchRepository.DEFAULT_MAX_RESULTS)
    assertTrue(com.example.data.YouTubeApiConfig.isProxyConfigured())
    assertEquals(
      listOf("All", "Comedy", "Music", "News", "Cricket", "Movies"),
      com.example.model.HomeFeedCategory.entries.map { it.label },
    )
  }

  @Test
  fun shareMessage_usesExactDownloadMessageWithoutInviteCode() {
    val expectedUrl =
      "https://github.com/naushadtwo-art/video-dekho-paisa-kamao/releases/download/v1.0/app-debug.apk"
    assertEquals(expectedUrl, com.example.data.ShareAndInstallHelper.APP_SHARE_BASE_URL)
    assertTrue(com.example.data.ShareAndInstallHelper.APP_SHARE_BASE_URL.endsWith(".apk"))
    assertEquals(expectedUrl, com.example.data.ShareAndInstallHelper.buildReferralLink("VDPK9999"))

    val expectedMessage =
      "Video Dekho Paisa Kamao app download karo \uD83D\uDC47\n" +
        "$expectedUrl\n" +
        "Link dabao, download hoga, phir Install dabao. Agar Allow wala button aaye to use chalu karke peeche aana, phir Install dabana."
    assertEquals(expectedMessage, com.example.data.ShareAndInstallHelper.buildShareMessage("VDPK9999"))
    assertEquals(expectedMessage, com.example.data.ShareAndInstallHelper.buildPublishedShareMessage("VDPK9999"))
    assertEquals(expectedMessage, com.example.data.PromoMediaGenerator.buildPromoShareText("VDPK9999"))
    assertFalse(expectedMessage.contains("invite code", ignoreCase = true))
  }

  @Test
  fun forcedUpdateCheck_enforcesMinRequiredVersionCode() {
    assertFalse(RewardsUiState(minRequiredVersionCode = 1, currentAppVersionCode = 1).isUpdateRequired)
    assertTrue(RewardsUiState(minRequiredVersionCode = 2, currentAppVersionCode = 1).isUpdateRequired)
    assertFalse(RewardsUiState(minRequiredVersionCode = 2, currentAppVersionCode = 2).isUpdateRequired)
    assertFalse(RewardsUiState(minRequiredVersionCode = 2, currentAppVersionCode = 3).isUpdateRequired)
  }
}
