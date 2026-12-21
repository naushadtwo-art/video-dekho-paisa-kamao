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
}
