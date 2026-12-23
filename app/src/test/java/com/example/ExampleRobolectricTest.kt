package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalRewardsStorage
import com.example.data.formatE164Phone
import com.example.data.mapPhoneAuthErrorMessage
import com.example.model.MainTab
import com.example.model.RewardsUiState
import com.example.ui.RewardsViewModel
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.VideoDekhoTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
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
  fun `auth gate renders phone otp and google sign-in without crashing`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        AuthGateScreen(
          previewVideos = emptyList(),
          onAuthSuccess = {},
          onDismiss = {},
          onWatchPreviewVideo = {},
        )
      }
    }

    composeTestRule.onNodeWithTag("auth_gate_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("phone_number_input").performScrollTo().performTextInput("9876543210")
    composeTestRule.onNodeWithTag("send_otp_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
    composeTestRule.onNodeWithTag("google_browser_sign_in_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
  }

  @Test
  fun `phone formatting and sms region policy error message work cleanly`() {
    assertEquals("+919876543210", formatE164Phone("9876543210"))
    assertEquals("+919876543210", formatE164Phone("+91 98765 43210"))
    val regionErr = FirebaseAuthException(
      "ERROR_OPERATION_NOT_ALLOWED",
      "SMS unable to be sent until this region enabled by the app developer.",
    )
    val msg = mapPhoneAuthErrorMessage(regionErr, "fallback")
    assertTrue("Expected SMS region policy hint", msg.contains("SMS region policy", ignoreCase = true))
  }

  @Test
  fun `home screen renders cleanly and stays interactive`() {
    composeTestRule.setContent {
      VideoDekhoTheme {
        HomeScreen(
          uiState = RewardsUiState(showSplash = false, showAutoCompanyAd = false),
          onSearchQueryChange = {},
          onSelectCategory = {},
          onClaimDailyBonus = {},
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
    composeTestRule.onNodeWithTag("home_top_revenue_split_banner").assertIsDisplayed()
  }
}
