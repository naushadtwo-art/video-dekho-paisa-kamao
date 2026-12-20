package com.example

import com.example.model.AdminPayoutSettings
import com.example.model.AdminState
import com.example.model.RevenueSplitCalculator
import com.example.model.RewardTransaction
import com.example.model.RewardsUiState
import com.example.model.TransactionType
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying the 70% Malik / 30% Customer revenue split,
 * 1000 Coin = ₹100 rate, and UPI configuration.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun revenueSplit7030_calculatesExactShareForThousandRupees() {
    val (malik70, customer30) = RevenueSplitCalculator.split7030(1000)
    assertEquals(700, malik70)
    assertEquals(300, customer30)
    assertEquals(3000, RevenueSplitCalculator.customerRupeesToCoins(customer30))
  }

  @Test
  fun coinConversion_enforcesThousandCoinsEqualsHundredRupees() {
    assertEquals(10, RewardsUiState.COINS_PER_RUPEE)
    assertEquals(100, RewardsUiState.USER_MIN_WITHDRAW_RUPEES)
    val state = RewardsUiState(userCoins = 1000)
    assertEquals(100, state.balanceRupees)
    assertTrue(state.canUserWithdraw)
  }

  @Test
  fun ownerAxlUpi_andBreakdownTotals_areConsistent() {
    assertEquals("8791502271@axl", AdminPayoutSettings.OWNER_UPI_AXL)
    val tx = listOf(
      RewardTransaction("1", "Company Ad", "30% hissa", amountRupees = 3, amountCoins = 30, type = TransactionType.AD),
      RewardTransaction("2", "Gaana Video", "30% hissa", amountRupees = 3, amountCoins = 30, type = TransactionType.VIDEO),
    )
    val state = RewardsUiState(userCoins = 60, transactions = tx)
    assertEquals(30, state.adEarnedCoins)
    assertEquals(3, state.adEarnedRupees)
    assertEquals(30, state.videoEarnedCoins)
    assertEquals(3, state.videoEarnedRupees)
    assertEquals(60, state.totalEarnedCoins)

    val adminState = AdminState(
      companyAdMalik70Rupees = 1399,
      videoMalik70Rupees = 70,
    )
    assertEquals(1469, adminState.totalMalik70KamaiRupees)
  }
}
