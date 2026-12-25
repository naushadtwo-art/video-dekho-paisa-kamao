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
}
