package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `google services resources are generated from app google-services json`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val webClientId = context.getString(R.string.default_web_client_id)
    val googleAppId = context.getString(R.string.google_app_id)
    val projectId = context.getString(R.string.project_id)

    assertTrue("Expected valid default_web_client_id", webClientId.endsWith(".apps.googleusercontent.com"))
    assertNotEquals("123456789012-abc.apps.googleusercontent.com", webClientId)
    assertTrue("Expected valid google_app_id", googleAppId.contains(":android:"))
    assertFalse("Expected non-blank project_id", projectId.isBlank())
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
}
